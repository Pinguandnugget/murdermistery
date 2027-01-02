package pe.tesoro.barco;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/** Catálogo de las dos tiendas. */
enum Articulo {
    LINTERNA("Linterna", 50, false, "Ves en los apagones mientras la sostienes", () -> Armas.LINTERNA),
    COMIDA("Comida", 25, false, "Clic derecho: +15 de cordura", () -> Armas.COMIDA),
    SODA("Soda", 50, false, "Clic derecho: más velocidad 10 s", () -> Armas.SODA),
    SILBATO("Silbato", 40, false, "Se oye en todo el barco, un uso", () -> Armas.SILBATO),
    CUCHILLO("Cuchillo", 45, true, "Tu arma; se compra una vez", () -> Armas.CUCHILLO),
    GRANADA("Granada", 250, true, "Clic derecho: explota a los 3 s", () -> Armas.GRANADA),
    PARALIZADOR("Paralizador", 150, true, "Clic derecho cerca: inmoviliza 4 s", () -> Armas.PARALIZADOR),
    APAGON("Apagón", 150, true, "A oscuras 20 s, al instante", () -> Armas.APAGON);

    final String nombre, detalle;
    final int precio;
    final boolean deAsesino;
    final Supplier<Item> objeto;

    Articulo(String nombre, int precio, boolean deAsesino, String detalle, Supplier<Item> objeto) {
        this.nombre = nombre;
        this.precio = precio;
        this.deAsesino = deAsesino;
        this.detalle = detalle;
        this.objeto = objeto;
    }
}
