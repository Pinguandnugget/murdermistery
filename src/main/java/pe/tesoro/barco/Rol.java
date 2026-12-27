package pe.tesoro.barco;

import net.minecraft.ChatFormatting;

public enum Rol {
    ASESINO("ASESINO", "Que no quede nadie con vida", ChatFormatting.DARK_RED),
    CUIDADOR("CUIDADOR", "Protege el barco y detén al Asesino", ChatFormatting.GOLD),
    TRIPULANTE("TRIPULANTE", "Sobrevive y descubre al Asesino", ChatFormatting.AQUA);

    final String nombre;
    final String objetivo;
    final ChatFormatting color;

    Rol(String nombre, String objetivo, ChatFormatting color) {
        this.nombre = nombre;
        this.objetivo = objetivo;
        this.color = color;
    }
}
