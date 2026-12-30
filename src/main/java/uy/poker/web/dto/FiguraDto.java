package uy.poker.web.dto;

import uy.poker.dominio.figura.Figura;

public record FiguraDto(String nombre, String descripcion) {

    public static FiguraDto de(Figura figura) {
        return new FiguraDto(figura.getNombre(), figura.getDescripcion());
    }
}
