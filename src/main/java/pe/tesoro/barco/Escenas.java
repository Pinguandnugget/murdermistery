package pe.tesoro.barco;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Objetos del mundo que usan las misiones: basura que barrer y la escena de cocina. */
final class Escenas {
    static final String ETIQUETA = "tesoro_temp";

    static final class Basura {
        final Display.ItemDisplay entidad;
        int vida = 2;
        Basura(Display.ItemDisplay entidad) { this.entidad = entidad; }
    }

    static final class Guiso {
        Display.ItemDisplay sarten, pescado, camara;
        Vec3 base, ojoInicial, ojoFinal;
        int edad = 0, vuelo = -1, hechos = 0;
    }

    private final Map<UUID, List<Basura>> basuras = new HashMap<>();
    private final Map<UUID, Guiso> guisos = new HashMap<>();
    private final Random azar = new Random();
    private static final class Escoba {
        Display.ItemDisplay entidad;
        int impulso = 0;
        double fase = 0;
    }
    private final Map<UUID, Escoba> escobas = new HashMap<>();

    private static Display.ItemDisplay crear(ServerLevel mundo, Vec3 p, String objeto, float giro, float inclinacion) {
        var caja = new AABB(p, p).inflate(0.5);
        Set<Display.ItemDisplay> antes = new HashSet<>(
                mundo.getEntitiesOfClass(Display.ItemDisplay.class, caja, e -> true));
        String item = objeto == null ? "" : "item:{id:\"tesoro_barco:" + objeto + "\",count:1},";
        String orden = String.format(Locale.ROOT,
                "summon minecraft:item_display %.3f %.3f %.3f {%steleport_duration:3,item_display:\"fixed\","
                        + "Rotation:[%.1ff,%.1ff],Tags:[\"%s\"]}",
                p.x, p.y, p.z, item, giro, inclinacion, ETIQUETA);
        var servidor = mundo.getServer();
        servidor.getCommands().performPrefixedCommand(
                servidor.createCommandSourceStack().withLevel(mundo).withSuppressedOutput(), orden);
        return mundo.getEntitiesOfClass(Display.ItemDisplay.class, caja, e -> !antes.contains(e))
                .stream().findFirst().orElse(null);
    }

    void esparcirBasura(ServerPlayer p, Vec3 centro) {
        ServerLevel mundo = (ServerLevel) p.level();
        String[] tipos = {"basura_papel", "basura_botella", "basura_espina"};
        List<Basura> lista = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + azar.nextDouble() * 0.5, r = 0.8 + azar.nextDouble();
            // El modelo se centra en la entidad; se sube medio bloque para apoyarlo en el suelo.
            Vec3 pos = centro.add(Math.cos(a) * r, 0.5, Math.sin(a) * r);
            var e = crear(mundo, pos, tipos[i % 3], azar.nextInt(360), 0);
            if (e != null) lista.add(new Basura(e));
        }
        basuras.put(p.getUUID(), lista);
        Escoba escoba = new Escoba();
        escoba.entidad = crear(mundo, p.position().add(0, 1.0, 0), "escoba_mundo", p.getYRot(), -30);
        escobas.put(p.getUUID(), escoba);
        tickBarrido(p);
    }

    /** Mueve la escoba en arco, con las cerdas tocando el suelo. */
    void tickBarrido(ServerPlayer p) {
        Escoba e = escobas.get(p.getUUID());
        if (e == null || e.entidad == null) return;
        if (e.impulso > 0 || p.isUsingItem()) e.fase += 0.45;
        if (e.impulso > 0) e.impulso--;
        float giro = p.getYRot() + (float) (Math.sin(e.fase) * 28);
        double rad = Math.toRadians(giro);
        Vec3 frente = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        // Inclinada 30 grados: las cerdas quedan a 1,2 bloques y el mango hacia el jugador.
        Vec3 pos = p.position().add(frente.scale(0.6)).add(0, 1.03, 0);
        e.entidad.setPos(pos.x, pos.y, pos.z);
        e.entidad.setYRot(giro);
        e.entidad.setXRot(-30);
    }

    /** Un barrido. Devuelve true cuando ya no queda basura. */
    boolean barrer(ServerPlayer p) {
        List<Basura> lista = basuras.get(p.getUUID());
        if (lista == null) return false;
        ServerLevel mundo = (ServerLevel) p.level();
        Escoba escoba = escobas.get(p.getUUID());
        if (escoba != null) escoba.impulso = 12;
        Vec3 frente = p.getViewVector(1.0F).multiply(1, 0, 1).normalize();
        Vec3 punto = p.position().add(frente.scale(1.2));
        for (Iterator<Basura> it = lista.iterator(); it.hasNext(); ) {
            Basura b = it.next();
            Vec3 pos = b.entidad.position();
            if (Math.hypot(pos.x - punto.x, pos.z - punto.z) > 1.3) continue;
            Vec3 nueva = pos.add(frente.scale(0.25));
            b.entidad.setPos(nueva.x, nueva.y, nueva.z);
            mundo.sendParticles(ParticleTypes.POOF, pos.x, pos.y - 0.4, pos.z, 4, 0.15, 0.05, 0.15, 0.01);
            if (--b.vida <= 0) {
                mundo.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y - 0.3, pos.z, 8, 0.25, 0.2, 0.25, 0.02);
                mundo.playSound(null, pos.x, pos.y, pos.z,
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, 1.6F);
                b.entidad.discard();
                it.remove();
            }
        }
        mundo.playSound(null, p.getX(), p.getY(), p.getZ(),
                SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0F, 0.9F);
        return lista.isEmpty();
    }

    void cocinar(ServerPlayer p) {
        ServerLevel mundo = (ServerLevel) p.level();
        Vec3 frente = p.getViewVector(1.0F).multiply(1, 0, 1).normalize();
        Vec3 lado = new Vec3(-frente.z, 0, frente.x);
        Guiso g = new Guiso();
        g.base = p.position().add(frente.scale(1.0)).add(0, 1.0, 0);
        Vec3 ojo = g.base.add(lado.scale(1.15)).add(frente.scale(-0.35)).add(0, 0.65, 0);
        Vec3 mira = g.base.add(0, 0.25, 0).subtract(ojo);
        float giro = (float) Math.toDegrees(Math.atan2(-mira.x, mira.z));
        float incl = (float) -Math.toDegrees(Math.atan2(mira.y, Math.hypot(mira.x, mira.z)));
        g.sarten = crear(mundo, g.base, "sarten_fuego", p.getYRot(), 0);
        g.pescado = crear(mundo, g.base.add(0, 0.05, 0), "pescado", p.getYRot(), 0);
        g.ojoFinal = ojo;
        g.ojoInicial = ojo.add(ojo.subtract(g.base).scale(0.8)).add(0, 0.3, 0);
        g.camara = crear(mundo, g.ojoInicial, null, giro, incl);
        guisos.put(p.getUUID(), g);
    }

    void voltear(ServerPlayer p) {
        Guiso g = guisos.get(p.getUUID());
        if (g != null && g.vuelo < 0 && g.hechos < 3) g.vuelo = 0;
    }

    /** Anima la cocina. Devuelve true al terminar el tercer volteo. */
    boolean tickCocina(ServerPlayer p) {
        Guiso g = guisos.get(p.getUUID());
        if (g == null || g.pescado == null) return false;
        ServerLevel mundo = (ServerLevel) p.level();
        g.edad++;
        // La cámara se activa cuando el cliente ya recibió la entidad.
        if (g.edad == 4 && g.camara != null) p.connection.send(new ClientboundSetCameraPacket(g.camara));
        if (g.camara != null && g.edad > 5 && g.edad <= 25) {
            double a = suave((g.edad - 5) / 20.0);
            Vec3 c = g.ojoInicial.lerp(g.ojoFinal, a);
            g.camara.setPos(c.x, c.y, c.z);
        }
        if (g.edad % 6 == 0) {
            mundo.sendParticles(ParticleTypes.SMOKE, g.base.x, g.base.y + 0.1, g.base.z, 2, 0.15, 0.02, 0.15, 0.005);
        }
        if (g.vuelo < 0) return false;
        g.vuelo++;
        double t = g.vuelo / 36.0;
        if (g.vuelo <= 36) {
            g.pescado.setPos(g.base.x, g.base.y + 0.05 + Math.sin(Math.PI * t) * 0.8, g.base.z);
            g.pescado.setXRot((float) (suave(t) * 360 % 360));
            double sacude = g.vuelo < 8 ? Math.sin(Math.PI * g.vuelo / 8) * 0.18 : 0;
            g.sarten.setPos(g.base.x, g.base.y + sacude, g.base.z);
            if (g.vuelo % 3 == 0) {
                Vec3 q = g.pescado.position();
                mundo.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.12, 0.05, 0.12, 0.0);
            }
            return false;
        }
        // Pequeño rebote al caer.
        g.pescado.setPos(g.base.x, g.base.y + 0.05 + Math.sin(Math.PI * (g.vuelo - 36) / 6.0) * 0.08, g.base.z);
        if (g.vuelo < 42) return false;
        g.vuelo = -1;
        g.hechos++;
        g.pescado.setXRot(0);
        mundo.sendParticles(ParticleTypes.FLAME, g.base.x, g.base.y, g.base.z, 10, 0.2, 0.02, 0.2, 0.02);
        mundo.playSound(null, g.base.x, g.base.y, g.base.z,
                SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.4F);
        return g.hechos >= 3;
    }

    private static double suave(double t) { return t * t * (3 - 2 * t); }

    void limpiar(ServerPlayer p) {
        Escoba escoba = escobas.remove(p.getUUID());
        if (escoba != null && escoba.entidad != null) escoba.entidad.discard();
        List<Basura> lista = basuras.remove(p.getUUID());
        if (lista != null) lista.forEach(b -> b.entidad.discard());
        Guiso g = guisos.remove(p.getUUID());
        if (g != null) {
            p.connection.send(new ClientboundSetCameraPacket(p));
            for (var e : new Display.ItemDisplay[] {g.sarten, g.pescado, g.camara}) {
                if (e != null) e.discard();
            }
        }
    }
}
