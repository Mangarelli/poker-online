package uy.poker;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uy.poker.dominio.figura.EvaluadorFiguras;
import uy.poker.dominio.figura.Figura;
import uy.poker.dominio.figura.ManoEvaluada;

class FigurasTest {

    private final EvaluadorFiguras evaluador = new EvaluadorFiguras();

    private ManoEvaluada mano(String cartas) {
        return evaluador.evaluar(Cartas.de(cartas));
    }

    @ParameterizedTest
    @CsvSource({
        "9C TC JC QC KC, Escalera de color",
        "8C 8D 8T 8P 2C, Póker",
        "8C 8D 8T 2P 2C, Full",
        "2C 5C 9C JC KC, Color",
        "5C 6D 7T 8P 9C, Escalera",
        "AC 2D 3T 4P 5C, Escalera",
        "TC JD QT KP AC, Escalera",
        "QC KD AT 2P 3C, Sin figura",
        "8C 8D 8T 3P 2C, Pierna",
        "8C 8D 3T 3P 2C, Doble par",
        "8C 8D 4T 3P 2C, Par",
        "KC 8D 4T 3P 2C, Sin figura",
    })
    void reconoceLaMejorFigura(String cartas, String figura) {
        assertThat(mano(cartas).getFigura().getNombre()).isEqualTo(figura);
    }

    @ParameterizedTest
    @CsvSource({
        "8C 8D 8T 8P 2C, 5C 6D 7T 8P 9C",  // póker a escalera
        "5C 6D 7T 8P 9C, AC AD AT 3P 2C",  // escalera a pierna
        "2C 2D 2T 3P 4C, AC AD KT QP JC",  // pierna a par
        "2C 2D 3T 4P 6C, AC KD QT JP 9C",  // par a sin figura
        "8C 8D 8T 3P 2C, 7C 7D 7T AP KC",  // pierna de 8 a pierna de 7
        "8C 8P AT 3P 2C, 8D 8T KT QP JC",  // mismo par: decide la carta más alta
        "2C 3D 4T 5P 6C, AC 2D 3T 4P 5C",  // la escalera con as bajo es la menor
        "AC 9D 7T 5P 3C, AD 9C 7P 5T 3D",  // mismos valores: decide el palo
        "8C 8P 7T 5P 3C, 8D 8T 7D 5T 3D",  // mismo par y mismas cartas: decide el palo del par
    })
    void laPrimeraManoLeGanaALaSegunda(String mejor, String peor) {
        assertThat(mano(mejor)).isGreaterThan(mano(peor));
        assertThat(mano(peor)).isLessThan(mano(mejor));
    }

    @Test
    void listaLasFigurasDeMayorAMenor() {
        assertThat(evaluador.getFiguras()).extracting(Figura::getNombre)
                .startsWith("Escalera de color", "Póker").endsWith("Par", "Sin figura");
    }
}
