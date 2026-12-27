package pe.tesoro.barco;

import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Ventana de cada misión. No tapa toda la pantalla para poder vigilar. */
class Minijuego extends Screen {
    private static final int W = 240, H = 160;
    private static final int ORO = 0xFFD6A83E, CREMA = 0xFFF3E9D0, MARINO = 0xF00B1D3A, VERDE = 0xFF3FBF9B;
    private static final int[] CABLES = {0xFFE0453A, 0xFF3A7BE0, 0xFFF2D13A, 0xFF4FC95A};
    static Minijuego abierto = null;

    private final Mision mision;
    private final Random azar = new Random();
    private int x, y, ticks = 0, ganado = 0;
    private boolean terminado = false, pulsando = false;
    private double mx, my;

    private final List<Integer> destinos = new ArrayList<>(List.of(0, 1, 2, 3));
    private final boolean[] unidos = new boolean[4];
    private int cable = -1;
    private final int meta = 15 + azar.nextInt(71);
    private int dial = 0, sintonia = 0;
    private final int cajas = 5 + azar.nextInt(8);
    private double comido = 0;
    private int errores = 0, destello = 0, reloj = 400;
    private int pesadillaX, pesadillaY, pesadilla = 0;

    private void fallar() {
        errores++;
        destello = 10;
        ClientPlayNetworking.send(new Fallo());
    }

    Minijuego(Mision mision) {
        super(Component.literal(mision.nombre));
        this.mision = mision;
        Collections.shuffle(destinos);
    }

    @Override
    protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float parcial) {}

    @Override
    public void tick() {
        ticks++;
        if (destello > 0) destello--;
        if (ganado > 0) {
            if (++ganado > 15) onClose();
            return;
        }
        switch (mision) {
            case RADIO -> {
                sintonia = Math.abs(dial - meta) <= 3 ? sintonia + 1 : 0;
                if (sintonia >= 30) ganar();
                else if (--reloj <= 0) {
                    reloj = 400;
                    fallar();
                }
            }
            case COMER -> {
                if (pulsando && sobre(W / 2 - 40, 55, 80, 70)) comido += 1.25;
                if (comido >= 100) ganar();
            }
            case DORMIR -> {
                if (ticks == 30 || ticks == 80 || ticks == 130) {
                    pesadilla = 30;
                    pesadillaX = 20 + azar.nextInt(W - 90);
                    pesadillaY = 45 + azar.nextInt(70);
                } else if (pesadilla > 0 && --pesadilla == 0) fallar();
                if (ticks >= 180) ganar();
            }
            default -> {}
        }
    }

    private void ganar() {
        if (terminado) return;
        terminado = true;
        ganado = 1;
        ClientPlayNetworking.send(new FinMision(true));
    }

    @Override
    public void removed() {
        abierto = null;
        if (!terminado) {
            terminado = true;
            ClientPlayNetworking.send(new FinMision(false));
        }
        super.removed();
    }

    /** Cierre ordenado por el servidor: no hace falta responder. */
    void cancelar() {
        terminado = true;
        onClose();
    }

    private boolean sobre(int rx, int ry, int rw, int rh) {
        return mx >= x + rx && mx < x + rx + rw && my >= y + ry && my < y + ry + rh;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doble) {
        mx = e.x();
        my = e.y();
        pulsando = true;
        if (ganado > 0) return true;
        switch (mision) {
            case MOTOR -> {
                for (int i = 0; i < 4; i++) if (!unidos[i] && sobre(14, 40 + i * 27, 40, 16)) cable = i;
            }
            case RADIO -> moverDial();
            case CARGA -> {
                for (int i = 0; i < 8; i++) {
                    if (!sobre(14 + i * 27, 130, 24, 18)) continue;
                    if (i + 5 == cajas) ganar();
                    else fallar();
                }
            }
            case DORMIR -> {
                if (pesadilla > 0 && sobre(pesadillaX, pesadillaY, 70, 22)) pesadilla = 0;
            }
            default -> {}
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        mx = e.x();
        my = e.y();
        if (mision == Mision.RADIO) moverDial();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        mx = e.x();
        my = e.y();
        pulsando = false;
        if (mision == Mision.COMER && comido > 5 && comido < 100 && ganado == 0) {
            comido = 0;
            fallar();
        }
        if (mision == Mision.MOTOR && cable >= 0) {
            for (int j = 0; j < 4; j++) {
                if (!sobre(W - 54, 40 + j * 27, 40, 16)) continue;
                if (destinos.get(j) == cable) unidos[cable] = true;
                else fallar();
            }
            cable = -1;
            if (unidos[0] && unidos[1] && unidos[2] && unidos[3]) ganar();
        }
        return true;
    }

    private void moverDial() {
        if (sobre(14, 80, W - 28, 30)) dial = (int) Math.round((mx - x - 20) * 100 / (W - 40));
        dial = Math.max(0, Math.min(100, dial));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float parcial) {
        mx = mouseX;
        my = mouseY;
        // Entrada deslizándose desde abajo.
        double avance = Math.min(1, (ticks + parcial) / 7.0);
        y = (height - H) / 2 + (int) ((1 - avance) * (1 - avance) * 90);
        Arte.pintar(g, "fondo", x, y, W, H, 240, 160);
        texto(g, "⚓ " + mision.nombre, Fuentes.TITULO, 16, 9, 0xFF0B1D3A);

        switch (mision) {
            case MOTOR -> cables(g);
            case RADIO -> radio(g);
            case CARGA -> carga(g);
            case COMER -> comer(g);
            case DORMIR -> dormir(g);
            default -> {}
        }
        texto(g, "✘ " + errores + "/2", Fuentes.TEXTO, W - 42, 11, 0xFF8A1C14);
        if (destello > 0) g.fill(x + 5, y + 26, x + W - 5, y + H - 5, (destello * 12 << 24) | 0xE02020);
        if (ganado > 0) {
            g.fill(x + 40, y + 65, x + W - 40, y + 95, 0xF0123D2E);
            texto(g, "✔ ¡Listo!", Fuentes.TITULO, W / 2 - 30, 73, VERDE);
        }
    }

    private void cables(GuiGraphicsExtractor g) {
        texto(g, "Arrastra cada cable a su color", Fuentes.TEXTO, 14, 30, CREMA);
        for (int j = 0; j < 4; j++) {
            int ya = y + 40 + j * 27;
            g.fill(x + 14, ya, x + 54, ya + 16, CABLES[j]);
            g.fill(x + W - 54, ya, x + W - 14, ya + 16, CABLES[destinos.get(j)]);
            g.fill(x + 48, ya + 5, x + 58, ya + 11, ORO);
            g.fill(x + W - 58, ya + 5, x + W - 48, ya + 11, ORO);
        }
        for (int i = 0; i < 4; i++) {
            if (unidos[i]) linea(g, x + 56, y + 48 + i * 27, x + W - 56, y + 48 + destinos.indexOf(i) * 27, CABLES[i]);
        }
        if (cable >= 0) linea(g, x + 56, y + 48 + cable * 27, (int) mx, (int) my, CABLES[cable]);
    }

    private static void linea(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        int pasos = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= pasos; i++) {
            int px = x0 + (x1 - x0) * i / pasos, py = y0 + (y1 - y0) * i / pasos;
            g.fill(px - 2, py - 2, px + 2, py + 2, color);
        }
    }

    private void radio(GuiGraphicsExtractor g) {
        texto(g, "Sintoniza antes de " + reloj / 20 + " s", Fuentes.TEXTO, 14, 30, CREMA);
        double claro = Math.max(0, 1 - Math.abs(dial - meta) / 40.0);
        for (int i = 0; i < 40; i++) {
            int alto = (int) (3 + claro * 14 * Math.abs(Math.sin(i * 0.5 + ticks * 0.3))
                    + (1 - claro) * azar.nextInt(12));
            g.fill(x + 40 + i * 4, y + 60 - alto, x + 43 + i * 4, y + 60 + alto / 2, VERDE);
        }
        g.fill(x + 20, y + 93, x + W - 20, y + 97, ORO);
        int px = x + 20 + dial * (W - 40) / 100;
        Arte.pintar(g, "perilla", px - 7, y + 81, 14, 28, 20, 28);
        texto(g, String.format("%.1f FM", 88 + dial * 0.2), Fuentes.TEXTO, W / 2 - 20, 115, ORO);
        g.fill(x + 60, y + 135, x + 60 + sintonia * 4, y + 141, VERDE);
    }

    private void carga(GuiGraphicsExtractor g) {
        texto(g, "¿Cuántas cajas hay?", Fuentes.TEXTO, 14, 30, CREMA);
        for (int i = 0; i < cajas; i++) {
            int bx = x + 30 + (i % 6) * 32, by = y + 46 + (i / 6) * 32;
            Arte.pintar(g, "caja", bx, by, 28, 28, 28, 28);
        }
        for (int i = 0; i < 8; i++) {
            g.fill(x + 14 + i * 27, y + 130, x + 38 + i * 27, y + 148,
                    sobre(14 + i * 27, 130, 24, 18) ? ORO : 0xFF152C52);
            texto(g, String.valueOf(i + 5), Fuentes.TEXTO, 21 + i * 27, 134, CREMA);
        }
    }

    private void comer(GuiGraphicsExtractor g) {
        texto(g, "Mantén el clic sin soltar", Fuentes.TEXTO, 14, 30, CREMA);
        int cx = x + W / 2, cy = y + 90;
        Arte.pintar(g, "plato", cx - 56, cy - 40, 112, 87, 90, 70);
        double queda = 1 - comido / 100;
        int w = (int) (66 * queda), h = (int) (43 * queda);
        if (w > 2) Arte.pintar(g, "filete", cx - w / 2, cy - h / 2 - 3, w, h, 52, 34);
        g.fill(x + 70, y + 140, x + 70 + (int) comido, y + 146, VERDE);
    }

    private void dormir(GuiGraphicsExtractor g) {
        texto(g, "Haz clic en las pesadillas", Fuentes.TEXTO, 14, 30, CREMA);
        int oscuro = Math.min(200, ticks * 2);
        g.fill(x + 8, y + 40, x + W - 8, y + H - 16, (oscuro << 24) | 0x050818);
        for (int i = 0; i < 3; i++) {
            texto(g, "Z", Fuentes.TITULO, 90 + i * 24, 100 - i * 18 - (ticks / 4 + i * 3) % 8, CREMA);
        }
        if (pesadilla > 0) {
            int px = x + pesadillaX, py = y + pesadillaY;
            g.fill(px - 2, py - 2, px + 72, py + 24, ORO);
            g.fill(px, py, px + 70, py + 22, 0xFF8A1C3A);
            texto(g, "¡Pesadilla!", Fuentes.TEXTO, pesadillaX + 10, pesadillaY + 6, CREMA);
        }
        g.fill(x + 30, y + 148, x + 30 + Math.min(180, ticks), y + 153, VERDE);
    }

    private void texto(GuiGraphicsExtractor g, String s, FontDescription fuente, int rx, int ry, int color) {
        g.text(font, Component.literal(s).withStyle(e -> e.withFont(fuente)), x + rx, y + ry, color, true);
    }
}
