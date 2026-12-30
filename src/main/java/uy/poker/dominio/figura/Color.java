package uy.poker.dominio.figura;

public class Color extends Figura {

    public Color() {
        super("Color", "Cinco del mismo palo");
    }

    @Override
    public boolean seCumple(AnalisisCartas cartas) {
        return cartas.esColor();
    }
}
