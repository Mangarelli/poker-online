package uy.poker.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import uy.poker.dominio.estado.ApuestaIniciada;
import uy.poker.dominio.estado.EsperandoApuesta;
import uy.poker.dominio.estado.EstadoMano;
import uy.poker.dominio.estado.Terminada;
import uy.poker.dominio.figura.EvaluadorFiguras;
import uy.poker.dominio.figura.ManoEvaluada;

/**
 * Una ronda del juego, desde que se reparte hasta que alguien se lleva el pozo.
 * Qué se puede hacer en cada momento lo decide {@link EstadoMano} (patrón State).
 */
public class Mano {

    private final int numero;
    private final Mazo mazo;
    private final EvaluadorFiguras evaluador;
    private final List<Participacion> participaciones = new ArrayList<>();
    private EstadoMano estado = new EsperandoApuesta();
    private long pozo;
    private long totalApostado;
    private long apuesta;
    private Participacion ganador;
    private boolean huboComparacion;

    /** Cobra la luz a cada jugador y reparte. El pozo arranca con lo acumulado de la mano anterior. */
    Mano(int numero, List<Jugador> jugadores, long luz, long acumulado, Mazo mazo, EvaluadorFiguras evaluador) {
        this.numero = numero;
        this.mazo = mazo;
        this.evaluador = evaluador;
        this.pozo = acumulado;
        for (Jugador jugador : jugadores) {
            aportar(jugador, luz);
            participaciones.add(new Participacion(jugador, mazo.sacar(Participacion.CARTAS_POR_MANO)));
        }
    }

    // ---------- Jugadas ----------

    public void pasar(Jugador jugador) throws PokerException {
        estado.pasar(this, participacionDe(jugador));
        avanzar();
    }

    public void apostar(Jugador jugador, long monto) throws PokerException {
        estado.apostar(this, participacionDe(jugador), monto);
        avanzar();
    }

    public void pagarApuesta(Jugador jugador) throws PokerException {
        estado.pagar(this, participacionDe(jugador));
        avanzar();
    }

    public void cambiarCartas(Jugador jugador, Set<Integer> posiciones) throws PokerException {
        if (posiciones.stream().anyMatch(p -> p == null || p < 0 || p >= Participacion.CARTAS_POR_MANO)) {
            throw new PokerException("Las cartas elegidas no son válidas");
        }
        estado.cambiarCartas(this, participacionDe(jugador), posiciones);
        avanzar();
    }

    public void continuar(Jugador jugador) throws PokerException {
        estado.continuar(participacionDe(jugador));
    }

    void retirar(Jugador jugador) {
        participaciones.stream().filter(p -> p.getJugador() == jugador)
                .forEach(p -> p.setSituacion(Situacion.SE_FUE));
        avanzar();
    }

    // ---------- Para los estados ----------

    public void aportar(Jugador jugador, long monto) {
        jugador.pagar(monto);
        pozo += monto;
        totalApostado += monto;
    }

    /** Todos los demás tienen que responder, incluso quienes ya habían pasado. */
    public void abrirApuesta(Participacion apostador, long monto) {
        apuesta = monto;
        aportar(apostador.getJugador(), monto);
        participaciones.stream().filter(Participacion::disputaElPozo)
                .forEach(p -> p.setSituacion(Situacion.ACCION_PENDIENTE));
        apostador.setSituacion(Situacion.APUESTA_INICIADA);
        estado = new ApuestaIniciada();
    }

    public void compararManos() {
        huboComparacion = true;
        ganador = enDisputa().stream().max((a, b) -> evaluar(a).compareTo(evaluar(b))).orElseThrow();
    }

    /** Mayor apuesta posible: la que cualquiera de los que siguen en la mano podría pagar. */
    public long apuestaMaxima() {
        return enDisputa().stream().mapToLong(p -> p.getJugador().getSaldo()).min().orElse(0);
    }

    private void avanzar() {
        if (estaTerminada()) {
            return;
        }
        List<Participacion> quedan = enDisputa();
        if (quedan.size() == 1) {
            ganador = quedan.get(0);
            estado = new Terminada();
        } else if (getPendientes().isEmpty()) {
            estado = estado.siguiente(this);
        }
    }

    // ---------- Consultas ----------

    public Participacion participacionDe(Jugador jugador) throws PokerException {
        return participaciones.stream().filter(p -> p.getJugador() == jugador).findFirst()
                .orElseThrow(() -> new PokerException("No estás participando de esta mano"));
    }

    private List<Participacion> enDisputa() {
        return participaciones.stream().filter(Participacion::disputaElPozo).toList();
    }

    /** Jugadores de los que el estado actual espera una decisión. */
    public List<Participacion> getPendientes() {
        return participaciones.stream()
                .filter(p -> p.getSituacion() != Situacion.SE_FUE && estado.espera(p)).toList();
    }

    public ManoEvaluada evaluar(Participacion participacion) {
        return evaluador.evaluar(participacion.getCartas());
    }

    public boolean estaTerminada() { return estado instanceof Terminada; }

    public int getNumero() { return numero; }
    public Mazo getMazo() { return mazo; }
    public EstadoMano getEstado() { return estado; }
    public long getPozo() { return pozo; }
    public long getTotalApostado() { return totalApostado; }
    public long getApuesta() { return apuesta; }
    public List<Participacion> getParticipaciones() { return Collections.unmodifiableList(participaciones); }

    /** @return null si la mano no terminó o nadie apostó */
    public Participacion getGanador() { return ganador; }

    /** @return true si se mostraron las cartas; false si ganó porque nadie le pagó */
    public boolean huboComparacion() { return huboComparacion; }
}
