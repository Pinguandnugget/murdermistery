package pe.tesoro.barco;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Barra de timing sobre la escena de cocina en cámara lenta. */
final class Cocina {
    static boolean activa = false;
    private static int ticks, espera, aciertos, errores;
    private static String mensaje = "";

    static void empezar() {
        activa = true;
        ticks = espera = aciertos = errores = 0;
        mensaje = "Haz clic cuando la aguja esté en la zona verde";
    }

    static void tick() {
        ticks++;
        if (espera > 0) espera--;
    }

    /** Posición de la aguja, de 0 a 1; cada acierto la acelera un poco. */
    private static double aguja(float parcial) {
        return 0.5 - 0.5 * Math.cos((ticks + parcial) * (0.11 + aciertos * 0.025));
    }

    private static double mitadZona() { return 0.11 - aciertos * 0.018; }

    static void clic() {
        if (espera > 0 || aciertos >= 3) return;
        boolean bien = Math.abs(aguja(0) - 0.5) <= mitadZona();
        if (bien) aciertos++;
        else errores++;
        mensaje = bien ? "¡Perfecto!" : "¡Casi! Inténtalo de nuevo";
        espera = bien ? 46 : 12;
        ClientPlayNetworking.send(new Volteo(bien));
    }

    static void dibujar(GuiGraphicsExtractor g, float parcial) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, 28, 0xFF000000); // franjas de cine
        g.fill(0, h - 28, w, h, 0xFF000000);
        int x = (w - 220) / 2, y = h - 68;
        texto(g, "⚓ Voltea el pescado  " + aciertos + "/3   ✘ " + errores + "/2", Fuentes.TITULO, w / 2 - 70, 8, 0xFFD6A83E);
        texto(g, mensaje, Fuentes.TEXTO, w / 2 - mensaje.length() * 2 - 8, y - 13, 0xFFF3E9D0);
        if (errores > 0 && espera > 0 && mensaje.startsWith("¡Casi")) g.fill(0, 28, w, h - 28, 0x30FF2020);
        Arte.pintar(g, "barra", x, y, 220, 22, 220, 22);
        int ancho = 206, centro = x + 7 + ancho / 2, mitad = (int) (mitadZona() * ancho);
        g.fill(centro - mitad, y + 5, centro + mitad, y + 17, 0xFF2FA878);
        g.fill(centro - mitad / 3, y + 5, centro + mitad / 3, y + 17, 0xFF7CF0BC);
        int ax = x + 7 + (int) (aguja(parcial) * ancho);
        Arte.pintar(g, "perilla", ax - 6, y - 3, 12, 28, 20, 28);
        texto(g, "Agáchate para salir", Fuentes.TEXTO, w / 2 - 42, h - 18, 0xFF9AA4B8);
    }

    private static void texto(GuiGraphicsExtractor g, String s, FontDescription fuente, int x, int y, int color) {
        g.text(Minecraft.getInstance().font,
                Component.literal(s).withStyle(e -> e.withFont(fuente)), x, y, color, true);
    }
}
