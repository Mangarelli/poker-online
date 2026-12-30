package uy.poker.dominio.estado;

import uy.poker.dominio.Mano;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.PokerException;
import uy.poker.dominio.Situacion;

public class EsperandoApuesta extends EstadoMano {

    public EsperandoApuesta() {
        super("Esperando apuesta");
    }

    @Override
    public void pasar(Mano mano, Participacion quien) throws PokerException {
        if (!quien.estaPendiente()) {
            throw new PokerException("Ya pasaste");
        }
        quien.setSituacion(Situacion.PASO);
    }

    @Override
    public void apostar(Mano mano, Participacion quien, long monto) throws PokerException {
        if (!quien.estaPendiente()) {
            throw new PokerException("Ya no podés apostar");
        }
        if (monto < 1) {
            throw new PokerException("Apuesta mínima $ 1");
        }
        if (monto > mano.apuestaMaxima()) {
            throw new PokerException("Apuesta máxima $ " + mano.apuestaMaxima());
        }
        mano.abrirApuesta(quien, monto);
    }

    @Override
    public boolean espera(Participacion quien) {
        return quien.estaPendiente();
    }

    /** Todos pasaron: termina sin ganador y el pozo se acumula. */
    @Override
    public EstadoMano siguiente(Mano mano) {
        return new Terminada();
    }

    @Override
    public void jugarPorDefecto(Mano mano, Participacion quien) throws PokerException {
        mano.pasar(quien.getJugador());
    }
}
