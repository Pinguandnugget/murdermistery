package pe.tesoro.barco;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Dibuja las imágenes de la interfaz (guardadas al triple de resolución). */
final class Arte {
    static void pintar(GuiGraphicsExtractor g, String nombre, int x, int y, int w, int h, int baseW, int baseH) {
        Identifier id = Identifier.fromNamespaceAndPath("tesoro_barco", "textures/gui/" + nombre + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0F, 0F, w, h, baseW * 3, baseH * 3, baseW * 3, baseH * 3);
    }
}
