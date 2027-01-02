package pe.tesoro.barco;

import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.function.Consumer;
import java.util.function.Function;

/** Los dos objetos del juego y el disparo. */
final class Armas {
    static final Item REVOLVER = registrar("revolver", ItemRevolver::new);
    static final Item CUCHILLO = registrar("cuchillo", ItemCuchillo::new);
    static final Item ESCOBA = registrar("escoba", ItemEscoba::new);
    static final Item BASURA_PAPEL = registrar("basura_papel", Item::new);
    static final Item BASURA_BOTELLA = registrar("basura_botella", Item::new);
    static final Item BASURA_ESPINA = registrar("basura_espina", Item::new);
    static final Item ESCOBA_MUNDO = registrar("escoba_mundo", Item::new);
    static final Item LINTERNA = registrar("linterna", Item::new);
    static final Item COMIDA = registrar("comida", Item::new);
    static final Item SODA = registrar("soda", Item::new);
    static final Item SILBATO = registrar("silbato", Item::new);
    static final Item GRANADA = registrar("granada", Item::new);
    static final Item PARALIZADOR = registrar("paralizador", Item::new);
    static final Item APAGON = registrar("apagon", Item::new);
    static final Item PESCADO = registrar("pescado", Item::new);
    static final Item SARTEN_FUEGO = registrar("sarten_fuego", Item::new);
    static final Item LLAVE_INGLESA = registrar("llave_inglesa", Item::new);
    static final Item SARTEN = registrar("sarten", Item::new);
    static final Item TABLILLA = registrar("tablilla", Item::new);
    static final double ALCANCE = 40;
    static final double ALCANCE_CUCHILLO = 3.2;

    static Consumer<ServerPlayer> alApunalar = p -> {};
    static Consumer<ServerPlayer> alBarrer = p -> {};

    static void iniciar() {}

    private static Item registrar(String nombre, Function<Item.Properties, Item> crear) {
        ResourceKey<Item> clave = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("tesoro_barco", nombre));
        return Registry.register(BuiltInRegistries.ITEM, clave,
                crear.apply(new Item.Properties().setId(clave).stacksTo(1)));
    }

    /** Primer jugador en la línea de visión, sin paredes de por medio. */
    static ServerPlayer objetivo(ServerPlayer quien, double alcance) {
        ServerLevel mundo = (ServerLevel) quien.level();
        Vec3 ojos = quien.getEyePosition();
        Vec3 fin = ojos.add(quien.getViewVector(1.0F).scale(alcance));
        HitResult pared = mundo.clip(new ClipContext(ojos, fin,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
        if (pared.getType() != HitResult.Type.MISS) fin = pared.getLocation();

        ServerPlayer alcanzado = null;
        double mejor = ojos.distanceToSqr(fin);
        for (ServerPlayer otro : mundo.players()) {
            if (otro == quien || otro.isSpectator()) continue;
            var punto = otro.getBoundingBox().inflate(0.1).clip(ojos, fin);
            if (punto.isPresent() && ojos.distanceToSqr(punto.get()) < mejor) {
                mejor = ojos.distanceToSqr(punto.get());
                alcanzado = otro;
            }
        }
        return alcanzado;
    }

    /** Dispara en línea recta y devuelve al jugador alcanzado, o null. */
    static ServerPlayer disparar(ServerPlayer tirador) {
        ServerLevel mundo = (ServerLevel) tirador.level();
        Vec3 ojos = tirador.getEyePosition();
        Vec3 mira = tirador.getViewVector(1.0F);
        ServerPlayer alcanzado = objetivo(tirador, ALCANCE);

        Vec3 boca = ojos.add(mira.scale(0.8));
        mundo.sendParticles(ParticleTypes.SMOKE, boca.x, boca.y - 0.15, boca.z, 8, 0.05, 0.05, 0.05, 0.01);
        mundo.sendParticles(ParticleTypes.FLAME, boca.x, boca.y - 0.15, boca.z, 3, 0.02, 0.02, 0.02, 0.01);
        mundo.playSound(null, tirador.getX(), tirador.getY(), tirador.getZ(),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 1.8F);
        return alcanzado;
    }
}
