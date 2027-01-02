package pe.tesoro.barco;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Fundido a negro, vista a través de las ranuras y pantalla de viaje. */
final class VistaRejilla {
    private static final String[] FRASES = {
        "Arrastrándote por los conductos...", "Algo gotea sobre tu cabeza...",
        "Cuidado, no hagas ruido...", "Buscando la salida correcta..."};
    private static int fase = 0, ticks = 100, viaje = 0, duracion = 0;
    private static boolean dentro = false;

    static boolean dentro() { return dentro && viaje == 0; }

    static void recibir(int nueva, int total) {
        if (nueva == 0) {
            reiniciar();
        } else if (nueva == 3) {
            viaje = 1;
            duracion = total;
        } else {
            fase = nueva;
            ticks = 0;
        }
    }

    static void reiniciar() {
        fase = viaje = duracion = 0;
        ticks = 100;
        dentro = false;
        if (MapaRejillas.abierto != null) MapaRejillas.abierto.onClose();
    }

    static void tick() {
        if (ticks < 100) ticks++;
        if (ticks == 10 && fase != 0) dentro = fase == 1; // el cambio ocurre con la pantalla negra
        if (viaje > 0 && ++viaje > duracion + 12) viaje = 0;
    }

    static void dibujar(GuiGraphicsExtractor g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        float parcial = delta.getGameTimeDeltaPartialTick(false);
        if (dentro) {
            // Barrotes opacos; solo se ve por las cuatro ranuras.
            int ranura = h / 11, paso = h / 6;
            int inicio = (h - (paso * 3 + ranura)) / 2;
            int y = 0;
            for (int i = 0; i < 4; i++) {
                int arriba = inicio + i * paso;
                barrote(g, y, arriba, w);
                y = arriba + ranura;
            }
            barrote(g, y, h, w);
            g.fill(0, 0, w / 14, h, 0xFF08090C);
            g.fill(w - w / 14, 0, w, h, 0xFF08090C);
        }
        float t = ticks + parcial;
        if (fase != 0 && t < 22) {
            float alfa = t < 9 ? t / 9F : t < 12 ? 1F : Math.max(0, (22 - t) / 10F);
            g.fill(0, 0, w, h, (int) (alfa * 255) << 24);
        }
        if (viaje > 0) viajando(g, w, h, viaje + parcial);
    }

    private static void viajando(GuiGraphicsExtractor g, int w, int h, float t) {
        float alfa = t < 8 ? t / 8F : t < duracion ? 1F : Math.max(0, (duracion + 12 - t) / 12F);
        g.fill(0, 0, w, h, (int) (alfa * 255) << 24);
        if (t < 8 || t >= duracion) return;
        int cx = w / 2, cy = h / 2 - 12;
        // Timón girando.
        for (int i = 0; i < 8; i++) {
            double a = t * 0.18 + i * Math.PI / 4;
            for (int r = 6; r <= 18; r += 3) {
                int px = cx + (int) (Math.cos(a) * r), py = cy + (int) (Math.sin(a) * r);
                g.fill(px - 1, py - 1, px + 2, py + 2, r == 18 ? 0xFFF3E9D0 : 0xFFD6A83E);
            }
        }
        centrado(g, FRASES[(int) (t / 40) % FRASES.length], Fuentes.TITULO, cx, cy + 30, 0xFFF3E9D0);
        g.fill(cx - 82, cy + 50, cx + 82, cy + 58, 0xFFD6A83E);
        g.fill(cx - 81, cy + 51, cx + 81, cy + 57, 0xFF0B1D3A);
        g.fill(cx - 80, cy + 52, cx - 80 + (int) (160 * t / duracion), cy + 56, 0xFF3FBF9B);
        centrado(g, (int) Math.ceil((duracion - t) / 20) + " s", Fuentes.TEXTO, cx, cy + 64, 0xFF9AA4B8);
    }

    private static void centrado(GuiGraphicsExtractor g, String s, FontDescription fuente, int cx, int y, int color) {
        var font = Minecraft.getInstance().font;
        var linea = Component.literal(s).withStyle(e -> e.withFont(fuente));
        g.text(font, linea, cx - font.width(linea) / 2, y, color, true);
    }

    private static void barrote(GuiGraphicsExtractor g, int y0, int y1, int w) {
        if (y1 <= y0) return;
        g.fill(0, y0, w, y1, 0xFF14161C);
        g.fill(0, y0, w, Math.min(y1, y0 + 3), 0xFF4A4E5A); // brillo del borde de metal
        g.fill(0, Math.max(y0, y1 - 3), w, y1, 0xFF050608);
    }
}
