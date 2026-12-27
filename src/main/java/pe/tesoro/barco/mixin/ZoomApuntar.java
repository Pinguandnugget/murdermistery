package pe.tesoro.barco.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pe.tesoro.barco.ItemRevolver;

@Mixin(AbstractClientPlayer.class)
public class ZoomApuntar {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true, require = 0)
    private void tesoro$zoom(CallbackInfoReturnable<Float> info) {
        AbstractClientPlayer yo = (AbstractClientPlayer) (Object) this;
        if (yo.isUsingItem() && yo.getUseItem().getItem() instanceof ItemRevolver) {
            info.setReturnValue(info.getReturnValue() * 0.65F);
        }
    }
}
