package uy.poker.dominio;

public class Jugador extends Usuario {

    private long saldo;
    private Mesa mesa;
    private String aviso;

    public Jugador(String cedula, String nombre, String hashPassword, long saldo) {
        super(cedula, nombre, hashPassword);
        this.saldo = saldo;
    }

    public void pagar(long monto) {
        if (monto > saldo) {
            throw new IllegalStateException("El saldo de un jugador no puede quedar negativo");
        }
        saldo -= monto;
    }

    public void cobrar(long monto) {
        saldo += monto;
    }

    void entrarA(Mesa nueva) {
        mesa = nueva;
        aviso = null;
    }

    /** @param motivo lo que se le cuenta al volver a la lista de mesas, o null si salió porque quiso */
    void salirDeLaMesa(String motivo) {
        mesa = null;
        aviso = motivo;
    }

    public boolean esBot() { return false; }

    public long getSaldo() { return saldo; }
    public Mesa getMesa() { return mesa; }
    public String getAviso() { return aviso; }
}
