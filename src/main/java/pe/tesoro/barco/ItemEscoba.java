package pe.tesoro.barco;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Mantener clic derecho: el personaje barre con la animación fluida de cepillado. */
public class ItemEscoba extends Item {
    ItemEscoba(Item.Properties propiedades) { super(propiedades); }

    @Override
    public InteractionResult use(Level mundo, Player jugador, InteractionHand mano) {
        jugador.startUsingItem(mano);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack escoba) { return ItemUseAnimation.BRUSH; }

    @Override
    public int getUseDuration(ItemStack escoba, LivingEntity quien) { return 72000; }

    @Override
    public void onUseTick(Level mundo, LivingEntity quien, ItemStack escoba, int restante) {
        if (quien instanceof ServerPlayer p && restante % 10 == 0) Armas.alBarrer.accept(p);
    }
}
