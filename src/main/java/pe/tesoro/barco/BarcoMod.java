package pe.tesoro.barco;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

public class BarcoMod implements ModInitializer {
    private final Partida partida = new Partida();

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(partida::tick);

        Armas.iniciar();
        Bloques.iniciar();
        PayloadTypeRegistry.clientboundPlay().register(Rejilla.TIPO, Rejilla.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ListaRejillas.TIPO, ListaRejillas.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Viajar.TIPO, Viajar.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Viajar.TIPO,
                (aviso, contexto) -> partida.rejillas(contexto.player(), aviso));
        PayloadTypeRegistry.serverboundPlay().register(Compra.TIPO, Compra.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AbrirTienda.TIPO, AbrirTienda.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Compra.TIPO,
                (aviso, contexto) -> partida.compra(contexto.player(), aviso.articulo()));
        UseItemCallback.EVENT.register((player, level, hand) ->
                player instanceof ServerPlayer p && partida.usarObjeto(p, p.getItemInHand(hand))
                        ? InteractionResult.SUCCESS : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p)
                    || level.getBlockState(hit.getBlockPos()).getBlock() != Bloques.ALCANTARILLA) {
                return InteractionResult.PASS;
            }
            partida.mapa.rejilla(hit.getBlockPos()); // queda registrada en el mapa
            return partida.usarAlcantarilla(p, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer p) || partida.permitirDanio(p, source.getEntity()));

        PayloadTypeRegistry.serverboundPlay().register(Disparo.TIPO, Disparo.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Estado.TIPO, Estado.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AbrirMision.TIPO, AbrirMision.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FinMision.TIPO, FinMision.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FinMision.TIPO,
                (aviso, contexto) -> partida.finMision(contexto.player(), aviso.completada()));
        PayloadTypeRegistry.serverboundPlay().register(Volteo.TIPO, Volteo.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Volteo.TIPO,
                (aviso, contexto) -> partida.voltear(contexto.player(), aviso.acierto()));
        Armas.alBarrer = partida::barrer;
        PayloadTypeRegistry.serverboundPlay().register(Fallo.TIPO, Fallo.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Fallo.TIPO,
                (aviso, contexto) -> partida.fallar(contexto.player()));
        ServerPlayNetworking.registerGlobalReceiver(Disparo.TIPO,
                (aviso, contexto) -> partida.disparar(contexto.player()));

        Armas.alApunalar = p -> {
            ServerPlayer victima = Armas.objetivo(p, Armas.ALCANCE_CUCHILLO);
            if (victima != null) partida.apunalar(p, victima);
        };

        // Las armas no golpean: se usan con sus propios controles.
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            var arma = player.getItemInHand(hand).getItem();
            return arma == Armas.REVOLVER || arma == Armas.CUCHILLO ? InteractionResult.FAIL : InteractionResult.PASS;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p) partida.eliminar(p.level().getServer(), p);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> partida.eliminar(server, handler.getPlayer())));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
                var mapa = admin("mapa");
                for (Mision m : Mision.values()) {
                    mapa.then(literal(m.name().toLowerCase(Locale.ROOT)).executes(c -> {
                        partida.mapa.agregar(m, c.getSource().getPosition());
                        decir(c.getSource(), "Punto marcado: " + m.nombre);
                        return 1;
                    }));
                }
                mapa.then(literal("borrar").executes(c -> {
                    partida.mapa.borrarMisiones();
                    decir(c.getSource(), "Se borraron los puntos de misión.");
                    return 1;
                }));
                dispatcher.register(literal("barco")
                        .then(mapa)
                        .then(literal("listo").executes(c -> {
                            partida.listo(c.getSource().getServer(), c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(literal("salir").executes(c -> {
                            partida.salir(c.getSource().getServer(), c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(admin("iniciar").executes(c -> {
                            String error = partida.iniciar(c.getSource().getServer());
                            if (error != null) decir(c.getSource(), error);
                            return error == null ? 1 : 0;
                        }))
                        .then(admin("parar").executes(c -> {
                            partida.terminar(c.getSource().getServer(), "RONDA CANCELADA", ChatFormatting.GRAY);
                            return 1;
                        }))
                        .then(numero("min", 2, n -> partida.minimo = n))
                        .then(numero("asesinos", 1, n -> partida.asesinos = n))
                        .then(numero("cuidadores", 0, n -> partida.cuidadores = n))
                        .then(numero("cooldown_revolver", 1, n -> partida.cooldownRevolver = n * 20))
                        .then(numero("cooldown_cuchillo", 1, n -> partida.cooldownCuchillo = n * 20))
                        .then(admin("modo")
                                .then(literal("sintiempo").executes(c -> modo(c.getSource(), false)))
                                .then(literal("evacuacion").executes(c -> modo(c.getSource(), true))))
                        .then(admin("bote").executes(c -> {
                            partida.mapa.bote(c.getSource().getPosition());
                            decir(c.getSource(), "Zona de botes marcada aquí.");
                            return 1;
                        })));
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> admin(String nombre) {
        return literal(nombre).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    private LiteralArgumentBuilder<CommandSourceStack> numero(String nombre, int minimo, IntConsumer guardar) {
        return admin(nombre).then(argument("n", IntegerArgumentType.integer(minimo, 120)).executes(c -> {
            if (partida.enCurso()) {
                decir(c.getSource(), "Cambia las opciones entre rondas.");
                return 0;
            }
            int n = IntegerArgumentType.getInteger(c, "n");
            guardar.accept(n);
            decir(c.getSource(), nombre + " = " + n);
            return 1;
        }));
    }

    private int modo(CommandSourceStack source, boolean evacuacion) {
        if (partida.enCurso()) {
            decir(source, "Cambia las opciones entre rondas.");
            return 0;
        }
        partida.evacuacion = evacuacion;
        decir(source, "Modo: " + (evacuacion ? "evacuación" : "sin tiempo"));
        return 1;
    }

    private static void decir(CommandSourceStack source, String s) {
        source.sendSystemMessage(Partida.texto(s, ChatFormatting.GOLD));
    }
}
