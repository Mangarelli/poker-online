package uy.poker.servicios;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Service;
import uy.poker.dominio.Bot;
import uy.poker.dominio.EstadoMesa;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.Mazo;
import uy.poker.dominio.Mesa;
import uy.poker.dominio.PokerException;
import uy.poker.dominio.figura.EvaluadorFiguras;
import uy.poker.dominio.figura.Figura;
import uy.poker.observador.Observador;

@Service
class ServicioMesas {

    private static final List<String> NOMBRES_BOTS = List.of("Carpincho", "Ñandú", "Tero", "Mulita");
    private static final long LUZ_PRACTICA = 50;
    private static final int COMISION_PRACTICA = 5;
    private static final long SALDO_BOT = 2000;

    private final List<Mesa> mesas = new ArrayList<>();
    private final EvaluadorFiguras evaluador = new EvaluadorFiguras();
    private final Random azar;
    private final Clock reloj;

    ServicioMesas(Random azar, Clock reloj) {
        this.azar = azar;
        this.reloj = reloj;
    }

    Mesa crear(int jugadores, long apuestaBase, int comision, Observador observador) throws PokerException {
        Mesa mesa = new Mesa(mesas.size() + 1, jugadores, apuestaBase, comision,
                () -> Mazo.barajado(azar), evaluador, reloj);
        mesa.agregarObservador(observador);
        mesas.add(mesa);
        return mesa;
    }

    /** Mesa contra rivales automáticos, que empieza en el momento. */
    void crearPractica(Jugador jugador, int rivales, Observador observador) throws PokerException {
        if (rivales < 1 || rivales > NOMBRES_BOTS.size()) {
            throw new PokerException("Cantidad de rivales no válida");
        }
        if (jugador.getMesa() != null) {
            throw new PokerException("Ya estás en una mesa");
        }
        if (jugador.getSaldo() < LUZ_PRACTICA * 10) {
            throw new PokerException("Saldo insuficiente");
        }
        Mesa mesa = crear(rivales + 1, LUZ_PRACTICA, COMISION_PRACTICA, observador);
        mesa.ingresar(jugador);
        for (int i = 0; i < rivales; i++) {
            mesa.ingresar(new Bot(NOMBRES_BOTS.get(i), SALDO_BOT, azar));
        }
    }

    Mesa buscar(int numero) throws PokerException {
        return mesas.stream().filter(m -> m.getNumero() == numero).findFirst()
                .orElseThrow(() -> new PokerException("La mesa no existe"));
    }

    void tic() {
        List.copyOf(mesas).stream().filter(m -> m.getEstado() == EstadoMesa.INICIADA).forEach(Mesa::tic);
    }

    List<Mesa> listar() { return Collections.unmodifiableList(mesas); }
    List<Figura> listarFiguras() { return evaluador.getFiguras(); }
}
