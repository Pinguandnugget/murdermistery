package pe.tesoro.barco;

public enum Mision {
    MOTOR("Arreglar el motor"),
    TRAPEAR("Barrer la cubierta"),
    COCINAR("Cocinar pescado"),
    RADIO("Responder la radio"),
    CARGA("Revisar la carga"),
    COMER("Comer"),
    DORMIR("Dormir");

    final String nombre;

    Mision(String nombre) { this.nombre = nombre; }
}
