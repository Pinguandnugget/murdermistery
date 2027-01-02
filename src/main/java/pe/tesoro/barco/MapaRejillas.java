package pe.tesoro.barco;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Plano visto desde arriba (norte arriba) para elegir el destino. */
class MapaRejillas extends Screen {
    private static final int W = 240, H = 160, ORO = 0xFFD6A83E, CREMA = 0xFFF3E9D0;
    static MapaRejillas abierto = null;

    private final ListaRejillas datos;

    MapaRejillas(ListaRejillas datos) {
        super(Component.literal("Conductos"));
        this.datos = datos;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        abierto = null;
        super.removed();
    }

    private int izquierda() { return (width - W) / 2; }
    private int arriba() { return (height - H) / 2; }

    /** Posición en pantalla de una rejilla, ajustando todo el barco al recuadro. */
    private int[] punto(BlockPos p) {
        int minX = datos.actual().getX(), maxX = minX, minZ = datos.actual().getZ(), maxZ = minZ;
        for (BlockPos r : datos.rejillas()) {
            minX = Math.min(minX, r.getX());
            maxX = Math.max(maxX, r.getX());
            minZ = Math.min(minZ, r.getZ());
            maxZ = Math.max(maxZ, r.getZ());
        }
        double escala = Math.min(190.0 / Math.max(1, maxX - minX), 90.0 / Math.max(1, maxZ - minZ));
        int x = izquierda() + W / 2 + (int) ((p.getX() - (minX + maxX) / 2.0) * escala);
        int y = arriba() + 88 + (int) ((p.getZ() - (minZ + maxZ) / 2.0) * escala);
        return new int[] {x, y};
    }

    private int bajoElCursor(double mx, double my) {
        for (int i = 0; i < datos.rejillas().size(); i++) {
            int[] c = punto(datos.rejillas().get(i));
            if (!datos.rejillas().get(i).equals(datos.actual())
                    && Math.abs(mx - c[0]) <= 8 && Math.abs(my - c[1]) <= 8) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doble) {
        int i = bajoElCursor(e.x(), e.y());
        if (i >= 0) {
            ClientPlayNetworking.send(new Viajar(false, datos.rejillas().get(i)));
            onClose();
        }
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float parcial) {
        int x = izquierda(), y = arriba();
        Arte.pintar(g, "fondo", x, y, W, H, 240, 160);
        texto(g, "⚓ Conductos del barco", Fuentes.TITULO, x + 16, y + 9, 0xFF0B1D3A);
        for (int gx = x + 20; gx < x + W - 12; gx += 20) g.fill(gx, y + 32, gx + 1, y + 142, 0x20FFFFFF);
        for (int gy = y + 40; gy < y + 142; gy += 20) g.fill(x + 12, gy, x + W - 12, gy + 1, 0x20FFFFFF);
        int sobre = bajoElCursor(mouseX, mouseY);
        for (int i = 0; i < datos.rejillas().size(); i++) {
            boolean aqui = datos.rejillas().get(i).equals(datos.actual());
            int[] c = punto(datos.rejillas().get(i));
            int t = i == sobre ? 8 : 6;
            g.fill(c[0] - t, c[1] - t, c[0] + t, c[1] + t, aqui ? 0xFFE0453A : i == sobre ? CREMA : ORO);
            g.fill(c[0] - t + 1, c[1] - t + 1, c[0] + t - 1, c[1] + t - 1, 0xFF14161C);
            for (int k = -3; k <= 3; k += 3) g.fill(c[0] - t + 2, c[1] + k, c[0] + t - 2, c[1] + k + 1, 0xFF8A8F9C);
        }
        String pie = datos.rejillas().size() < 2 ? "No hay otras rejillas" : "Elige una rejilla · rojo: estás aquí";
        if (sobre >= 0) pie = "Llegas en " + Math.round(datos.ticks().get(sobre) / 20F) + " s";
        texto(g, pie, Fuentes.TEXTO, x + 16, y + 145, CREMA);
    }

    private void texto(GuiGraphicsExtractor g, String s, FontDescription fuente, int tx, int ty, int color) {
        g.text(font, Component.literal(s).withStyle(e -> e.withFont(fuente)), tx, ty, color, true);
    }
}
