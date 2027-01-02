package pe.tesoro.barco;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Panel de la ronda, con estilo de crucero: azul marino, dorado y crema. */
final class Panel {
    static Estado estado = null;

    private static final int ORO = 0xFFD6A83E, CREMA = 0xFFF3E9D0;
    private static final String[] FLECHAS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    static void dibujar(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Estado e = estado;
        if (e == null || e.rol() < 0 || mc.player == null) return;
        Rol rol = Rol.values()[e.rol()];
        if (Cocina.activa) { // la escena de cocina usa toda la pantalla
            Cocina.dibujar(g, delta.getGameTimeDeltaPartialTick(false));
            return;
        }

        if (rol != Rol.ASESINO && e.cordura() < 30) locura(g, (30 - e.cordura()) / 30F);

        marcadores(g, mc, e, delta.getGameTimeDeltaPartialTick(false));

        int x = 6, y = 6, ancho = 160, alto = 50 + e.misiones().size() * 12;
        Arte.pintar(g, "panel", x - 2, y - 2, ancho + 4, alto + 4, 170, 80);

        int colorRol = rol == Rol.ASESINO ? 0xFFE0453A : rol == Rol.CUIDADOR ? ORO : 0xFF6FD3E8;
        escribir(g, "⚓ " + rol.nombre, Fuentes.TITULO, x + 6, y + 3, colorRol);
        // Los iconos de efectos ocupan la esquina: el cuadro baja si hay alguno.
        cajaMonedas(g, g.guiWidth() - 66, mc.player.getActiveEffects().isEmpty() ? 6 : 30, e.monedas());

        if (rol == Rol.ASESINO) {
            escribir(g, "Misiones falsas", Fuentes.TEXTO, x + 6, y + 22, CREMA);
        } else {
            escribir(g, "Cordura", Fuentes.TEXTO, x + 6, y + 22, CREMA);
            int bx = x + 52, bw = ancho - 60;
            g.fill(bx - 1, y + 23, bx + bw + 1, y + 31, ORO);
            g.fill(bx, y + 24, bx + bw, y + 30, 0xFF07122A);
            g.fill(bx, y + 24, bx + bw * e.cordura() / 100, y + 30,
                    e.cordura() < 30 ? 0xFFA43CC4 : 0xFF3FBF9B);
        }
        g.fill(x + 6, y + 36, x + ancho - 6, y + 37, ORO);

        int fila = y + 42;
        for (Mapa.Punto p : e.misiones()) {
            double dx = p.x() - mc.player.getX(), dz = p.z() - mc.player.getZ();
            double angulo = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
            int i = Math.floorMod((int) Math.round(angulo / 45.0), 8);
            int metros = (int) Math.sqrt(dx * dx + dz * dz);
            escribir(g, FLECHAS[i] + " " + p.mision().nombre + " · " + metros + "m",
                    Fuentes.TEXTO, x + 6, fila, CREMA);
            fila += 12;
            if (mc.player.position().distanceTo(p.pos()) <= 2.5 && e.esperas().get(e.misiones().indexOf(p)) == 0) {
                escribir(g, "Agáchate para empezar", Fuentes.TEXTO,
                        g.guiWidth() / 2 - 56, g.guiHeight() / 2 + 14, ORO);
            }
        }

        if (e.progreso() > 0) {
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2 + 24;
            g.fill(cx - 52, cy - 1, cx + 52, cy + 7, ORO);
            g.fill(cx - 51, cy, cx + 51, cy + 6, 0xFF0B1D3A);
            g.fill(cx - 50, cy + 1, cx - 50 + e.progreso(), cy + 5, 0xFF3FBF9B);
        }
    }

    /** Cuadro marrón brillante con las monedas. */
    static void cajaMonedas(GuiGraphicsExtractor g, int x, int y, int monedas) {
        Arte.pintar(g, "monedas", x, y, 60, 30, 60, 30);
        Arte.pintar(g, "moneda", x + 8, y + 8, 14, 14, 14, 14);
        escribir(g, String.valueOf(monedas), Fuentes.TITULO, x + 27, y + 7, 0xFFFFE9A8);
    }

    /** Proyecta cada punto de misión a la pantalla y muestra su nombre o su espera. */
    private static void marcadores(GuiGraphicsExtractor g, Minecraft mc, Estado e, float parcial) {
        var ojo = mc.player.getEyePosition(parcial);
        double giro = Math.toRadians(mc.player.getViewYRot(parcial));
        double incl = Math.toRadians(mc.player.getViewXRot(parcial));
        double sy = Math.sin(giro), cy = Math.cos(giro), sp = Math.sin(incl), cp = Math.cos(incl);
        double escala = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        for (int i = 0; i < e.misiones().size(); i++) {
            Mapa.Punto p = e.misiones().get(i);
            double dx = p.x() - ojo.x, dy = p.y() + 2.0 - ojo.y, dz = p.z() - ojo.z;
            double fondo = -dx * sy * cp - dy * sp + dz * cy * cp;
            if (fondo < 0.3) continue;
            double lado = -dx * cy - dz * sy;
            double alto = -dx * sy * sp + dy * cp + dz * cy * sp;
            int px = (int) (g.guiWidth() / 2.0 + lado / fondo * escala);
            int py = (int) (g.guiHeight() / 2.0 - alto / fondo * escala);
            int espera = e.esperas().get(i);
            String texto = espera > 0 ? "⏳ " + espera + " s" : "◆ " + p.mision().nombre;
            var linea = Component.literal(texto).withStyle(s -> s.withFont(Fuentes.TEXTO));
            int mitad = mc.font.width(linea) / 2;
            g.fill(px - mitad - 5, py - 3, px + mitad + 5, py + 12, espera > 0 ? 0xFFE0453A : ORO);
            g.fill(px - mitad - 4, py - 2, px + mitad + 4, py + 11, 0xE60B1D3A);
            g.text(mc.font, linea, px - mitad, py, espera > 0 ? 0xFFFF8A80 : CREMA, true);
        }
    }

    /** Bordes morados que crecen al perder la cordura. */
    private static void locura(GuiGraphicsExtractor g, float fuerza) {
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < 12; i++) {
            int color = ((int) (fuerza * (12 - i) * 11) << 24) | 0x3A0750;
            int d = i * 4;
            g.fill(d, d, w - d, d + 4, color);
            g.fill(d, h - d - 4, w - d, h - d, color);
            g.fill(d, d + 4, d + 4, h - d - 4, color);
            g.fill(w - d - 4, d + 4, w - d, h - d - 4, color);
        }
    }

    private static void escribir(GuiGraphicsExtractor g, String s, FontDescription fuente, int x, int y, int color) {
        g.text(Minecraft.getInstance().font,
                Component.literal(s).withStyle(estilo -> estilo.withFont(fuente)), x, y, color, true);
    }
}
