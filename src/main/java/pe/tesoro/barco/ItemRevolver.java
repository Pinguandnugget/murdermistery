package pe.tesoro.barco;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Clic derecho mantenido: apuntar. El disparo llega aparte con el clic izquierdo. */
public class ItemRevolver extends Item {
    ItemRevolver(Item.Properties propiedades) { super(propiedades); }

    @Override
    public InteractionResult use(Level mundo, Player jugador, InteractionHand mano) {
        jugador.startUsingItem(mano);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack arma) { return ItemUseAnimation.BOW; }

    @Override
    public int getUseDuration(ItemStack arma, LivingEntity quien) { return 72000; }
}
