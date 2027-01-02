package pe.tesoro.barco;

import net.fabricmc.api.ClientModInitializer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class BarcoCliente implements ClientModInitializer {
    private boolean pulsado = false;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Rejilla.TIPO,
                (aviso, contexto) -> VistaRejilla.recibir(aviso.fase(), aviso.ticks()));
        KeyMapping teclaMapa = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tesoro_barco.mapa", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, KeyMapping.Category.MISC));
        ClientPlayNetworking.registerGlobalReceiver(ListaRejillas.TIPO, (lista, contexto) -> {
            if (!VistaRejilla.dentro()) return;
            MapaRejillas.abierto = new MapaRejillas(lista);
            contexto.client().gui.setScreen(MapaRejillas.abierto);
        });
        KeyMapping teclaTienda = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tesoro_barco.tienda", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, KeyMapping.Category.MISC));
        ClientPlayNetworking.registerGlobalReceiver(AbrirTienda.TIPO, (aviso, contexto) -> {
            PantallaTienda.abierta = new PantallaTienda(aviso.asesino());
            contexto.client().gui.setScreen(PantallaTienda.abierta);
        });
        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            while (teclaTienda.consumeClick()) {
                if (Panel.estado != null && Panel.estado.rol() >= 0) ClientPlayNetworking.send(new Compra(-1));
            }
            if (PantallaTienda.abierta != null && (Panel.estado == null || Panel.estado.rol() < 0)) {
                PantallaTienda.abierta.onClose();
            }
            while (teclaMapa.consumeClick()) {
                if (VistaRejilla.dentro()) ClientPlayNetworking.send(new Viajar(true, BlockPos.ZERO));
            }
        });
        // Para el Asesino, el clic en la rejilla no debe además cargar el cuchillo.
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                level.isClientSide() && Panel.estado != null && Panel.estado.rol() == Rol.ASESINO.ordinal()
                        && level.getBlockState(hit.getBlockPos()).getBlock() == Bloques.ALCANTARILLA
                        ? InteractionResult.SUCCESS : InteractionResult.PASS);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("tesoro_barco", "rejilla"), VistaRejilla::dibujar);
        ClientPlayNetworking.registerGlobalReceiver(Estado.TIPO, (estado, contexto) -> Panel.estado = estado);
        ClientPlayNetworking.registerGlobalReceiver(AbrirMision.TIPO, (aviso, contexto) -> {
            if (aviso.mision() < 0) {
                Cocina.activa = false;
                if (Minijuego.abierto != null) Minijuego.abierto.cancelar();
                return;
            }
            if (Mision.values()[aviso.mision()] == Mision.COCINAR) {
                Cocina.empezar();
                return;
            }
            Minijuego.abierto = new Minijuego(Mision.values()[aviso.mision()]);
            contexto.client().gui.setScreen(Minijuego.abierto);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, cliente) -> {
            Panel.estado = null;
            VistaRejilla.reiniciar();
            Cocina.activa = false;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("tesoro_barco", "panel"), Panel::dibujar);
        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            boolean ahora = cliente.options.keyAttack.isDown();
            VistaRejilla.tick();
            var jugador = cliente.player;
            if (Cocina.activa) {
                Cocina.tick();
                if (ahora && !pulsado) Cocina.clic();
            }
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
