package pe.tesoro.barco;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Efectos de los objetos comprados: granadas, paralizados y apagón. */
final class Tienda {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("tesoro_barco", "paralizado");

    static final class Granada {
        final ItemEntity entidad;
        final UUID autor;
        int mecha = 60;
        Granada(ItemEntity entidad, UUID autor) {
            this.entidad = entidad;
            this.autor = autor;
        }
    }

    final List<Granada> granadas = new ArrayList<>();
    final Map<UUID, Integer> paralizados = new HashMap<>();
    int apagon = 0;

    void lanzar(ServerPlayer p) {
        Vec3 ojos = p.getEyePosition(), mira = p.getViewVector(1.0F);
        ItemEntity e = new ItemEntity(p.level(), ojos.x, ojos.y - 0.2, ojos.z, new ItemStack(Armas.GRANADA));
        e.setDeltaMovement(mira.scale(0.8).add(0, 0.15, 0));
        e.setNeverPickUp();
        p.level().addFreshEntity(e);
        granadas.add(new Granada(e, p.getUUID()));
    }

    static void explotar(ServerLevel mundo, Vec3 p) {
        mundo.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        mundo.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3F, 0.9F);
    }

    void paralizar(ServerPlayer victima) {
        for (AttributeInstance a : atributos(victima)) {
            a.removeModifier(ID);
            a.addTransientModifier(new AttributeModifier(ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        paralizados.put(victima.getUUID(), 80);
        ((ServerLevel) victima.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK,
                victima.getX(), victima.getY() + 1, victima.getZ(), 30, 0.4, 0.7, 0.4, 0.1);
    }

    static void liberar(ServerPlayer p) {
        for (AttributeInstance a : atributos(p)) a.removeModifier(ID);
    }

    private static List<AttributeInstance> atributos(ServerPlayer p) {
        List<AttributeInstance> lista = new ArrayList<>();
        var velocidad = p.getAttribute(Attributes.MOVEMENT_SPEED);
        var salto = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (velocidad != null) lista.add(velocidad);
        if (salto != null) lista.add(salto);
        return lista;
    }

    /** Oscuridad para un tripulante durante el apagón; la linterna en mano la anula. */
    void afectar(ServerPlayer p, boolean asesino) {
        boolean linterna = p.getMainHandItem().getItem() == Armas.LINTERNA;
        if (apagon > 0 && !asesino) {
            if (linterna) p.removeEffect(MobEffects.DARKNESS);
            else p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false));
        }
        if (apagon > 0 && linterna) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, false, false));
    }

    void reiniciar() {
        granadas.forEach(g -> g.entidad.discard());
        granadas.clear();
        paralizados.clear();
        apagon = 0;
    }
}
