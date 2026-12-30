package uy.poker.dominio.figura;

import java.util.List;
import uy.poker.dominio.Carta;

/** Conoce las figuras del juego, de mayor a menor. */
public class EvaluadorFiguras {

    private final List<Figura> figuras = List.of(
            new EscaleraDeColor(),
            new FiguraPorGrupos("Póker", "Cuatro cartas iguales", 4),
            new FiguraPorGrupos("Full", "Una pierna y un par", 3, 2),
            new Color(),
            new Escalera(),
            new FiguraPorGrupos("Pierna", "Tres cartas iguales", 3),
            new FiguraPorGrupos("Doble par", "Dos pares distintos", 2, 2),
            new FiguraPorGrupos("Par", "Dos cartas iguales", 2),
            new SinFigura());

    public ManoEvaluada evaluar(List<Carta> cartas) {
        AnalisisCartas analisis = new AnalisisCartas(cartas);
        int posicion = 0;
        while (!figuras.get(posicion).seCumple(analisis)) {
            posicion++;
        }
        return new ManoEvaluada(figuras.get(posicion), figuras.size() - 1 - posicion, analisis);
    }

    public List<Figura> getFiguras() { return figuras; }
}
