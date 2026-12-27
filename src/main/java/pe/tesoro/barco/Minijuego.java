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
    private static final String[] INGREDIENTES = {"Huevo", "Tomate", "Pescado", "Limón"};
    private static final int[] COLORES_ING = {0xFFF4F0DC, 0xFFD9432F, 0xFF7FA8C9, 0xFFE8D430};

    static Minijuego abierto = null;

    private final Mision mision;
    private final Random azar = new Random();
    private int x, y, ticks = 0, ganado = 0;
    private boolean terminado = false, pulsando = false;
    private double mx, my;

    private final List<Integer> destinos = new ArrayList<>(List.of(0, 1, 2, 3));
    private final boolean[] unidos = new boolean[4];
    private int cable = -1;
    private final List<double[]> manchas = new ArrayList<>(); // x, y, suciedad
    private final List<Integer> receta = new ArrayList<>(List.of(0, 1, 2, 3));
    private int paso = 0;
    private final int meta = 15 + azar.nextInt(71);
    private int dial = 0, sintonia = 0;
    private final int cajas = 5 + azar.nextInt(8);
    private double comido = 0;

    Minijuego(Mision mision) {
        super(Component.literal(mision.nombre));
        this.mision = mision;
        Collections.shuffle(destinos);
        Collections.shuffle(receta);
        for (int i = 0; i < 6; i++) {
            manchas.add(new double[] {30 + azar.nextInt(W - 60), 45 + azar.nextInt(H - 70), 100});
        }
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
        if (ganado > 0) {
            if (++ganado > 15) onClose();
            return;
        }
        switch (mision) {
            case RADIO -> {
                sintonia = Math.abs(dial - meta) <= 3 ? sintonia + 1 : 0;
                if (sintonia >= 30) ganar();
            }
            case COMER -> {
                if (pulsando && sobre(W / 2 - 40, 55, 80, 70)) comido += 1.25;
                if (comido >= 100) ganar();
            }
            case DORMIR -> {
                if (ticks >= 160) ganar();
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
            case COCINAR -> {
                for (int i = 0; i < 4; i++) {
                    if (!sobre(14 + i * 55, 100, 48, 40)) continue;
                    if (receta.get(paso) == i) paso++; else paso = 0;
                    if (paso >= 4) { paso = 3; ganar(); }
                }
            }
            case RADIO -> moverDial();
            case CARGA -> {
                for (int i = 0; i < 8; i++) {
                    if (sobre(14 + i * 27, 130, 24, 18) && i + 5 == cajas) ganar();
                }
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
        if (mision == Mision.TRAPEAR && ganado == 0) {
            boolean limpio = true;
            for (double[] m : manchas) {
                if (Math.hypot(mx - x - m[0], my - y - m[1]) < 16) m[2] -= Math.min(12, Math.abs(dx) + Math.abs(dy));
                if (m[2] > 0) limpio = false;
            }
            if (limpio) ganar();
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        mx = e.x();
        my = e.y();
        pulsando = false;
        if (mision == Mision.MOTOR && cable >= 0) {
            for (int j = 0; j < 4; j++) {
                if (destinos.get(j) == cable && sobre(W - 54, 40 + j * 27, 40, 16)) unidos[cable] = true;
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
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, ORO);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF07122A);
        g.fill(x, y, x + W, y + H, MARINO);
        texto(g, "⚓ " + mision.nombre, Fuentes.TITULO, 10, 6, ORO);
        g.fill(x + 8, y + 24, x + W - 8, y + 25, ORO);

        switch (mision) {
            case MOTOR -> cables(g);
            case TRAPEAR -> trapear(g);
            case COCINAR -> cocinar(g);
            case RADIO -> radio(g);
            case CARGA -> carga(g);
            case COMER -> comer(g);
            case DORMIR -> dormir(g);
        }
        if (ganado > 0) {
            g.fill(x + 40, y + 65, x + W - 40, y + 95, 0xF0123D2E);
            texto(g, "✔ ¡Listo!", Fuentes.TITULO, W / 2 - 30, 73, VERDE);
        }
    }

    private void cables(GuiGraphicsExtractor g) {
        texto(g, "Arrastra cada cable a su color", Fuentes.TEXTO, 10, 28, CREMA);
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

    private void trapear(GuiGraphicsExtractor g) {
        texto(g, "Frota las manchas con el trapeador", Fuentes.TEXTO, 10, 28, CREMA);
        for (int i = 0; i < 6; i++) g.fill(x + 8, y + 40 + i * 19, x + W - 8, y + 57 + i * 19, 0xFF8A5A30);
        for (double[] m : manchas) {
            if (m[2] <= 0) continue;
            int alfa = (int) (60 + Math.min(100, m[2]) * 1.9);
            int cx = x + (int) m[0], cy = y + (int) m[1], color = (alfa << 24) | 0x3B2A18;
            g.fill(cx - 12, cy - 6, cx + 12, cy + 6, color);
            g.fill(cx - 7, cy - 10, cx + 8, cy + 10, color);
        }
        int px = (int) mx, py = (int) my;
        g.fill(px - 2, py - 34, px + 2, py - 4, 0xFFC9954F);
        g.fill(px - 12, py - 5, px + 12, py + 1, 0xFF3A7BE0);
        for (int i = -12; i < 12; i += 4) g.fill(px + i, py + 1, px + i + 2, py + 9 + (ticks + i) % 3, CREMA);
    }

    private void cocinar(GuiGraphicsExtractor g) {
        texto(g, "Sigue la receta en orden", Fuentes.TEXTO, 10, 28, CREMA);
        for (int i = 0; i < 4; i++) {
            int ing = receta.get(i);
            texto(g, (i < paso ? "✔ " : (i + 1) + ". ") + INGREDIENTES[ing], Fuentes.TEXTO,
                    16 + (i % 2) * 110, 46 + (i / 2) * 14, i < paso ? VERDE : CREMA);
        }
        for (int i = 0; i < 4; i++) {
            int bx = x + 14 + i * 55;
            g.fill(bx - 1, y + 99, bx + 49, y + 141, sobre(14 + i * 55, 100, 48, 40) ? CREMA : ORO);
            g.fill(bx, y + 100, bx + 48, y + 140, 0xFF152C52);
            g.fill(bx + 14, y + 108, bx + 34, y + 128, COLORES_ING[i]);
            texto(g, INGREDIENTES[i], Fuentes.TEXTO, 16 + i * 55, 144, CREMA);
        }
    }

    private void radio(GuiGraphicsExtractor g) {
        texto(g, "Mueve el dial hasta oír clara la señal", Fuentes.TEXTO, 10, 28, CREMA);
        double claro = Math.max(0, 1 - Math.abs(dial - meta) / 40.0);
        for (int i = 0; i < 40; i++) {
            int alto = (int) (3 + claro * 14 * Math.abs(Math.sin(i * 0.5 + ticks * 0.3))
                    + (1 - claro) * azar.nextInt(12));
            g.fill(x + 40 + i * 4, y + 60 - alto, x + 43 + i * 4, y + 60 + alto / 2, VERDE);
        }
        g.fill(x + 20, y + 93, x + W - 20, y + 97, ORO);
        int px = x + 20 + dial * (W - 40) / 100;
        g.fill(px - 4, y + 84, px + 4, y + 106, CREMA);
        texto(g, String.format("%.1f FM", 88 + dial * 0.2), Fuentes.TEXTO, W / 2 - 20, 115, ORO);
        g.fill(x + 60, y + 135, x + 60 + sintonia * 4, y + 141, VERDE);
    }

    private void carga(GuiGraphicsExtractor g) {
        texto(g, "¿Cuántas cajas hay?", Fuentes.TEXTO, 10, 28, CREMA);
        for (int i = 0; i < cajas; i++) {
            int bx = x + 30 + (i % 6) * 32, by = y + 46 + (i / 6) * 32;
            g.fill(bx, by, bx + 26, by + 26, 0xFF6B431F);
            g.fill(bx + 2, by + 2, bx + 24, by + 24, 0xFFB07A3E);
            g.fill(bx + 2, by + 11, bx + 24, by + 15, 0xFF6B431F);
        }
        for (int i = 0; i < 8; i++) {
            g.fill(x + 14 + i * 27, y + 130, x + 38 + i * 27, y + 148,
                    sobre(14 + i * 27, 130, 24, 18) ? ORO : 0xFF152C52);
            texto(g, String.valueOf(i + 5), Fuentes.TEXTO, 21 + i * 27, 134, CREMA);
        }
    }

    private void comer(GuiGraphicsExtractor g) {
        texto(g, "Mantén el clic sobre el plato", Fuentes.TEXTO, 10, 28, CREMA);
        int cx = x + W / 2, cy = y + 90;
        g.fill(cx - 42, cy - 22, cx + 42, cy + 22, CREMA);
        g.fill(cx - 30, cy - 32, cx + 30, cy + 32, CREMA);
        int queda = (int) (26 * (1 - comido / 100));
        g.fill(cx - queda, cy - queda * 2 / 3, cx + queda, cy + queda * 2 / 3, 0xFFC4742C);
        g.fill(x + 70, y + 140, x + 70 + (int) comido, y + 146, VERDE);
    }

    private void dormir(GuiGraphicsExtractor g) {
        texto(g, "Descansando...", Fuentes.TEXTO, 10, 28, CREMA);
        int oscuro = Math.min(200, ticks * 2);
        g.fill(x + 8, y + 40, x + W - 8, y + H - 16, (oscuro << 24) | 0x050818);
        for (int i = 0; i < 3; i++) {
            texto(g, "Z", Fuentes.TITULO, 90 + i * 24, 100 - i * 18 - (ticks / 4 + i * 3) % 8, CREMA);
        }
        g.fill(x + 40, y + 148, x + 40 + Math.min(160, ticks), y + 153, VERDE);
    }

    private void texto(GuiGraphicsExtractor g, String s, FontDescription fuente, int rx, int ry, int color) {
        g.text(font, Component.literal(s).withStyle(e -> e.withFont(fuente)), x + rx, y + ry, color, true);
    }
}
