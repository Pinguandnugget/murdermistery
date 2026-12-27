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

/** Se carga manteniendo clic derecho (mano en alto) y apuñala al soltar. */
public class ItemCuchillo extends Item {
    static final int CARGA = 20;

    ItemCuchillo(Item.Properties propiedades) { super(propiedades); }

    @Override
    public InteractionResult use(Level mundo, Player jugador, InteractionHand mano) {
        jugador.startUsingItem(mano);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack arma) { return ItemUseAnimation.TRIDENT; }

    @Override
    public int getUseDuration(ItemStack arma, LivingEntity quien) { return 72000; }

    @Override
    public boolean releaseUsing(ItemStack arma, Level mundo, LivingEntity quien, int restante) {
        if (72000 - restante < CARGA || !(quien instanceof ServerPlayer p)) return false;
        p.swing(InteractionHand.MAIN_HAND, true);
        Armas.alApunalar.accept(p);
        return true;
    }
}
