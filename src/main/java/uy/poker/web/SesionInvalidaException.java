package uy.poker.web;

public class SesionInvalidaException extends RuntimeException {

    public SesionInvalidaException() {
        super("Tu sesión terminó. Ingresá de nuevo");
    }
}
