package uy.poker.dominio;

import java.util.Comparator;

/** @param valor de 2 a 14, donde 11 es J, 12 es Q, 13 es K y 14 es A */
public record Carta(int valor, Palo palo) implements Comparable<Carta> {

    private static final Comparator<Carta> ORDEN = Comparator.comparingInt(Carta::valor).thenComparing(Carta::palo);

    @Override
    public int compareTo(Carta otra) {
        return ORDEN.compare(this, otra);
    }

    public String nombreValor() {
        return switch (valor) {
            case 14 -> "A";
            case 13 -> "K";
            case 12 -> "Q";
            case 11 -> "J";
            default -> String.valueOf(valor);
        };
    }
}
