package uy.poker.dominio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class Mazo {

    private final Deque<Carta> cartas;

    /** Usa las cartas en el orden recibido: la primera es la que está arriba. */
    public Mazo(List<Carta> cartas) {
        this.cartas = new ArrayDeque<>(cartas);
    }

    public static Mazo barajado(Random azar) {
        List<Carta> cartas = new ArrayList<>();
        for (Palo palo : Palo.values()) {
            for (int valor = 2; valor <= 14; valor++) {
                cartas.add(new Carta(valor, palo));
            }
        }
        Collections.shuffle(cartas, azar);
        return new Mazo(cartas);
    }

    public Carta sacar() {
        return cartas.pop();
    }

    public List<Carta> sacar(int cantidad) {
        List<Carta> sacadas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            sacadas.add(sacar());
        }
        return sacadas;
    }
}
