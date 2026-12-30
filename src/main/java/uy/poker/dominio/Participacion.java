package uy.poker.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Un jugador dentro de una mano: sus cartas y lo que fue decidiendo. */
public class Participacion {

    public static final int CARTAS_POR_MANO = 5;

    private final Jugador jugador;
    private final List<Carta> cartas;
    private final Set<Integer> posicionesCambiadas = new HashSet<>();
    private Situacion situacion = Situacion.ACCION_PENDIENTE;
    private boolean pidioCartas;
    private boolean continua;
    private boolean sinSaldo;

    Participacion(Jugador jugador, List<Carta> cartas) {
        this.jugador = jugador;
        this.cartas = new ArrayList<>(cartas);
    }

    public void cambiarCartas(Set<Integer> posiciones, Mazo mazo) {
        posiciones.forEach(p -> cartas.set(p, mazo.sacar()));
        posicionesCambiadas.addAll(posiciones);
        pidioCartas = true;
    }

    public void setSituacion(Situacion situacion) { this.situacion = situacion; }
    public void setContinua() { this.continua = true; }
    void setSinSaldo() { this.sinSaldo = true; }

    public Jugador getJugador() { return jugador; }
    public List<Carta> getCartas() { return Collections.unmodifiableList(cartas); }
    public Situacion getSituacion() { return situacion; }
    public Set<Integer> getPosicionesCambiadas() { return Collections.unmodifiableSet(posicionesCambiadas); }
    public boolean pidioCartas() { return pidioCartas; }
    public boolean continua() { return continua; }
    public boolean sinSaldo() { return sinSaldo; }
    public boolean disputaElPozo() { return situacion.disputaElPozo(); }
    public boolean estaPendiente() { return situacion == Situacion.ACCION_PENDIENTE; }
}
