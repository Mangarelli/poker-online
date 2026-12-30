package uy.poker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uy.poker.dominio.Bot;
import uy.poker.dominio.EstadoMesa;
import uy.poker.dominio.EstrategiaBot;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.Mazo;
import uy.poker.dominio.Mesa;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.PokerException;
import uy.poker.dominio.figura.EvaluadorFiguras;

class MesaTest {

    /** Ana recibe par de reyes, Beto par de ochos y Caro nada. Después hay un rey y cartas sueltas. */
    private static final String REPARTO = "KC KD 4T 3P 2C  8C 8D 5T 6P 9C  AC JD 7T 5P 3C  KT 2D 3D 4D 6D 7D 9D TD QD";

    private final RelojDePrueba reloj = new RelojDePrueba();
    private final Jugador ana = jugador("Ana", 1000);
    private final Jugador beto = jugador("Beto", 1000);
    private final Jugador caro = jugador("Caro", 1000);

    private static Jugador jugador(String nombre, long saldo) {
        return new Jugador(nombre, nombre, "", saldo);
    }

    private Mesa mesa(int requeridos) throws PokerException {
        return new Mesa(1, requeridos, 50, 10, () -> new Mazo(Cartas.de(REPARTO)), new EvaluadorFiguras(), reloj);
    }

    private Mesa mesaCon(Jugador... jugadores) throws PokerException {
        Mesa mesa = mesa(jugadores.length);
        for (Jugador jugador : jugadores) {
            mesa.ingresar(jugador);
        }
        return mesa;
    }

    private String estadoMano(Mesa mesa) {
        return mesa.getManoActual().getEstado().getNombre();
    }

    @ParameterizedTest
    @CsvSource({
        "1, 50, 10, Cantidad de jugadores no válida", "6, 50, 10, Cantidad de jugadores no válida",
        "2, 0, 10, Apuesta base inválida", "2, 50, 0, Comisión inválida", "2, 50, 51, Comisión inválida",
    })
    void validaLosDatosDeLaMesa(int jugadores, long luz, int comision, String mensaje) {
        assertThatThrownBy(() -> new Mesa(1, jugadores, luz, comision, null, null, reloj)).hasMessage(mensaje);
    }

    @Test
    void comienzaCuandoEntraElUltimoCobrandoLaLuzYRepartiendo() throws PokerException {
        Mesa mesa = mesa(2);
        mesa.ingresar(ana);
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.ABIERTA);
        mesa.ingresar(beto);
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.INICIADA);
        assertThat(mesa.getManoActual().getPozo()).isEqualTo(100);
        assertThat(ana.getSaldo()).isEqualTo(950);
        assertThat(mesa.getManoActual().getParticipaciones()).allMatch(p -> p.getCartas().size() == 5);
        assertThatThrownBy(() -> mesa.ingresar(caro)).hasMessage("La mesa ya no admite jugadores");
    }

    @Test
    void exigeDiezLucesDeSaldoYUnaSolaMesaPorJugador() throws PokerException {
        assertThatThrownBy(() -> mesa(2).ingresar(jugador("Pobre", 499))).hasMessage("Saldo insuficiente");
        mesa(2).ingresar(ana);
        assertThatThrownBy(() -> mesa(2).ingresar(ana)).hasMessage("Ya estás en una mesa");
    }

    @Test
    void manoCompletaConCambioDeCartas() throws PokerException {
        Mesa mesa = mesaCon(ana, beto, caro);
        mesa.pasar(beto);
        mesa.apostar(ana, 200);
        mesa.pagarApuesta(beto); // había pasado, pero puede pagar
        mesa.pasar(caro);
        assertThat(estadoMano(mesa)).isEqualTo("Pidiendo cartas");
        mesa.cambiarCartas(ana, Set.of(2));
        mesa.cambiarCartas(beto, Set.of());

        assertThat(estadoMano(mesa)).isEqualTo("Terminada");
        Participacion ganador = mesa.getManoActual().getGanador();
        assertThat(ganador.getJugador()).isSameAs(ana);
        assertThat(mesa.getManoActual().evaluar(ganador).getFigura().getNombre()).isEqualTo("Pierna");
        assertThat(ana.getSaldo()).as("750 más el pozo de 550 menos 10%%").isEqualTo(750 + 495);
        assertThat(beto.getSaldo()).isEqualTo(750);
        assertThat(caro.getSaldo()).isEqualTo(950);
        assertThat(mesa.getRecaudado()).isEqualTo(55);
    }

    @Test
    void siNadiePagaGanaQuienAposto() throws PokerException {
        Mesa mesa = mesaCon(ana, beto);
        mesa.apostar(beto, 100);
        mesa.pasar(ana);
        assertThat(mesa.getManoActual().getGanador().getJugador()).isSameAs(beto);
        assertThat(mesa.getManoActual().huboComparacion()).isFalse();
        assertThat(beto.getSaldo()).isEqualTo(850 + 180);
    }

    @Test
    void siTodosPasanElPozoSeAcumulaParaLaProxima() throws PokerException {
        Mesa mesa = mesaCon(ana, beto);
        mesa.pasar(ana);
        mesa.pasar(beto);
        assertThat(mesa.getManoActual().getGanador()).isNull();
        mesa.continuar(ana);
        assertThat(mesa.getManos()).hasSize(1);
        mesa.continuar(beto);
        assertThat(mesa.getManos()).hasSize(2);
        assertThat(mesa.getManoActual().getPozo()).isEqualTo(200);
    }

    @Test
    void rechazaLasJugadasFueraDeLugar() throws PokerException {
        Mesa mesa = mesaCon(ana, beto, caro);
        assertThatThrownBy(() -> mesa.pagarApuesta(ana)).hasMessage("No es posible pagar una apuesta en este momento");
        assertThatThrownBy(() -> mesa.cambiarCartas(ana, Set.of())).hasMessage("No es posible pedir cartas en este momento");
        assertThatThrownBy(() -> mesa.apostar(ana, 0)).hasMessage("Apuesta mínima $ 1");
        assertThatThrownBy(() -> mesa.apostar(ana, 951)).hasMessage("Apuesta máxima $ 950");
        mesa.pasar(ana);
        assertThatThrownBy(() -> mesa.apostar(ana, 50)).hasMessage("Ya no podés apostar");
        mesa.apostar(beto, 50);
        assertThatThrownBy(() -> mesa.apostar(caro, 50)).hasMessage("No es posible realizar una apuesta en este momento");
        assertThatThrownBy(() -> mesa.pagarApuesta(beto)).hasMessage("Vos iniciaste esta apuesta");
        mesa.pagarApuesta(ana);
        assertThatThrownBy(() -> mesa.pagarApuesta(ana)).hasMessage("Ya pagaste esta apuesta");
        mesa.pasar(caro);
        assertThatThrownBy(() -> mesa.cambiarCartas(caro, Set.of())).hasMessage("No pagaste la apuesta, no podés pedir cartas");
        assertThatThrownBy(() -> mesa.cambiarCartas(ana, Set.of(5))).hasMessage("Las cartas elegidas no son válidas");
        mesa.cambiarCartas(ana, Set.of(0));
        assertThatThrownBy(() -> mesa.cambiarCartas(ana, Set.of(0))).hasMessage("Ya pediste cartas");
    }

    @Test
    void quienSeQuedaSinSaldoDejaLaMesaYElUltimoLaFinaliza() throws PokerException {
        Jugador corto = jugador("Corto", 500);
        Mesa mesa = mesaCon(ana, corto);
        mesa.apostar(ana, 450);
        mesa.pagarApuesta(corto);
        mesa.cambiarCartas(ana, Set.of());
        mesa.cambiarCartas(corto, Set.of());
        assertThatThrownBy(() -> mesa.continuar(corto)).hasMessage("No tenés saldo para continuar jugando");
        mesa.continuar(ana);
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.FINALIZADA);
        assertThat(corto.getAviso()).isEqualTo("No tenés saldo para continuar jugando");
        assertThat(ana.getAviso()).isEqualTo("La mesa ha finalizado");
        assertThat(ana.getMesa()).isNull();
    }

    @Test
    void abandonarEnMediaManoEntregaElPozoAlQueQueda() throws PokerException {
        Mesa mesa = mesaCon(ana, beto);
        mesa.apostar(ana, 100);
        mesa.retirar(ana, null);
        assertThat(mesa.getManoActual().getGanador().getJugador()).isSameAs(beto);
        assertThat(beto.getSaldo()).isEqualTo(950 + 180);
        mesa.continuar(beto);
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.FINALIZADA);
    }

    @Test
    void elTiempoVencidoPasaPorElJugadorYDespuesLoRetira() throws PokerException {
        Mesa mesa = mesaCon(ana, beto);
        mesa.apostar(ana, 100);
        mesa.tic();
        assertThat(estadoMano(mesa)).isEqualTo("Apuesta iniciada");
        reloj.adelantar();
        mesa.tic();
        assertThat(mesa.getManoActual().getGanador().getJugador()).isSameAs(ana);
        mesa.continuar(ana);
        reloj.adelantar();
        mesa.tic();
        assertThat(beto.getAviso()).isEqualTo("Saliste de la mesa por inactividad");
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.FINALIZADA);
    }

    @Test
    void siSoloQuedanBotsLaMesaTermina() throws PokerException {
        Mesa mesa = mesaCon(ana, new Bot("Bot 1", 1000, new Random(1)), new Bot("Bot 2", 1000, new Random(2)));
        mesa.retirar(ana, null);
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.FINALIZADA);
    }

    @Test
    void losBotsJueganSolosHastaElFinal() throws PokerException {
        for (int semilla = 0; semilla < 100; semilla++) {
            Random azar = new Random(semilla);
            Mesa mesa = new Mesa(1, 5, 50, 5, () -> Mazo.barajado(azar), new EvaluadorFiguras(), reloj);
            Jugador persona = jugador("Ana", 1000);
            mesa.ingresar(persona);
            for (int i = 0; i < 4; i++) {
                mesa.ingresar(new Bot("Bot " + i, 500, azar));
            }
            EstrategiaBot estrategia = new EstrategiaBot(azar);
            for (int i = 0; i < 5000 && mesa.getEstado() == EstadoMesa.INICIADA; i++) {
                if (mesa.getManoActual().getPendientes().stream().anyMatch(p -> p.getJugador() == persona)) {
                    estrategia.decidir(mesa, persona);
                }
                reloj.adelantar(Duration.ofSeconds(4));
                mesa.tic();
            }
            assertThat(mesa.getEstado()).as("semilla %d", semilla).isEqualTo(EstadoMesa.FINALIZADA);
        }
    }

    /** Miles de manos al azar: ninguna jugada es inválida y nunca aparece ni se pierde dinero. */
    @Test
    void elDineroSeConservaEnCualquierPartida() throws PokerException {
        for (int semilla = 0; semilla < 300; semilla++) {
            Random azar = new Random(semilla);
            int cantidad = 2 + azar.nextInt(4);
            Mesa mesa = new Mesa(1, cantidad, 50, 5, () -> Mazo.barajado(azar), new EvaluadorFiguras(), reloj);
            List<Jugador> jugadores = new ArrayList<>();
            for (int i = 0; i < cantidad; i++) {
                jugadores.add(jugador("J" + i, 1000));
                mesa.ingresar(jugadores.get(i));
            }
            EstrategiaBot estrategia = new EstrategiaBot(azar);
            for (int jugada = 0; jugada < 2000 && mesa.getEstado() == EstadoMesa.INICIADA; jugada++) {
                List<Participacion> pendientes = mesa.getManoActual().getPendientes();
                Jugador turno = pendientes.get(azar.nextInt(pendientes.size())).getJugador();
                if (azar.nextInt(60) == 0) {
                    mesa.retirar(turno, null);
                } else {
                    estrategia.decidir(mesa, turno);
                }
                boolean pozoEnJuego = mesa.getEstado() == EstadoMesa.INICIADA && !mesa.getManoActual().estaTerminada();
                long total = jugadores.stream().mapToLong(Jugador::getSaldo).sum() + mesa.getRecaudado()
                        + mesa.getAcumulado() + (pozoEnJuego ? mesa.getManoActual().getPozo() : 0);
                assertThat(total).as("semilla %d, jugada %d", semilla, jugada).isEqualTo(1000L * cantidad);
            }
        }
    }

    private static class RelojDePrueba extends Clock {
        private Instant ahora = Instant.EPOCH;

        void adelantar() { adelantar(Mesa.TIEMPO_POR_DECISION); }
        void adelantar(Duration tiempo) { ahora = ahora.plus(tiempo); }

        @Override public Instant instant() { return ahora; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
    }
}
