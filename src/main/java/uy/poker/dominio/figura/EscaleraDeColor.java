package uy.poker.dominio.figura;

public class EscaleraDeColor extends Figura {

    public EscaleraDeColor() {
        super("Escalera de color", "Cinco seguidas del mismo palo");
    }

    @Override
    public boolean seCumple(AnalisisCartas cartas) {
        return cartas.esEscalera() && cartas.esColor();
    }
}
