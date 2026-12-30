package uy.poker.dominio;

/** Situación de un jugador dentro de la mano actual. */
public enum Situacion {

    ACCION_PENDIENTE("Pensando", true),
    PASO("Pasó", true),
    APUESTA_INICIADA("Apostó", true),
    APUESTA_PAGADA("Pagó", true),
    NO_PAGO("No pagó", false),
    SE_FUE("Se fue", false);

    private final String nombre;
    private final boolean disputaElPozo;

    Situacion(String nombre, boolean disputaElPozo) {
        this.nombre = nombre;
        this.disputaElPozo = disputaElPozo;
    }

    public String getNombre() { return nombre; }
    public boolean disputaElPozo() { return disputaElPozo; }
}
