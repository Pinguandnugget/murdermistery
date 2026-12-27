package pe.tesoro.barco;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

final class Fuentes {
    static final FontDescription TITULO = fuente("titulo");
    static final FontDescription TEXTO = fuente("texto");

    private static FontDescription fuente(String nombre) {
        return new FontDescription.Resource(Identifier.fromNamespaceAndPath("tesoro_barco", nombre));
    }
}
