package uy.poker.dominio;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import uy.poker.dominio.estado.ApuestaIniciada;
import uy.poker.dominio.estado.EsperandoApuesta;
import uy.poker.dominio.estado.PidiendoCartas;
import uy.poker.dominio.figura.ManoEvaluada;

/** Juega según la fuerza de su mano, con algo de azar para no ser previsible. */
public class EstrategiaBot {

    private static final int JERARQUIA_DOBLE_PAR = 2;
    private static final int JERARQUIA_ESCALERA = 4;
    private static final int VALOR_PAR_ALTO = 10;

    private final Random azar;

    public EstrategiaBot(Random azar) {
        this.azar = azar;
    }

    public void decidir(Mesa mesa, Jugador jugador) {
        try {
            Mano mano = mesa.getManoActual();
            Participacion propia = mano.participacionDe(jugador);
            double fuerza = fuerza(mano.evaluar(propia));
            if (mano.getEstado() instanceof EsperandoApuesta) {
                abrir(mesa, mano, jugador, fuerza);
            } else if (mano.getEstado() instanceof ApuestaIniciada) {
                responder(mesa, mano, jugador, fuerza);
            } else if (mano.getEstado() instanceof PidiendoCartas) {
                mesa.cambiarCartas(jugador, cartasACambiar(propia.getCartas(), mano.evaluar(propia)));
            } else {
                mesa.continuar(jugador);
            }
        } catch (PokerException e) {
            throw new IllegalStateException("El bot intentó una jugada inválida", e);
        }
    }

    /** @return de 0 (nada) a 1 (muy buena) */
    private double fuerza(ManoEvaluada mano) {
        if (mano.getJerarquia() >= JERARQUIA_DOBLE_PAR) {
            return Math.min(1, 0.6 + 0.1 * mano.getJerarquia());
        }
        if (mano.getJerarquia() == 1) {
            return mano.getValorPrincipal() >= VALOR_PAR_ALTO ? 0.5 : 0.3;
        }
        return 0.05;
    }

    private void abrir(Mesa mesa, Mano mano, Jugador jugador, double fuerza) throws PokerException {
        long maximo = mano.apuestaMaxima();
        if (azar.nextDouble() < fuerza * 0.8 && maximo >= 1) {
            long monto = Math.round(mesa.getApuestaBase() * (1 + azar.nextInt(3) + 3 * fuerza));
            mesa.apostar(jugador, Math.min(monto, maximo));
        } else {
            mesa.pasar(jugador);
        }
    }

    /** Cuanto más caro es seguir en relación a lo que tiene, mejor mano necesita. */
    private void responder(Mesa mesa, Mano mano, Jugador jugador, double fuerza) throws PokerException {
        double costo = (double) mano.getApuesta() / jugador.getSaldo();
        if (fuerza + azar.nextDouble() * 0.25 > 0.25 + costo * 0.6) {
            mesa.pagarApuesta(jugador);
        } else {
            mesa.pasar(jugador);
        }
    }

    /** Conserva lo que forma figura; si no tiene nada, sus dos cartas más altas. */
    Set<Integer> cartasACambiar(List<Carta> cartas, ManoEvaluada mano) {
        if (mano.getJerarquia() >= JERARQUIA_ESCALERA) {
            return Set.of();
        }
        List<Integer> valores = cartas.stream().map(Carta::valor).toList();
        Set<Integer> cambiar = IntStream.range(0, cartas.size()).boxed()
                .filter(i -> Collections.frequency(valores, valores.get(i)) == 1)
                .collect(Collectors.toCollection(HashSet::new));
        if (mano.getJerarquia() == 0) {
            IntStream.range(0, cartas.size()).boxed()
                    .sorted((a, b) -> cartas.get(b).compareTo(cartas.get(a))).limit(2).forEach(cambiar::remove);
        }
        return cambiar;
    }
}
