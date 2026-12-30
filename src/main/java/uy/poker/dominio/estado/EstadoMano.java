package uy.poker.dominio.estado;

import java.util.Set;
import uy.poker.dominio.Mano;
import uy.poker.dominio.Participacion;
import uy.poker.dominio.PokerException;

/** Por defecto ninguna jugada es válida: cada estado redefine solamente las que permite. */
public abstract class EstadoMano {

    private final String nombre;

    protected EstadoMano(String nombre) {
        this.nombre = nombre;
    }

    public void pasar(Mano mano, Participacion quien) throws PokerException {
        throw new PokerException("No es posible pasar en este momento");
    }

    public void apostar(Mano mano, Participacion quien, long monto) throws PokerException {
        throw new PokerException("No es posible realizar una apuesta en este momento");
    }

    public void pagar(Mano mano, Participacion quien) throws PokerException {
        throw new PokerException("No es posible pagar una apuesta en este momento");
    }

    public void cambiarCartas(Mano mano, Participacion quien, Set<Integer> posiciones) throws PokerException {
        throw new PokerException("No es posible pedir cartas en este momento");
    }

    public void continuar(Participacion quien) throws PokerException {
        throw new PokerException("La mano todavía no terminó");
    }

    /** @return true si la mano no puede avanzar hasta que este jugador decida */
    public abstract boolean espera(Participacion quien);

    /** Se llama cuando ya no falta decidir a nadie. */
    public abstract EstadoMano siguiente(Mano mano);

    /** Jugada que se hace por quien dejó vencer el tiempo. */
    public abstract void jugarPorDefecto(Mano mano, Participacion quien) throws PokerException;

    public String getNombre() { return nombre; }
}
