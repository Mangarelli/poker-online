package uy.poker.dominio.figura;

/** Figuras que se forman con cartas de igual valor: póker, full, pierna, doble par y par. */
public class FiguraPorGrupos extends Figura {

    private final int[] grupos;

    public FiguraPorGrupos(String nombre, String descripcion, int... grupos) {
        super(nombre, descripcion);
        this.grupos = grupos;
    }

    @Override
    public boolean seCumple(AnalisisCartas cartas) {
        return cartas.tieneGrupos(grupos);
    }
}
