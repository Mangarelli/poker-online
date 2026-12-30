package uy.poker.web.dto;

import uy.poker.dominio.Carta;

public record CartaDto(String valor, String palo) {

    public static CartaDto de(Carta carta) {
        return new CartaDto(carta.nombreValor(), carta.palo().name().toLowerCase());
    }
}
