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

/** Los dos objetos del juego y el disparo. */
final class Armas {
    static final Item REVOLVER = registrar("revolver");
    static final Item CUCHILLO = registrar("cuchillo");
    static final double ALCANCE = 40;

    static void iniciar() {}

    private static Item registrar(String nombre) {
        ResourceKey<Item> clave = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("tesoro_barco", nombre));
        return Registry.register(BuiltInRegistries.ITEM, clave,
                new Item(new Item.Properties().setId(clave).stacksTo(1)));
    }

    /** Dispara en línea recta y devuelve al jugador alcanzado, o null. */
    static ServerPlayer disparar(ServerPlayer tirador) {
        ServerLevel mundo = (ServerLevel) tirador.level();
        Vec3 ojos = tirador.getEyePosition();
        Vec3 mira = tirador.getViewVector(1.0F);
        Vec3 fin = ojos.add(mira.scale(ALCANCE));
        HitResult pared = mundo.clip(new ClipContext(ojos, fin,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, tirador));
        if (pared.getType() != HitResult.Type.MISS) fin = pared.getLocation();

        ServerPlayer alcanzado = null;
        double mejor = ojos.distanceToSqr(fin);
        for (ServerPlayer otro : mundo.players()) {
            if (otro == tirador || otro.isSpectator()) continue;
            var punto = otro.getBoundingBox().inflate(0.1).clip(ojos, fin);
            if (punto.isPresent() && ojos.distanceToSqr(punto.get()) < mejor) {
                mejor = ojos.distanceToSqr(punto.get());
                alcanzado = otro;
            }
        }

        Vec3 boca = ojos.add(mira.scale(0.8));
        mundo.sendParticles(ParticleTypes.SMOKE, boca.x, boca.y - 0.15, boca.z, 8, 0.05, 0.05, 0.05, 0.01);
        mundo.sendParticles(ParticleTypes.FLAME, boca.x, boca.y - 0.15, boca.z, 3, 0.02, 0.02, 0.02, 0.01);
        mundo.playSound(null, tirador.getX(), tirador.getY(), tirador.getZ(),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 1.8F);
        return alcanzado;
    }
}
