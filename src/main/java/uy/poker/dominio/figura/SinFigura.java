package uy.poker.dominio.figura;

public class SinFigura extends Figura {

    public SinFigura() {
        super("Sin figura", "Gana la carta más alta");
    }

    @Override
    public boolean seCumple(AnalisisCartas cartas) {
        return true;
    }
}
