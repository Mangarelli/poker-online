package uy.poker.web.dto;

import java.util.List;
import java.util.stream.IntStream;
import uy.poker.dominio.Mano;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.Situacion;
import uy.poker.dominio.estado.PidiendoCartas;

/**
 * Un participante visto por un jugador concreto.
 *
 * @param cartas las que no puede ver van en null: nunca salen del servidor
 * @param figura null si no ve todas las cartas
 */
public record ParticipanteDto(String nombre, long saldo, String situacion, boolean activo, boolean pendiente,
                              boolean ganador, boolean sinSaldo, Integer cartasPedidas, List<CartaDto> cartas, String figura) {

    static ParticipanteDto de(Mano mano, Participacion p, boolean esPropio) {
        boolean seMuestra = mano.huboComparacion() && p.disputaElPozo();
        List<CartaDto> cartas = IntStream.range(0, Participacion.CARTAS_POR_MANO)
                .mapToObj(i -> seMuestra || esPropio && veCartaPropia(mano, p, i) ? CartaDto.de(p.getCartas().get(i)) : null)
                .toList();
        return new ParticipanteDto(p.getJugador().getNombre(), p.getJugador().getSaldo(), situacion(mano, p),
                p.disputaElPozo(), mano.getPendientes().contains(p), mano.getGanador() == p, p.sinSaldo(),
                p.pidioCartas() ? p.getPosicionesCambiadas().size() : null, cartas,
                cartas.contains(null) ? null : mano.evaluar(p).getFigura().getNombre());
    }

    /** Las cartas nuevas quedan boca abajo hasta que termina la mano. */
    private static boolean veCartaPropia(Mano mano, Participacion p, int posicion) {
        return mano.estaTerminada() || !p.getPosicionesCambiadas().contains(posicion);
    }

    private static String situacion(Mano mano, Participacion p) {
        if (mano.estaTerminada() && p.continua() && p.getSituacion() != Situacion.SE_FUE) {
            return "Sigue jugando";
        }
        if (mano.getEstado() instanceof PidiendoCartas && mano.getPendientes().contains(p)) {
            return "Eligiendo";
        }
        return p.pidioCartas() && !mano.estaTerminada()
                ? "Pidió " + p.getPosicionesCambiadas().size() : p.getSituacion().getNombre();
    }
}
