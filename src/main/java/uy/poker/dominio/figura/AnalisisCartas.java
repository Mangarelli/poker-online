package uy.poker.dominio.figura;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import uy.poker.dominio.Carta;

/** Lo que las figuras necesitan saber de cinco cartas, calculado una sola vez. */
public class AnalisisCartas {

    private static final List<Integer> ESCALERA_CON_AS_BAJO = List.of(14, 5, 4, 3, 2);

    private final List<Carta> cartas;
    private final List<Integer> repeticiones;
    private final boolean color;
    private final int cartaAltaDeEscalera;

    public AnalisisCartas(List<Carta> mano) {
        Map<Integer, Long> porValor = mano.stream().collect(Collectors.groupingBy(Carta::valor, Collectors.counting()));
        // Primero lo que forma la figura y después el resto, siempre de mayor a menor.
        this.cartas = mano.stream()
                .sorted(Comparator.comparing((Carta c) -> porValor.get(c.valor())).thenComparing(Function.identity()).reversed())
                .toList();
        this.repeticiones = porValor.values().stream().map(Long::intValue).sorted(Comparator.reverseOrder()).toList();
        this.color = mano.stream().map(Carta::palo).distinct().count() == 1;
        this.cartaAltaDeEscalera = calcularEscalera();
    }

    private int calcularEscalera() {
        List<Integer> valores = cartas.stream().map(Carta::valor).toList();
        if (valores.equals(ESCALERA_CON_AS_BAJO)) {
            return 5;
        }
        boolean consecutivas = repeticiones.size() == 5 && valores.get(0) - valores.get(4) == 4;
        return consecutivas ? valores.get(0) : 0;
    }

    /** @return true si los grupos de cartas iguales son al menos los pedidos, por ejemplo 3 y 2 para un full */
    public boolean tieneGrupos(int... tamanos) {
        for (int i = 0; i < tamanos.length; i++) {
            if (i >= repeticiones.size() || repeticiones.get(i) < tamanos[i]) {
                return false;
            }
        }
        return true;
    }

    public boolean esColor() { return color; }

    public boolean esEscalera() { return cartaAltaDeEscalera > 0; }

    /** Valores a comparar, en orden de importancia, entre dos manos con la misma figura. */
    List<Integer> desempate() {
        return esEscalera() ? List.of(cartaAltaDeEscalera) : cartas.stream().map(Carta::valor).toList();
    }

    Carta cartaPrincipal() { return cartas.get(0); }
}
