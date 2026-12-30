package uy.poker.dominio.figura;

public class Escalera extends Figura {

    public Escalera() {
        super("Escalera", "Cinco seguidas de cualquier palo");
    }

    @Override
    public boolean seCumple(AnalisisCartas cartas) {
        return cartas.esEscalera();
    }
}
