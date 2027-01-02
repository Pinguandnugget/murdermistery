package pe.tesoro.barco;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Estado y reglas de una ronda. */
public class Partida {
    static final int GRACIA = 30 * 20;
    static final int DURACION = 8 * 60 * 20;
    static final int ALARMA = 60 * 20;

    int minimo = 6;
    int asesinos = 1;
    int cuidadores = 1;
    boolean evacuacion = false;
    int cooldownRevolver = 8 * 20;
    int cooldownCuchillo = 30 * 20;
    final Mapa mapa = new Mapa();

    private record Tarea(Mapa.Punto punto, int inicio) {}
    private final Map<UUID, Tarea> abiertas = new HashMap<>();
    private final Set<UUID> agachados = new HashSet<>();
    private final Escenas escenas = new Escenas();
    private final Tienda tienda = new Tienda();
    private final Set<UUID> conCuchillo = new HashSet<>();
    private final Escondite escondite = new Escondite();
    private static final int ESPERA = 30 * 20;
    private static final int LIMITE_BARRIDO = 20 * 20;
    private final Map<String, Integer> fallos = new HashMap<>();
    private final Map<String, Integer> libreEn = new HashMap<>();
    private final Map<UUID, Double> cordura = new HashMap<>();
    private final Map<UUID, Integer> monedas = new HashMap<>();
    private final Map<UUID, List<Mapa.Punto>> misiones = new HashMap<>();
    private final Random azar = new Random();

    private final Set<UUID> armados = new HashSet<>();
    private final Set<UUID> vetados = new HashSet<>();
    private final List<ItemEntity> caidos = new ArrayList<>();
    private boolean golpeDeArma = false;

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
        if (evacuacion && mapa.bote() == null) return "Marca primero la zona de botes con /barco bote";

        Collections.shuffle(jugadores);
        roles.clear();
        nombres.clear();
        muertos.clear();
        armados.clear();
        vetados.clear();
        cordura.clear();
        monedas.clear();
        misiones.clear();
        abiertas.clear();
        agachados.clear();
        tienda.reiniciar();
        conCuchillo.clear();
        escondite.reiniciar();
        fallos.clear();
        libreEn.clear();
        for (int i = 0; i < jugadores.size(); i++) {
            ServerPlayer p = jugadores.get(i);
            Rol rol = i < asesinos ? Rol.ASESINO : i < asesinos + cuidadores ? Rol.CUIDADOR : Rol.TRIPULANTE;
            roles.put(p.getUUID(), rol);
            nombres.put(p.getUUID(), p.getName().getString());
            p.setGameMode(GameType.ADVENTURE);
            p.setHealth(p.getMaxHealth());
            p.getInventory().clearContent();
            if (rol == Rol.CUIDADOR) armados.add(p.getUUID());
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
        // Entrega las armas ya, con el gris de la tregua bajando.
        controlarArmas(server);
        for (ServerPlayer p : jugadores) {
            p.getCooldowns().addCooldown(new ItemStack(Armas.REVOLVER), GRACIA);
            p.getCooldowns().addCooldown(new ItemStack(Armas.CUCHILLO), GRACIA);
        }
        return null;
    }

    void tick(MinecraftServer server) {
        if (!enCurso) return;
        ticks++;
        controlarMisiones(server);
        if (enCurso) controlarTienda(server);
        controlarArmas(server);
        escondite.avanzar();
        for (UUID id : roles.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) escondite.tick(p);
        }
        if (!enCurso || !evacuacion) return;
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
            if (p != null && p.position().distanceTo(mapa.bote()) <= 5) {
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
        if (armados.remove(p.getUUID())) soltarRevolver(p);
        quitar(p, Armas.REVOLVER);
        quitar(p, Armas.CUCHILLO);
        escondite.forzarSalida(p);
        Tienda.liberar(p);
        quitarCompras(p);
        p.setGameMode(GameType.SPECTATOR);
        ocultarPanel(p);
        cerrarMision(p);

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
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ocultarPanel(p);
            cerrarMision(p);
            escondite.forzarSalida(p);
            Tienda.liberar(p);
            if (participa(p.getUUID())) quitarCompras(p);
        }
        avisar(server, "═════ ⚓ " + resultado + " ⚓ ═════", color);
        for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
            Rol rol = e.getValue();
            String marca = muertos.contains(e.getKey()) ? "✘ " : "✔ ";
            avisar(server, marca + nombres.get(e.getKey()) + " — " + rol.nombre, rol.color);
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            titulo(p, texto(resultado, color), texto("Revisa el chat para ver los roles", ChatFormatting.GRAY));
            if (participa(p.getUUID())) {
                quitar(p, Armas.REVOLVER);
                quitar(p, Armas.CUCHILLO);
                p.setGameMode(GameType.ADVENTURE);
            }
        }
        tienda.reiniciar();
        caidos.forEach(ItemEntity::discard);
        caidos.clear();
        armados.clear();
        vetados.clear();
        listos.clear();
        roles.clear();
        muertos.clear();
    }

    private boolean vivo(UUID id) {
        return enCurso && participa(id) && !muertos.contains(id);
    }

    /** Daño permitido entre jugadores de la ronda: solo el de las armas. */
    boolean permitirDanio(ServerPlayer victima, Object atacante) {
        if (!enCurso || !participa(victima.getUUID())) return true;
        if (escondite.protegido(victima.getUUID())) return false;
        if (enGracia()) return false;
        return !(atacante instanceof ServerPlayer) || golpeDeArma;
    }

    void disparar(ServerPlayer p) {
        ItemStack arma = p.getMainHandItem();
        if (!vivo(p.getUUID()) || !armados.contains(p.getUUID()) || p.getCooldowns().isOnCooldown(arma)) return;
        if (arma.getItem() != Armas.REVOLVER || enGracia()) return;
        p.getCooldowns().addCooldown(arma, cooldownRevolver);
        ServerPlayer victima = Armas.disparar(p);
        if (victima == null || !vivo(victima.getUUID())) return;
        boolean inocente = roles.get(victima.getUUID()) != Rol.ASESINO;
        if (inocente) {
            armados.remove(p.getUUID());
            vetados.add(p.getUUID());
            quitar(p, Armas.REVOLVER);
            soltarRevolver(p);
            titulo(p, texto("Mataste a un inocente", ChatFormatting.RED),
                    texto("No podrás volver a usar el revólver", ChatFormatting.GRAY));
        }
        matar(p, victima);
    }

    void apunalar(ServerPlayer p, ServerPlayer victima) {
        ItemStack arma = p.getMainHandItem();
        if (!vivo(p.getUUID()) || !vivo(victima.getUUID()) || roles.get(p.getUUID()) != Rol.ASESINO) return;
        if (escondite.escondido(p.getUUID())) return;
        if (enGracia() || p.getCooldowns().isOnCooldown(arma)) return;
        p.getCooldowns().addCooldown(arma, cooldownCuchillo);
        matar(p, victima);
    }

    private void matar(ServerPlayer autor, ServerPlayer victima) {
        ServerLevel mundo = (ServerLevel) victima.level();
        golpeDeArma = true;
        try {
            victima.hurtServer(mundo, mundo.damageSources().playerAttack(autor), 1000F);
            if (enCurso && roles.get(autor.getUUID()) == Rol.ASESINO) monedas.merge(autor.getUUID(), 100, Integer::sum);
        } finally {
            golpeDeArma = false;
        }
    }

    private void soltarRevolver(ServerPlayer p) {
        ItemEntity arma = new ItemEntity(p.level(), p.getX(), p.getY() + 0.5, p.getZ(),
                new ItemStack(Armas.REVOLVER));
        arma.setDeltaMovement(Vec3.ZERO);
        arma.setNeverPickUp();
        arma.setUnlimitedLifetime();
        arma.setInvulnerable(true);
        arma.setGlowingTag(true);
        p.level().addFreshEntity(arma);
        caidos.add(arma);
    }

    /** Mantiene cada arma con su dueño y entrega los revólveres caídos. */
    private void controlarArmas(MinecraftServer server) {
        for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || muertos.contains(e.getKey())) continue;
            fijar(p, Armas.REVOLVER, armados.contains(e.getKey()));
            fijar(p, Armas.CUCHILLO, conCuchillo.contains(e.getKey()));
            // Borra la copia que queda en el suelo si alguien intenta tirar su arma.
            for (ItemEntity suelta : p.level().getEntitiesOfClass(ItemEntity.class,
                    p.getBoundingBox().inflate(6), i -> esArma(i.getItem()) && !caidos.contains(i)
                            && tienda.granadas.stream().noneMatch(g -> g.entidad == i))) {
                suelta.discard();
            }
        }
        for (ItemEntity arma : new ArrayList<>(caidos)) {
            if (!arma.isAlive()) {
                caidos.remove(arma);
                continue;
            }
            for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
                UUID id = e.getKey();
                if (e.getValue() == Rol.ASESINO || muertos.contains(id)
                        || vetados.contains(id) || armados.contains(id)) continue;
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p == null || p.level() != arma.level() || p.distanceTo(arma) > 1.5F) continue;
                e.setValue(Rol.CUIDADOR);
                armados.add(id);
                arma.discard();
                caidos.remove(arma);
                titulo(p, texto("⚓ CUIDADOR ⚓", ChatFormatting.GOLD),
                        texto("Recogiste el revólver", ChatFormatting.WHITE));
                break;
            }
        }
    }

    private static void ocultarPanel(ServerPlayer p) {
        ServerPlayNetworking.send(p, new Estado(-1, 0, 0, 0, List.of(), List.of()));
    }

    /** Cordura, monedas y avance de misiones de cada jugador vivo. */
    private void controlarMisiones(MinecraftServer server) {
        List<ServerPlayer> enloquecidos = new ArrayList<>();
        for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
            UUID id = e.getKey();
            Rol rol = e.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || muertos.contains(id)) continue;

            List<Mapa.Punto> mias = misiones.computeIfAbsent(id, k -> new ArrayList<>());
            while (mias.size() < 2) {
                List<Mapa.Punto> libres = mapa.misiones().stream()
                        .filter(m -> mias.stream().noneMatch(x -> x.mision() == m.mision())).toList();
                if (libres.isEmpty()) break;
                mias.add(libres.get(azar.nextInt(libres.size())));
            }

            // Agacharse junto al punto empieza la misión; volver a agacharse la cancela.
            boolean agachado = p.isShiftKeyDown() && !escondite.escondido(id);
            if (agachado && agachados.add(id)) {
                if (abiertas.containsKey(id)) cerrarMision(p);
                else mias.stream().filter(m -> p.position().distanceTo(m.pos()) <= 2.5).findFirst()
                        .ifPresent(m -> abrirMision(p, m));
            }
            if (!agachado) agachados.remove(id);
            Tarea tarea = abiertas.get(id);
            if (tarea != null) {
                Mision m = tarea.punto().mision();
                if (p.position().distanceTo(tarea.punto().pos()) > alcance(m)) cerrarMision(p);
                else if (m == Mision.COCINAR) {
                    if (escenas.tickCocina(p)) finMision(p, true);
                } else if (m == Mision.TRAPEAR) {
                    escenas.tickBarrido(p);
                    int usado = ticks - tarea.inicio();
                    if (usado >= LIMITE_BARRIDO) {
                        abiertas.put(id, new Tarea(tarea.punto(), ticks));
                        fallar(p);
                        if (abiertas.containsKey(id)) { // primer fallo: otra oportunidad
                            escenas.limpiar(p);
                            escenas.esparcirBasura(p, tarea.punto().pos());
                        }
                    } else if (usado % 20 == 0) {
                        p.connection.send(new ClientboundSetActionBarTextPacket(texto(
                                "Mantén clic derecho para barrer · " + (LIMITE_BARRIDO - usado) / 20 + " s",
                                ChatFormatting.GOLD)));
                    }
                } else animar(p, m);
            }

            if (rol == Rol.ASESINO && ticks % 300 == 0) monedas.merge(id, 5, Integer::sum);
            // Sin puntos de misión marcados no se pierde cordura.
            if (rol != Rol.ASESINO && !enGracia() && !mapa.misiones().isEmpty()) {
                double nueva = cordura.getOrDefault(id, 100.0) - (rol == Rol.CUIDADOR ? 15.0 : 20.0) / 1200;
                cordura.put(id, Math.max(0, nueva));
                if (nueva <= 0) enloquecidos.add(p);
            }
            if (ticks % 2 == 0) {
                ServerPlayNetworking.send(p, new Estado(rol.ordinal(),
                        (int) Math.ceil(cordura.getOrDefault(id, 100.0)), monedas.getOrDefault(id, 0),
                        0, List.copyOf(mias),
                        mias.stream().map(m -> segundosDeEspera(id, m.mision())).toList()));
            }
        }
        // Fuera del recorrido: una muerte puede terminar la ronda.
        for (ServerPlayer p : enloquecidos) {
            if (!enCurso) return;
            ServerLevel mundo = (ServerLevel) p.level();
            p.hurtServer(mundo, mundo.damageSources().magic(), 1000F);
        }
    }

    private static void quitarCompras(ServerPlayer p) {
        for (Articulo a : Articulo.values()) quitar(p, a.objeto.get());
    }

    /** Pide abrir la tienda (-1) o compra un artículo. */
    void compra(ServerPlayer p, int numero) {
        UUID id = p.getUUID();
        if (!vivo(id) || escondite.escondido(id)) return;
        boolean asesino = roles.get(id) == Rol.ASESINO;
        if (numero < 0) {
            ServerPlayNetworking.send(p, new AbrirTienda(asesino));
            return;
        }
        if (numero >= Articulo.values().length) return;
        Articulo a = Articulo.values()[numero];
        int dinero = monedas.getOrDefault(id, 0);
        if (a.deAsesino != asesino) return;
        if (dinero < a.precio) {
            aviso(p, "No te alcanzan las monedas", ChatFormatting.RED);
            return;
        }
        if (a == Articulo.CUCHILLO) {
            if (!conCuchillo.add(id)) {
                aviso(p, "Ya tienes el cuchillo", ChatFormatting.GRAY);
                return;
            }
        } else if (a == Articulo.APAGON) {
            if (tienda.apagon > 0) return;
            tienda.apagon = 20 * 20;
        } else {
            var inv = p.getInventory();
            int libre = -1;
            for (int i = 2; i < 8 && libre < 0; i++) if (inv.getItem(i).isEmpty()) libre = i;
            if (libre < 0) {
                aviso(p, "No tienes espacio", ChatFormatting.RED);
                return;
            }
            inv.setItem(libre, new ItemStack(a.objeto.get()));
        }
        monedas.put(id, dinero - a.precio);
        aviso(p, "✔ Compraste: " + a.nombre, ChatFormatting.GOLD);
    }

    /** Clic derecho con un objeto comprado. Devuelve true si lo era. */
    boolean usarObjeto(ServerPlayer p, ItemStack arma) {
        UUID id = p.getUUID();
        Item item = arma.getItem();
        if (!vivo(id) || escondite.escondido(id)) return false;
        ServerLevel mundo = (ServerLevel) p.level();
        if (item == Armas.COMIDA) {
            cordura.put(id, Math.min(100, cordura.getOrDefault(id, 100.0) + 15));
            mundo.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 1F, 1F);
        } else if (item == Armas.SODA) {
            p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, false, false));
        } else if (item == Armas.SILBATO) {
            for (ServerPlayer otro : mundo.players()) {
                mundo.playSound(null, otro.getX(), otro.getY(), otro.getZ(),
                        SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1F, 2F);
            }
        } else if (item == Armas.GRANADA) {
            if (enGracia()) return true;
            tienda.lanzar(p);
        } else if (item == Armas.PARALIZADOR) {
            ServerPlayer victima = Armas.objetivo(p, 4);
            if (enGracia() || victima == null || !vivo(victima.getUUID())) return true;
            tienda.paralizar(victima);
        } else {
            return false;
        }
        arma.shrink(1);
        return true;
    }

    /** Apagón, parálisis y granadas. */
    private void controlarTienda(MinecraftServer server) {
        if (tienda.apagon > 0) tienda.apagon--;
        for (Map.Entry<UUID, Rol> e : roles.entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && !muertos.contains(e.getKey())) tienda.afectar(p, e.getValue() == Rol.ASESINO);
        }
        for (var it = tienda.paralizados.entrySet().iterator(); it.hasNext(); ) {
            var quieto = it.next();
            if (quieto.setValue(quieto.getValue() - 1) > 1) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(quieto.getKey());
            if (p != null) Tienda.liberar(p);
            it.remove();
        }
        List<Tienda.Granada> listas = new ArrayList<>();
        for (Tienda.Granada g : tienda.granadas) if (--g.mecha <= 0) listas.add(g);
        tienda.granadas.removeAll(listas);
        for (Tienda.Granada g : listas) {
            if (!enCurso) return;
            ServerLevel mundo = (ServerLevel) g.entidad.level();
            Vec3 centro = g.entidad.position();
            g.entidad.discard();
            Tienda.explotar(mundo, centro);
            ServerPlayer autor = server.getPlayerList().getPlayer(g.autor);
            for (ServerPlayer v : new ArrayList<>(mundo.players())) {
                if (!enCurso) return;
                if (vivo(v.getUUID()) && v.position().distanceTo(centro) <= 3 && autor != null) matar(autor, v);
            }
        }
    }

    private static void aviso(ServerPlayer p, String s, ChatFormatting color) {
        p.connection.send(new ClientboundSetActionBarTextPacket(texto(s, color)));
    }

    void rejillas(ServerPlayer p, Viajar pedido) {
        if (vivo(p.getUUID()) && roles.get(p.getUUID()) == Rol.ASESINO) escondite.pedido(p, mapa, pedido);
    }

    /** Clic derecho en una alcantarilla: solo el Asesino vivo puede meterse. */
    boolean usarAlcantarilla(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        if (!vivo(p.getUUID()) || roles.get(p.getUUID()) != Rol.ASESINO) return false;
        cerrarMision(p);
        escondite.entrar(p, pos);
        return true;
    }

    private static double alcance(Mision m) { return m == Mision.TRAPEAR ? 4.5 : 3.5; }

    private int segundosDeEspera(UUID id, Mision m) {
        return Math.max(0, (libreEn.getOrDefault(id + ":" + m, 0) - ticks + 19) / 20);
    }

    /** Segundo error en la misma misión: fuera del minijuego y 30 segundos de espera. */
    void fallar(ServerPlayer p) {
        Tarea tarea = abiertas.get(p.getUUID());
        if (tarea == null) return;
        String clave = p.getUUID() + ":" + tarea.punto().mision();
        if (fallos.merge(clave, 1, Integer::sum) < 2) {
            p.connection.send(new ClientboundSetActionBarTextPacket(
                    texto("✘ Fallo 1 de 2", ChatFormatting.RED)));
            return;
        }
        fallos.remove(clave);
        libreEn.put(clave, ticks + ESPERA);
        cerrarMision(p);
        p.connection.send(new ClientboundSetActionBarTextPacket(
                texto("✘ Fallaste. Vuelve a intentarlo en 30 s", ChatFormatting.RED)));
    }

    private void abrirMision(ServerPlayer p, Mapa.Punto punto) {
        if (segundosDeEspera(p.getUUID(), punto.mision()) > 0) return;
        abiertas.put(p.getUUID(), new Tarea(punto, ticks));
        if (punto.mision() == Mision.TRAPEAR) {
            escenas.esparcirBasura(p, punto.pos());
            p.getInventory().setItem(1, new ItemStack(Armas.ESCOBA));
            elegirCasilla(p, 1);
            p.connection.send(new ClientboundSetActionBarTextPacket(
                    texto("Mantén clic derecho para barrer la basura", ChatFormatting.GOLD)));
        } else {
            if (punto.mision() == Mision.COCINAR) escenas.cocinar(p);
            ServerPlayNetworking.send(p, new AbrirMision(punto.mision().ordinal()));
        }
    }

    void barrer(ServerPlayer p) {
        Tarea tarea = abiertas.get(p.getUUID());
        if (tarea != null && tarea.punto().mision() == Mision.TRAPEAR && escenas.barrer(p)) finMision(p, true);
    }

    void voltear(ServerPlayer p, boolean acierto) {
        Tarea tarea = abiertas.get(p.getUUID());
        if (tarea == null || tarea.punto().mision() != Mision.COCINAR) return;
        if (acierto) escenas.voltear(p);
        else fallar(p);
    }

    private static void elegirCasilla(ServerPlayer p, int casilla) {
        p.getInventory().setSelectedSlot(casilla);
        p.connection.send(new ClientboundSetHeldSlotPacket(casilla));
    }

    /** El cliente terminó o cerró su minijuego. */
    void finMision(ServerPlayer p, boolean completada) {
        UUID id = p.getUUID();
        Tarea tarea = abiertas.remove(id);
        if (tarea != null) terminarEscena(p, tarea.punto().mision());
        quitarHerramientas(p);
        if (tarea == null || !completada || !vivo(id) || ticks - tarea.inicio() < 15) return;
        if (p.position().distanceTo(tarea.punto().pos()) > alcance(tarea.punto().mision())) return;
        if (!misiones.getOrDefault(id, new ArrayList<>()).remove(tarea.punto())) return;
        fallos.remove(id + ":" + tarea.punto().mision());
        if (roles.get(id) == Rol.ASESINO) monedas.merge(id, 15, Integer::sum);
        else {
            monedas.merge(id, 25, Integer::sum);
            cordura.put(id, Math.min(100, cordura.getOrDefault(id, 100.0) + 35));
        }
        p.connection.send(new ClientboundSetActionBarTextPacket(texto("✔ Misión completada", ChatFormatting.GREEN)));
    }

    private void cerrarMision(ServerPlayer p) {
        Tarea tarea = abiertas.remove(p.getUUID());
        if (tarea != null) {
            terminarEscena(p, tarea.punto().mision());
            ServerPlayNetworking.send(p, new AbrirMision(-1));
        }
        quitarHerramientas(p);
    }

    private void terminarEscena(ServerPlayer p, Mision m) {
        escenas.limpiar(p);
        if (m == Mision.TRAPEAR) {
            p.stopUsingItem();
            elegirCasilla(p, 0);
        }
        if (m == Mision.COCINAR) ServerPlayNetworking.send(p, new AbrirMision(-1));
    }

    private static void quitarHerramientas(ServerPlayer p) {
        quitar(p, Armas.ESCOBA);
        quitar(p, Armas.LLAVE_INGLESA);
        quitar(p, Armas.SARTEN);
        quitar(p, Armas.TABLILLA);
    }

    /** Lo que ven los demás: herramienta en la mano izquierda, brazo en movimiento, sonido y partículas. */
    private void animar(ServerPlayer p, Mision mision) {
        Item herramienta = switch (mision) {
            case MOTOR -> Armas.LLAVE_INGLESA;
                        case CARGA -> Armas.TABLILLA;
            default -> null;
        };
        if (herramienta != null && p.getOffhandItem().getItem() != herramienta) {
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(herramienta));
        }
        if (ticks % 8 != 0 || mision == Mision.DORMIR) return;
        p.swing(InteractionHand.OFF_HAND, true);
        ServerLevel mundo = (ServerLevel) p.level();
        Vec3 frente = p.position().add(p.getViewVector(1.0F).multiply(1, 0, 1).scale(0.9));
        var particula = switch (mision) {
            case MOTOR -> ParticleTypes.CRIT;
            case RADIO -> ParticleTypes.NOTE;
            default -> null;
        };
        if (particula != null) {
            mundo.sendParticles(particula, frente.x, frente.y + 1.1, frente.z, 5, 0.2, 0.1, 0.2, 0.01);
        }
    }

    private static boolean esArma(ItemStack s) {
        Item i = s.getItem();
        return i == Armas.REVOLVER || i == Armas.CUCHILLO || i == Armas.ESCOBA
                || i == Armas.LLAVE_INGLESA || i == Armas.SARTEN || i == Armas.TABLILLA;
    }

    /** Deja el objeto solo en la primera casilla, o lo quita si no corresponde. */
    private static void fijar(ServerPlayer p, Item item, boolean loTiene) {
        if (p.containerMenu.getCarried().getItem() == item) p.containerMenu.setCarried(ItemStack.EMPTY);
        var inv = p.getInventory();
        if (!loTiene) {
            quitar(p, item);
            return;
        }
        for (int i = 1; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() == item) inv.setItem(i, ItemStack.EMPTY);
        }
        if (inv.getItem(0).getItem() != item) inv.setItem(0, new ItemStack(item));
    }

    private static void quitar(ServerPlayer p, Item item) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() == item) inv.setItem(i, ItemStack.EMPTY);
        }
    }

    static Component texto(String s, ChatFormatting color) {
        return Component.literal(s).withStyle(color, ChatFormatting.BOLD);
    }

    private static void titulo(ServerPlayer p, Component titulo, Component subtitulo) {
        p.connection.send(new ClientboundSetSubtitleTextPacket(
                subtitulo.copy().withStyle(s -> s.withFont(Fuentes.TEXTO))));
        p.connection.send(new ClientboundSetTitleTextPacket(
                titulo.copy().withStyle(s -> s.withFont(Fuentes.TITULO))));
    }

    private static void avisar(MinecraftServer server, String s, ChatFormatting color) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(texto(s, color));
    }
}
