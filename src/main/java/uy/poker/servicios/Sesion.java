package uy.poker.servicios;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import uy.poker.dominio.Usuario;

/** Ingreso de un usuario. Cada pestaña guarda su token, así se pueden usar varios usuarios en un mismo navegador. */
public class Sesion {

    private final String token = UUID.randomUUID().toString();
    private final Usuario usuario;
    private final AtomicInteger conexiones = new AtomicInteger();

    Sesion(Usuario usuario) {
        this.usuario = usuario;
    }

    public void conectar() { conexiones.incrementAndGet(); }
    public void desconectar() { conexiones.decrementAndGet(); }

    /** @return true si hay alguna pantalla abierta con esta sesión */
    public boolean estaConectada() { return conexiones.get() > 0; }

    public String getToken() { return token; }
    public Usuario getUsuario() { return usuario; }
}
