package uy.poker.servicios;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.Mesa;
import uy.poker.dominio.PokerException;
import uy.poker.dominio.Usuario;
import uy.poker.dominio.figura.Figura;
import uy.poker.observador.Observable;
import uy.poker.observador.Observador;

/**
 * Único punto de entrada a la lógica. Observa todas las mesas y reenvía sus avisos.
 * Las operaciones del juego son synchronized: dos jugadas simultáneas se procesan de a una.
 */
@Service
public class Fachada extends Observable implements Observador {

    private static final long SALDO_PARA_PEDIR_FICHAS = 1000;
    private static final long FICHAS_DE_REGALO = 2000;

    private final ServicioUsuarios usuarios;
    private final ServicioMesas mesas;

    Fachada(ServicioUsuarios usuarios, ServicioMesas mesas) {
        this.usuarios = usuarios;
        this.mesas = mesas;
    }

    @Override
    public void actualizar(Observable origen, Object evento) {
        avisar(evento);
    }

    // ---------- Acceso ----------

    public void agregarUsuario(Usuario usuario) { usuarios.agregar(usuario); }

    public Sesion ingresar(String cedula, String password, Class<? extends Usuario> rol) throws PokerException {
        return usuarios.ingresar(cedula, password, rol);
    }

    public Sesion buscarSesion(String token) { return usuarios.buscarSesion(token); }

    /** Salir de la aplicación también es dejar la mesa. */
    public synchronized void salir(Sesion sesion) {
        usuarios.salir(sesion);
        if (sesion.getUsuario() instanceof Jugador jugador && jugador.getMesa() != null) {
            jugador.getMesa().retirar(jugador, null);
        }
    }

    // ---------- Mesas ----------

    public synchronized Mesa crearMesa(int jugadores, long apuestaBase, int comision) throws PokerException {
        Mesa mesa = mesas.crear(jugadores, apuestaBase, comision, this);
        avisar(mesa.getNumero());
        return mesa;
    }

    public synchronized void crearPractica(Jugador jugador, int rivales) throws PokerException {
        mesas.crearPractica(jugador, rivales, this);
    }

    public synchronized void ingresarAMesa(Jugador jugador, int numero) throws PokerException {
        mesas.buscar(numero).ingresar(jugador);
    }

    public synchronized void abandonarMesa(Jugador jugador) throws PokerException {
        mesaDe(jugador).retirar(jugador, null);
    }

    public synchronized void pedirFichas(Jugador jugador) throws PokerException {
        if (!puedePedirFichas(jugador)) {
            throw new PokerException("Podés pedir fichas fuera de la mesa, cuando tengas menos de $ " + SALDO_PARA_PEDIR_FICHAS);
        }
        jugador.cobrar(FICHAS_DE_REGALO);
    }

    public boolean puedePedirFichas(Jugador jugador) {
        return jugador.getMesa() == null && jugador.getSaldo() < SALDO_PARA_PEDIR_FICHAS;
    }

    // ---------- Jugadas ----------

    public synchronized void pasar(Jugador jugador) throws PokerException {
        mesaDe(jugador).pasar(jugador);
    }

    public synchronized void apostar(Jugador jugador, long monto) throws PokerException {
        mesaDe(jugador).apostar(jugador, monto);
    }

    public synchronized void pagarApuesta(Jugador jugador) throws PokerException {
        mesaDe(jugador).pagarApuesta(jugador);
    }

    public synchronized void cambiarCartas(Jugador jugador, Set<Integer> posiciones) throws PokerException {
        mesaDe(jugador).cambiarCartas(jugador, posiciones);
    }

    public synchronized void continuar(Jugador jugador) throws PokerException {
        mesaDe(jugador).continuar(jugador);
    }

    @Scheduled(fixedDelayString = "${poker.tic-ms}")
    public synchronized void tic() {
        mesas.tic();
    }

    private Mesa mesaDe(Jugador jugador) throws PokerException {
        if (jugador.getMesa() == null) {
            throw new PokerException("No estás en ninguna mesa");
        }
        return jugador.getMesa();
    }

    // ---------- Consultas ----------

    /** Ejecuta una consulta sin que el juego avance en el medio. */
    public synchronized <T> T consultar(Supplier<T> consulta) {
        return consulta.get();
    }

    public List<Mesa> getMesas() { return mesas.listar(); }
    public List<Figura> getFiguras() { return mesas.listarFiguras(); }
}
