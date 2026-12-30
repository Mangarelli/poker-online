package uy.poker.dominio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import uy.poker.dominio.estado.EstadoMano;
import uy.poker.dominio.figura.EvaluadorFiguras;
import uy.poker.observador.Observable;

/** Una mesa encadena manos hasta que queda un solo jugador. Avisa su número a los observadores con cada cambio. */
public class Mesa extends Observable {

    public static final Duration TIEMPO_POR_DECISION = Duration.ofSeconds(45);
    public static final int MIN_JUGADORES = 2;
    public static final int MAX_JUGADORES = 5;
    private static final int LUCES_PARA_INGRESAR = 10;

    private final int numero;
    private final int jugadoresRequeridos;
    private final long apuestaBase;
    private final int comision;
    private final Supplier<Mazo> mazos;
    private final EvaluadorFiguras evaluador;
    private final Clock reloj;
    private final List<Jugador> jugadores = new ArrayList<>();
    private final List<Mano> manos = new ArrayList<>();
    private EstadoMesa estado = EstadoMesa.ABIERTA;
    private long acumulado;
    private long recaudado;
    private boolean manoLiquidada;
    private Object etapaCronometrada;
    private Instant vencimiento;

    public Mesa(int numero, int jugadoresRequeridos, long apuestaBase, int comision,
                Supplier<Mazo> mazos, EvaluadorFiguras evaluador, Clock reloj) throws PokerException {
        if (jugadoresRequeridos < MIN_JUGADORES || jugadoresRequeridos > MAX_JUGADORES) {
            throw new PokerException("Cantidad de jugadores no válida");
        }
        if (apuestaBase < 1) {
            throw new PokerException("Apuesta base inválida");
        }
        if (comision < 1 || comision > 50) {
            throw new PokerException("Comisión inválida");
        }
        this.numero = numero;
        this.jugadoresRequeridos = jugadoresRequeridos;
        this.apuestaBase = apuestaBase;
        this.comision = comision;
        this.mazos = mazos;
        this.evaluador = evaluador;
        this.reloj = reloj;
    }

    // ---------- Entrar y salir ----------

    public void ingresar(Jugador jugador) throws PokerException {
        if (jugador.getMesa() != null) {
            throw new PokerException("Ya estás en una mesa");
        }
        if (estado != EstadoMesa.ABIERTA) {
            throw new PokerException("La mesa ya no admite jugadores");
        }
        if (jugador.getSaldo() / LUCES_PARA_INGRESAR < apuestaBase) {
            throw new PokerException("Saldo insuficiente");
        }
        jugadores.add(jugador);
        jugador.entrarA(this);
        if (jugadores.size() == jugadoresRequeridos) {
            estado = EstadoMesa.INICIADA;
            repartirMano();
        }
        avisar(numero);
    }

    public void retirar(Jugador jugador, String motivo) {
        if (!jugadores.remove(jugador)) {
            return;
        }
        jugador.salirDeLaMesa(motivo);
        if (estado == EstadoMesa.INICIADA) {
            getManoActual().retirar(jugador);
        }
        procesar();
    }

    // ---------- Jugadas ----------

    public void pasar(Jugador jugador) throws PokerException {
        manoEnJuego().pasar(jugador);
        procesar();
    }

    public void apostar(Jugador jugador, long monto) throws PokerException {
        manoEnJuego().apostar(jugador, monto);
        procesar();
    }

    public void pagarApuesta(Jugador jugador) throws PokerException {
        manoEnJuego().pagarApuesta(jugador);
        procesar();
    }

    public void cambiarCartas(Jugador jugador, Set<Integer> posiciones) throws PokerException {
        manoEnJuego().cambiarCartas(jugador, posiciones);
        procesar();
    }

    public void continuar(Jugador jugador) throws PokerException {
        manoEnJuego().continuar(jugador);
        procesar();
    }

    /** El paso del tiempo: juegan los bots y se resuelve por quienes no decidieron a tiempo. */
    public void tic() {
        Instant ahora = reloj.instant();
        for (Jugador jugador : List.copyOf(jugadores)) {
            // La jugada de un bot puede dejar a otro afuera o terminar la mesa.
            if (jugador instanceof Bot bot && bot.getMesa() == this) {
                bot.tic(ahora);
            }
        }
        if (estado == EstadoMesa.INICIADA && !ahora.isBefore(vencimiento)) {
            resolverPorTiempo();
        }
    }

    private void resolverPorTiempo() {
        Mano mano = getManoActual();
        EstadoMano etapa = mano.getEstado();
        for (Participacion pendiente : mano.getPendientes()) {
            if (mano.getEstado() == etapa && estado == EstadoMesa.INICIADA) {
                try {
                    etapa.jugarPorDefecto(mano, pendiente);
                } catch (PokerException e) {
                    throw new IllegalStateException("La jugada por defecto siempre debería ser válida", e);
                }
            }
        }
        procesar();
    }

    // ---------- Avance del juego ----------

    private void procesar() {
        if (estado == EstadoMesa.INICIADA) {
            Mano mano = getManoActual();
            if (mano.estaTerminada() && !manoLiquidada) {
                liquidar(mano);
            }
            if (jugadores.stream().allMatch(Jugador::esBot)) {
                finalizar();
            } else if (mano.estaTerminada() && mano.getPendientes().isEmpty()) {
                iniciarSiguienteMano(mano);
            }
            cronometrar();
        }
        avisar(numero);
    }

    private void liquidar(Mano mano) {
        manoLiquidada = true;
        if (mano.getGanador() == null) {
            acumulado = mano.getPozo();
        } else {
            long comisionCobrada = mano.getPozo() - premioDe(mano);
            recaudado += comisionCobrada;
            mano.getGanador().getJugador().cobrar(premioDe(mano));
        }
        mano.getParticipaciones().stream()
                .filter(p -> p.getJugador().getSaldo() <= apuestaBase)
                .forEach(Participacion::setSinSaldo);
    }

    public long premioDe(Mano mano) {
        return mano.getPozo() - mano.getPozo() * comision / 100;
    }

    private void iniciarSiguienteMano(Mano anterior) {
        for (Participacion p : anterior.getParticipaciones()) {
            if (p.sinSaldo() && jugadores.remove(p.getJugador())) {
                p.getJugador().salirDeLaMesa("No tenés saldo para continuar jugando");
            }
        }
        if (jugadores.size() < MIN_JUGADORES) {
            finalizar();
        } else {
            repartirMano();
        }
    }

    private void repartirMano() {
        manos.add(new Mano(manos.size() + 1, jugadores, apuestaBase, acumulado, mazos.get(), evaluador));
        acumulado = 0;
        manoLiquidada = false;
        cronometrar();
    }

    /** Si quedó un pozo acumulado se lo lleva el último jugador, para que no se pierda dinero. */
    private void finalizar() {
        estado = EstadoMesa.FINALIZADA;
        if (jugadores.isEmpty()) {
            recaudado += acumulado;
        } else {
            jugadores.get(0).cobrar(acumulado);
        }
        acumulado = 0;
        jugadores.forEach(j -> j.salirDeLaMesa("La mesa ha finalizado"));
        jugadores.clear();
    }

    /** Cada etapa de cada mano tiene su propio plazo. */
    private void cronometrar() {
        Object etapa = getManoActual().getEstado();
        if (etapa != etapaCronometrada) {
            etapaCronometrada = etapa;
            vencimiento = reloj.instant().plus(TIEMPO_POR_DECISION);
        }
    }

    // ---------- Consultas ----------

    private Mano manoEnJuego() throws PokerException {
        if (estado != EstadoMesa.INICIADA) {
            throw new PokerException("El juego todavía no comenzó");
        }
        return getManoActual();
    }

    /** @return null si la mesa todavía no se inició */
    public Mano getManoActual() { return manos.isEmpty() ? null : manos.get(manos.size() - 1); }

    public long getSegundosRestantes() {
        return vencimiento == null ? 0 : Math.max(0, Duration.between(reloj.instant(), vencimiento).toSeconds());
    }

    public long getTotalApostado() { return manos.stream().mapToLong(Mano::getTotalApostado).sum(); }
    public long getRecaudado() { return recaudado; }
    public long getAcumulado() { return acumulado; }
    public int getNumero() { return numero; }
    public int getJugadoresRequeridos() { return jugadoresRequeridos; }
    public long getApuestaBase() { return apuestaBase; }
    public int getComision() { return comision; }
    public EstadoMesa getEstado() { return estado; }
    public List<Jugador> getJugadores() { return Collections.unmodifiableList(jugadores); }
    public List<Mano> getManos() { return Collections.unmodifiableList(manos); }
}
