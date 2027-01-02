package pe.tesoro.barco;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Fundido a negro y vista a través de las ranuras. */
final class VistaRejilla {
    private static int fase = 0, ticks = 100;
    private static boolean dentro = false;

    static void recibir(int nueva) {
        if (nueva == 0) {
            reiniciar();
            return;
        }
        fase = nueva;
        ticks = 0;
    }

    static void reiniciar() {
        fase = 0;
        ticks = 100;
        dentro = false;
    }

    static void tick() {
        if (ticks < 100) ticks++;
        if (ticks == 10 && fase != 0) dentro = fase == 1; // el cambio ocurre con la pantalla negra
    }

    static void dibujar(GuiGraphicsExtractor g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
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
        float t = ticks + delta.getGameTimeDeltaPartialTick(false);
        if (fase != 0 && t < 22) {
            float alfa = t < 9 ? t / 9F : t < 12 ? 1F : Math.max(0, (22 - t) / 10F);
            g.fill(0, 0, w, h, (int) (alfa * 255) << 24);
        }
    }

    private static void barrote(GuiGraphicsExtractor g, int y0, int y1, int w) {
        if (y1 <= y0) return;
        g.fill(0, y0, w, y1, 0xFF14161C);
        g.fill(0, y0, w, Math.min(y1, y0 + 3), 0xFF4A4E5A); // brillo del borde de metal
        g.fill(0, Math.max(y0, y1 - 3), w, y1, 0xFF050608);
    }
}
