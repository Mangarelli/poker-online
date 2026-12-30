package uy.poker.dominio.figura;

/** Una combinación del juego. Para sumar otra se crea una subclase y se agrega en {@link EvaluadorFiguras}. */
public abstract class Figura {

    private final String nombre;
    private final String descripcion;

    protected Figura(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public abstract boolean seCumple(AnalisisCartas cartas);

    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
}
