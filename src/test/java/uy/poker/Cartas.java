package uy.poker;

import java.util.Arrays;
import java.util.List;
import uy.poker.dominio.Carta;
import uy.poker.dominio.Palo;

/** Escribe cartas en forma corta: valor (T es 10) y palo (C, D, T, P). "AC" es el as de corazón. */
final class Cartas {

    private Cartas() { }

    static List<Carta> de(String texto) {
        return Arrays.stream(texto.trim().split("\\s+")).map(Cartas::una).toList();
    }

    private static Carta una(String texto) {
        Palo palo = switch (texto.charAt(1)) {
            case 'C' -> Palo.CORAZON;
            case 'D' -> Palo.DIAMANTE;
            case 'T' -> Palo.TREBOL;
            default -> Palo.PIQUE;
        };
        return new Carta("23456789TJQKA".indexOf(texto.charAt(0)) + 2, palo);
    }
}
