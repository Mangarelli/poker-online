package uy.poker.dominio.estado;

import java.util.Set;
import uy.poker.dominio.Mano;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.PokerException;

public class PidiendoCartas extends EstadoMano {

    public PidiendoCartas() {
        super("Pidiendo cartas");
    }

    @Override
    public void cambiarCartas(Mano mano, Participacion quien, Set<Integer> posiciones) throws PokerException {
        if (!quien.disputaElPozo()) {
            throw new PokerException("No pagaste la apuesta, no podés pedir cartas");
        }
        if (quien.pidioCartas()) {
            throw new PokerException("Ya pediste cartas");
        }
        quien.cambiarCartas(posiciones, mano.getMazo());
    }

    @Override
    public boolean espera(Participacion quien) {
        return quien.disputaElPozo() && !quien.pidioCartas();
    }

    @Override
    public EstadoMano siguiente(Mano mano) {
        mano.compararManos();
        return new Terminada();
    }

    @Override
    public void jugarPorDefecto(Mano mano, Participacion quien) throws PokerException {
        mano.cambiarCartas(quien.getJugador(), Set.of());
    }
}
