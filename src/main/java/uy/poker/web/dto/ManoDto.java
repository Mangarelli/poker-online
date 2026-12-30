package uy.poker.web.dto;

import uy.poker.dominio.Mano;

/** Una mano en el historial del administrador. Ganador y figura son null si no corresponden. */
public record ManoDto(int numero, int jugadores, long apostado, String estado, String ganador, String figura) {

    public static ManoDto de(Mano mano) {
        return new ManoDto(mano.getNumero(), mano.getParticipaciones().size(), mano.getTotalApostado(),
                mano.getEstado().getNombre(),
                mano.getGanador() == null ? null : mano.getGanador().getJugador().getNombre(),
                mano.huboComparacion() ? mano.evaluar(mano.getGanador()).getFigura().getNombre() : null);
    }
}
