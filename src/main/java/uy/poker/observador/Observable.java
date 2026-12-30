package uy.poker.observador;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class Observable {

    private final List<Observador> observadores = new CopyOnWriteArrayList<>();

    public void agregarObservador(Observador observador) {
        observadores.add(observador);
    }

    public void quitarObservador(Observador observador) {
        observadores.remove(observador);
    }

    protected void avisar(Object evento) {
        observadores.forEach(o -> o.actualizar(this, evento));
    }
}
