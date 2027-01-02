package pe.tesoro.barco;

import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.world.item.ItemStack;

class PantallaTienda extends Screen {
    private static final int W = 240, H = 170, CREMA = 0xFFF8EBD0, ORO = 0xFFFFD36A;
    static PantallaTienda abierta = null;

    private final boolean asesino;
    private final List<Articulo> articulos;

    PantallaTienda(boolean asesino) {
        super(Component.literal("Tienda"));
        this.asesino = asesino;
        this.articulos = Arrays.stream(Articulo.values()).filter(a -> a.deAsesino == asesino).toList();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        abierta = null;
        super.removed();
    }

    private int cajaX(int i) { return (width - W) / 2 + 9 + (i % 2) * 114; }
    private int cajaY(int i) { return (height - H) / 2 + 40 + (i / 2) * 34; }

    private int bajoElCursor(double mx, double my) {
        for (int i = 0; i < articulos.size(); i++) {
            if (mx >= cajaX(i) && mx < cajaX(i) + 108 && my >= cajaY(i) && my < cajaY(i) + 30) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doble) {
        int i = bajoElCursor(e.x(), e.y());
        if (i >= 0) ClientPlayNetworking.send(new Compra(articulos.get(i).ordinal()));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float parcial) {
        int x = (width - W) / 2, y = (height - H) / 2;
        int monedas = Panel.estado == null ? 0 : Panel.estado.monedas();
        Arte.pintar(g, "tienda", x, y, W, H, 240, 170);
        texto(g, asesino ? "⚓ Mercado negro" : "⚓ Tienda del barco", Fuentes.TITULO, x + 14, y + 12, ORO);
        Panel.cajaMonedas(g, x + W - 70, y + 6, monedas);
        int sobre = bajoElCursor(mouseX, mouseY);
        for (int i = 0; i < articulos.size(); i++) {
            Articulo a = articulos.get(i);
            int cx = cajaX(i), cy = cajaY(i) - (i == sobre ? 1 : 0);
            Arte.pintar(g, "articulo", cx, cy, 108, 30, 108, 30);
            g.item(new ItemStack(a.objeto.get()), cx + 7, cy + 7);
            texto(g, a.nombre, Fuentes.TEXTO, cx + 28, cy + 5, CREMA);
            Arte.pintar(g, "moneda", cx + 28, cy + 17, 9, 9, 14, 14);
            texto(g, String.valueOf(a.precio), Fuentes.TEXTO, cx + 40, cy + 17,
                    monedas >= a.precio ? ORO : 0xFFFF7B6B);
        }
        String pie = sobre >= 0 ? articulos.get(sobre).detalle : "Haz clic para comprar";
        texto(g, pie, Fuentes.TEXTO, x + 14, y + H - 14, CREMA);
    }

    private void texto(GuiGraphicsExtractor g, String s, FontDescription fuente, int tx, int ty, int color) {
        g.text(font, Component.literal(s).withStyle(e -> e.withFont(fuente)), tx, ty, color, true);
    }
}
