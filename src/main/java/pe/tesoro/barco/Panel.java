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

        int x = 6, y = 6, ancho = 160, alto = 50 + e.misiones().size() * 12;
        Arte.pintar(g, "panel", x - 2, y - 2, ancho + 4, alto + 4, 170, 80);

        int colorRol = rol == Rol.ASESINO ? 0xFFE0453A : rol == Rol.CUIDADOR ? ORO : 0xFF6FD3E8;
        escribir(g, "⚓ " + rol.nombre, Fuentes.TITULO, x + 6, y + 3, colorRol);
        escribir(g, "● " + e.monedas(), Fuentes.TEXTO, x + ancho - 36, y + 6, ORO);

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
            if (mc.player.position().distanceTo(p.pos()) <= 2.5) {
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
