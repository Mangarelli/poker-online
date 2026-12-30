package uy.poker.dominio;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;
import uy.poker.dominio.estado.EstadoMano;

/** Rival automático. Se toma unos segundos para decidir y solo mira sus propias cartas. */
public class Bot extends Jugador {

    private static final int DEMORA_MINIMA_MS = 1200;
    private static final int DEMORA_EXTRA_MS = 2800;

    private final Random azar;
    private final EstrategiaBot estrategia;
    private EstadoMano etapa;
    private Instant decideEn;

    public Bot(String nombre, long saldo, Random azar) {
        super("bot", nombre, "", saldo);
        this.azar = azar;
        this.estrategia = new EstrategiaBot(azar);
    }

    void tic(Instant ahora) {
        Mano mano = getMesa().getManoActual();
        if (mano.getPendientes().stream().noneMatch(p -> p.getJugador() == this)) {
            return;
        }
        if (etapa != mano.getEstado()) {
            etapa = mano.getEstado();
            decideEn = ahora.plus(Duration.ofMillis(DEMORA_MINIMA_MS + azar.nextInt(DEMORA_EXTRA_MS)));
        } else if (!ahora.isBefore(decideEn)) {
            estrategia.decidir(getMesa(), this);
        }
    }

    @Override
    public boolean esBot() { return true; }
}
