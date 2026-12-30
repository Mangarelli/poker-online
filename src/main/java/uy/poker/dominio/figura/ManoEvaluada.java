package uy.poker.dominio.figura;

import java.util.List;

/**
 * Cinco cartas con la mejor figura que forman. Desempata por los valores de la figura, después por
 * el resto de las cartas y por último por el palo, así que dos manos del mismo mazo nunca empatan.
 */
public class ManoEvaluada implements Comparable<ManoEvaluada> {

    private final Figura figura;
    private final int jerarquia;
    private final AnalisisCartas analisis;

    ManoEvaluada(Figura figura, int jerarquia, AnalisisCartas analisis) {
        this.figura = figura;
        this.jerarquia = jerarquia;
        this.analisis = analisis;
    }

    @Override
    public int compareTo(ManoEvaluada otra) {
        int diferencia = Integer.compare(jerarquia, otra.jerarquia);
        List<Integer> valores = analisis.desempate();
        List<Integer> otros = otra.analisis.desempate();
        for (int i = 0; diferencia == 0 && i < valores.size(); i++) {
            diferencia = valores.get(i).compareTo(otros.get(i));
        }
        return diferencia != 0 ? diferencia : analisis.cartaPrincipal().compareTo(otra.analisis.cartaPrincipal());
    }

    public Figura getFigura() { return figura; }

    /** @return 0 para "Sin figura" y sube con el valor de la figura */
    public int getJerarquia() { return jerarquia; }

    public int getValorPrincipal() { return analisis.desempate().get(0); }
}
