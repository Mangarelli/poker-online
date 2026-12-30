package uy.poker.dominio.estado;

import uy.poker.dominio.Mano;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.PokerException;

public class Terminada extends EstadoMano {

    public Terminada() {
        super("Terminada");
    }

    @Override
    public void continuar(Participacion quien) throws PokerException {
        if (quien.sinSaldo()) {
            throw new PokerException("No tenés saldo para continuar jugando");
        }
        quien.setContinua();
    }

    @Override
    public boolean espera(Participacion quien) {
        return !quien.continua() && !quien.sinSaldo();
    }

    @Override
    public EstadoMano siguiente(Mano mano) {
        return this;
    }

    /** Quien no responde al final de una mano deja la mesa. */
    @Override
    public void jugarPorDefecto(Mano mano, Participacion quien) {
        quien.getJugador().getMesa().retirar(quien.getJugador(), "Saliste de la mesa por inactividad");
    }
}
