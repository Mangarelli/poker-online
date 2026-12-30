package uy.poker.dominio;

public enum EstadoMesa {

    ABIERTA("Abierta"), INICIADA("Iniciada"), FINALIZADA("Finalizada");

    private final String nombre;

    EstadoMesa(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() { return nombre; }
}
