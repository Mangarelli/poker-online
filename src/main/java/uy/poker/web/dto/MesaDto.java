package uy.poker.web.dto;

import java.util.List;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.Mesa;

public record MesaDto(int numero, String estado, int requeridos, List<String> jugadores, long apuestaBase,
                      int comision, int manos, long apostado, long recaudado) {

    public static MesaDto de(Mesa mesa) {
        return new MesaDto(mesa.getNumero(), mesa.getEstado().getNombre(), mesa.getJugadoresRequeridos(),
                mesa.getJugadores().stream().map(Jugador::getNombre).toList(), mesa.getApuestaBase(),
                mesa.getComision(), mesa.getManos().size(), mesa.getTotalApostado(), mesa.getRecaudado());
    }
}
