package uy.poker.dominio.estado;

import uy.poker.dominio.Mano;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.PokerException;
import uy.poker.dominio.Situacion;

public class ApuestaIniciada extends EstadoMano {

    public ApuestaIniciada() {
        super("Apuesta iniciada");
    }

    @Override
    public void pasar(Mano mano, Participacion quien) throws PokerException {
        validarQuePuedeResponder(quien);
        quien.setSituacion(Situacion.NO_PAGO);
    }

    @Override
    public void pagar(Mano mano, Participacion quien) throws PokerException {
        validarQuePuedeResponder(quien);
        mano.aportar(quien.getJugador(), mano.getApuesta());
        quien.setSituacion(Situacion.APUESTA_PAGADA);
    }

    private void validarQuePuedeResponder(Participacion quien) throws PokerException {
        switch (quien.getSituacion()) {
            case APUESTA_INICIADA -> throw new PokerException("Vos iniciaste esta apuesta");
            case APUESTA_PAGADA -> throw new PokerException("Ya pagaste esta apuesta");
            case NO_PAGO -> throw new PokerException("Ya pasaste");
            default -> { }
        }
    }

    @Override
    public boolean espera(Participacion quien) {
        return quien.estaPendiente();
    }

    @Override
    public EstadoMano siguiente(Mano mano) {
        return new PidiendoCartas();
    }

    @Override
    public void jugarPorDefecto(Mano mano, Participacion quien) throws PokerException {
        mano.pasar(quien.getJugador());
    }
}
