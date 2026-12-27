package pe.tesoro.barco;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.item.ItemStack;

public class BarcoCliente implements ClientModInitializer {
    private boolean pulsado = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            boolean ahora = cliente.options.keyAttack.isDown();
            var jugador = cliente.player;
            if (ahora && !pulsado && jugador != null) {
                ItemStack arma = jugador.getMainHandItem();
                if (arma.getItem() == Armas.REVOLVER && !jugador.getCooldowns().isOnCooldown(arma)) {
                    ClientPlayNetworking.send(new Disparo());
                    jugador.setXRot(jugador.getXRot() - 3.5F); // retroceso
                }
            }
            pulsado = ahora;
        });
    }
}
