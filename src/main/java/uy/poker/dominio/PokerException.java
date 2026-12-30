package uy.poker.dominio;

/** Jugada u operación que las reglas no permiten. El mensaje se muestra tal cual al usuario. */
public class PokerException extends Exception {

    public PokerException(String mensaje) {
        super(mensaje);
    }
}
