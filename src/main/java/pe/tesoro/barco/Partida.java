package pe.tesoro.barco;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Estado y reglas de una ronda. */
public class Partida {
    static final int GRACIA = 30 * 20;
    static final int DURACION = 8 * 60 * 20;
    static final int ALARMA = 60 * 20;

    int minimo = 6;
    int asesinos = 1;
    int cuidadores = 1;
    boolean evacuacion = false;
    Vec3 bote = null;

    private final Set<UUID> listos = new LinkedHashSet<>();
    private final Map<UUID, Rol> roles = new LinkedHashMap<>();
    private final Map<UUID, String> nombres = new HashMap<>();
    private final Set<UUID> muertos = new HashSet<>();
    private boolean enCurso = false;
    private int ticks = 0;

    boolean enCurso() { return enCurso; }

    boolean enGracia() { return enCurso && ticks < GRACIA; }

    boolean participa(UUID id) { return roles.containsKey(id); }

    void listo(MinecraftServer server, ServerPlayer p) {
        if (enCurso) {
            p.sendSystemMessage(texto("La ronda ya empezó, espera la siguiente.", ChatFormatting.RED));
            return;
        }
        listos.add(p.getUUID());
        avisar(server, p.getName().getString() + " está a bordo (" + listos.size() + " listos)", ChatFormatting.AQUA);
        int conectados = server.getPlayerList().getPlayers().size();
        if (listos.size() >= minimo && listos.size() == conectados) iniciar(server);
    }

    void salir(MinecraftServer server, ServerPlayer p) {
        if (!enCurso && listos.remove(p.getUUID())) {
            avisar(server, p.getName().getString() + " bajó del barco.", ChatFormatting.GRAY);
        }
    }

    /** Devuelve null si la ronda empezó, o el motivo por el que no. */
    String iniciar(MinecraftServer server) {
        if (enCurso) return "Ya hay una ronda en curso.";
        List<ServerPlayer> jugadores = new ArrayList<>();
        for (UUID id : listos) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) jugadores.add(p);
        }
        if (jugadores.size() < minimo) return "Faltan jugadores listos: " + jugadores.size() + "/" + minimo;
        if (asesinos + cuidadores > jugadores.size()) return "Hay más roles que jugadores.";
        if (evacuacion && bote == null) return "Marca primero la zona de botes con /barco bote";

        Collections.shuffle(jugadores);
        roles.clear();
        nombres.clear();
        muertos.clear();
        for (int i = 0; i < jugadores.size(); i++) {
            ServerPlayer p = jugadores.get(i);
            Rol rol = i < asesinos ? Rol.ASESINO : i < asesinos + cuidadores ? Rol.CUIDADOR : Rol.TRIPULANTE;
            roles.put(p.getUUID(), rol);
            nombres.put(p.getUUID(), p.getName().getString());
            p.setGameMode(GameType.ADVENTURE);
            p.setHealth(p.getMaxHealth());
            titulo(p, texto("⚓ " + rol.nombre + " ⚓", rol.color), texto(rol.objetivo, ChatFormatting.WHITE));
        }
        for (ServerPlayer p : jugadores) {
            if (roles.get(p.getUUID()) != Rol.ASESINO || asesinos < 2) continue;
            for (ServerPlayer otro : jugadores) {
                if (otro != p && roles.get(otro.getUUID()) == Rol.ASESINO) {
                    p.sendSystemMessage(texto("Tu cómplice: " + nombres.get(otro.getUUID()), ChatFormatting.DARK_RED));
                }
            }
        }
        enCurso = true;
        ticks = 0;
        return null;
    }

    void tick(MinecraftServer server) {
        if (!enCurso) return;
        ticks++;
        if (!evacuacion) return;
        int restante = DURACION - ticks;
        if (restante % 20 == 0 && restante > 0) {
            boolean alarma = restante <= ALARMA;
            String reloj = String.format("%d:%02d", restante / 1200, (restante / 20) % 60);
            Component barra = texto(alarma ? "⚠ ¡A LOS BOTES! " + reloj + " ⚠" : "⏳ " + reloj,
                    alarma ? ChatFormatting.RED : ChatFormatting.GOLD);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.connection.send(new ClientboundSetActionBarTextPacket(barra));
            }
        }
        if (restante <= 0) evacuar(server);
    }

    private void evacuar(MinecraftServer server) {
        boolean escapo = false;
        for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
            if (muertos.contains(e.getKey())) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && p.position().distanceTo(bote) <= 5) {
                if (e.getValue() != Rol.ASESINO) escapo = true;
            } else {
                muertos.add(e.getKey());
            }
        }
        terminar(server, escapo ? "¡LA TRIPULACIÓN ESCAPÓ!" : "EL ASESINO GANA",
                escapo ? ChatFormatting.GOLD : ChatFormatting.DARK_RED);
    }

    /** Muerte o desconexión de un participante. */
    void eliminar(MinecraftServer server, ServerPlayer p) {
        listos.remove(p.getUUID());
        if (!enCurso || !participa(p.getUUID()) || !muertos.add(p.getUUID())) return;
        p.setGameMode(GameType.SPECTATOR);

        long asesinosVivos = roles.entrySet().stream()
                .filter(e -> e.getValue() == Rol.ASESINO && !muertos.contains(e.getKey())).count();
        long otrosVivos = roles.entrySet().stream()
                .filter(e -> e.getValue() != Rol.ASESINO && !muertos.contains(e.getKey())).count();
        if (otrosVivos == 0) {
            terminar(server, "EL ASESINO GANA", ChatFormatting.DARK_RED);
        } else if (asesinosVivos == 0) {
            terminar(server, "GANA LA TRIPULACIÓN", ChatFormatting.GOLD);
        }
    }

    void terminar(MinecraftServer server, String resultado, ChatFormatting color) {
        if (!enCurso) return;
        enCurso = false;
        avisar(server, "═════ ⚓ " + resultado + " ⚓ ═════", color);
        for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
            Rol rol = e.getValue();
            String marca = muertos.contains(e.getKey()) ? "✘ " : "✔ ";
            avisar(server, marca + nombres.get(e.getKey()) + " — " + rol.nombre, rol.color);
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            titulo(p, texto(resultado, color), texto("Revisa el chat para ver los roles", ChatFormatting.GRAY));
            if (participa(p.getUUID())) p.setGameMode(GameType.ADVENTURE);
        }
        listos.clear();
        roles.clear();
        muertos.clear();
    }

    static Component texto(String s, ChatFormatting color) {
        return Component.literal(s).withStyle(color, ChatFormatting.BOLD);
    }

    private static void titulo(ServerPlayer p, Component titulo, Component subtitulo) {
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitulo));
        p.connection.send(new ClientboundSetTitleTextPacket(titulo));
    }

    private static void avisar(MinecraftServer server, String s, ChatFormatting color) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(texto(s, color));
    }
}
