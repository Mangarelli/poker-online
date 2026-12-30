package uy.poker.web.dto;

import java.util.List;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.Mano;
import uy.poker.dominio.Mesa;
import uy.poker.dominio.Participacion;

/** La mesa como la ve uno de sus jugadores. */
public record PartidaDto(MesaDto mesa, ManoActual mano) {

    /**
     * @param premio lo que cobró el ganador, sin la comisión; 0 si no hubo
     * @param yo null si el jugador no participa de la mano
     */
    public record ManoActual(int numero, String estado, long pozo, long apuesta, long apuestaMaxima, long segundos,
                             long premio, boolean huboComparacion, ParticipanteDto yo, List<ParticipanteDto> rivales) { }

    public static PartidaDto de(Mesa mesa, Jugador jugador) {
        Mano mano = mesa.getManoActual();
        return new PartidaDto(MesaDto.de(mesa), mano == null ? null : manoDe(mesa, mano, jugador));
    }

    private static ManoActual manoDe(Mesa mesa, Mano mano, Jugador jugador) {
        List<Participacion> todos = mano.getParticipaciones();
        return new ManoActual(mano.getNumero(), mano.getEstado().getNombre(), mano.getPozo(), mano.getApuesta(),
                mano.apuestaMaxima(), mesa.getSegundosRestantes(), mano.getGanador() == null ? 0 : mesa.premioDe(mano),
                mano.huboComparacion(),
                todos.stream().filter(p -> p.getJugador() == jugador).findFirst()
                        .map(p -> ParticipanteDto.de(mano, p, true)).orElse(null),
                todos.stream().filter(p -> p.getJugador() != jugador)
                        .map(p -> ParticipanteDto.de(mano, p, false)).toList());
    }
}
