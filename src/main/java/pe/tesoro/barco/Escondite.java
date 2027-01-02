package pe.tesoro.barco;

import java.util.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** El Asesino dentro de una alcantarilla: diminuto, invisible y quieto. */
final class Escondite {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("tesoro_barco", "escondite");

    private static final class Estado {
        BlockPos pos, destino;
        int viaje = 0;
        int cambio = 10; // ticks hasta que la pantalla está negra
        boolean saliendo = false, dentro = false;
        Estado(BlockPos pos) { this.pos = pos; }
    }

    private final Map<UUID, Estado> estados = new HashMap<>();
    private final Map<UUID, Integer> espera = new HashMap<>();
    private int reloj = 0;

    boolean escondido(UUID id) { return estados.containsKey(id); }

    boolean protegido(UUID id) { return estados.containsKey(id) && estados.get(id).dentro; }

    void entrar(ServerPlayer p, BlockPos pos) {
        UUID id = p.getUUID();
        if (estados.containsKey(id) || espera.getOrDefault(id, 0) > reloj) return;
        estados.put(id, new Estado(pos));
        ServerPlayNetworking.send(p, new Rejilla(1, 0));
        sonar(p, pos);
    }

    void tick(ServerPlayer p) {
        Estado e = estados.get(p.getUUID());
        if (e == null) return;
        if (e.cambio > 0 && --e.cambio == 0) {
            if (e.saliendo) {
                soltar(p);
                return;
            }
            e.dentro = true;
            p.teleportTo(e.pos.getX() + 0.5, e.pos.getY() + 0.15, e.pos.getZ() + 0.5);
            modificar(p, -0.8, -1.0);
        }
        if (!e.dentro) return;
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false));
        if (p.getInventory().getSelectedSlot() != 8) { // manos vacías para no delatarse
            p.getInventory().setSelectedSlot(8);
            p.connection.send(new ClientboundSetHeldSlotPacket(8));
        }
        if (e.viaje > 0) {
            if (--e.viaje == 0) {
                e.pos = e.destino;
                p.teleportTo(e.pos.getX() + 0.5, e.pos.getY() + 0.15, e.pos.getZ() + 0.5);
                sonar(p, e.pos);
            }
            return;
        }
        if (!e.saliendo && e.cambio == 0 && p.isShiftKeyDown()) {
            e.saliendo = true;
            e.cambio = 10;
            ServerPlayNetworking.send(p, new Rejilla(2, 0));
            sonar(p, e.pos);
        }
    }

    /** 2 s para el par de rejillas más cercano y 8 s para el más lejano. */
    private static int duracion(List<BlockPos> todas, BlockPos a, BlockPos b) {
        double min = Double.MAX_VALUE, max = 0;
        for (BlockPos x : todas) {
            for (BlockPos y : todas) {
                if (x.equals(y)) continue;
                double d = Math.sqrt(x.distSqr(y));
                min = Math.min(min, d);
                max = Math.max(max, d);
            }
        }
        if (max - min < 1) return 40;
        double parte = (Math.sqrt(a.distSqr(b)) - min) / (max - min);
        return 40 + (int) Math.round(120 * Math.max(0, Math.min(1, parte)));
    }

    /** Rejillas que siguen existiendo; las rotas se olvidan. */
    private static List<BlockPos> vigentes(ServerPlayer p, Mapa mapa) {
        for (BlockPos r : mapa.rejillas()) {
            if (p.level().getBlockState(r).getBlock() != Bloques.ALCANTARILLA) mapa.quitarRejilla(r);
        }
        return mapa.rejillas();
    }

    void pedido(ServerPlayer p, Mapa mapa, Viajar pedido) {
        Estado e = estados.get(p.getUUID());
        if (e == null || !e.dentro || e.saliendo || e.viaje > 0) return;
        List<BlockPos> todas = vigentes(p, mapa);
        if (pedido.pedirMapa()) {
            ServerPlayNetworking.send(p, new ListaRejillas(e.pos, todas,
                    todas.stream().map(r -> duracion(todas, e.pos, r)).toList()));
        } else if (todas.contains(pedido.destino()) && !pedido.destino().equals(e.pos)) {
            e.destino = pedido.destino();
            e.viaje = duracion(todas, e.pos, e.destino);
            ServerPlayNetworking.send(p, new Rejilla(3, e.viaje));
            sonar(p, e.pos);
        }
    }

    /** Devuelve al jugador a la normalidad y quita la vista. */
    void forzarSalida(ServerPlayer p) {
        if (!estados.containsKey(p.getUUID())) return;
        soltar(p);
        ServerPlayNetworking.send(p, new Rejilla(0, 0));
    }

    void avanzar() { reloj++; }

    void reiniciar() { espera.clear(); }

    private void soltar(ServerPlayer p) {
        estados.remove(p.getUUID());
        espera.put(p.getUUID(), reloj + 100);
        var escala = p.getAttribute(Attributes.SCALE);
        var velocidad = p.getAttribute(Attributes.MOVEMENT_SPEED);
        var salto = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (escala != null) escala.removeModifier(ID);
        if (velocidad != null) velocidad.removeModifier(ID);
        if (salto != null) salto.removeModifier(ID);
        p.removeEffect(MobEffects.INVISIBILITY);
        p.getInventory().setSelectedSlot(0);
        p.connection.send(new ClientboundSetHeldSlotPacket(0));
    }

    private static void modificar(ServerPlayer p, double tamanio, double movimiento) {
        poner(p.getAttribute(Attributes.SCALE), tamanio);
        poner(p.getAttribute(Attributes.MOVEMENT_SPEED), movimiento);
        poner(p.getAttribute(Attributes.JUMP_STRENGTH), movimiento);
    }

    private static void poner(net.minecraft.world.entity.ai.attributes.AttributeInstance a, double valor) {
        if (a == null) return;
        a.removeModifier(ID);
        a.addTransientModifier(new AttributeModifier(ID, valor, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void sonar(ServerPlayer p, BlockPos pos) {
        p.level().playSound(null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 0.7F);
    }
}
