package uy.poker.dominio;

public abstract class Usuario {

    private final String cedula;
    private final String nombre;
    private final String hashPassword;

    protected Usuario(String cedula, String nombre, String hashPassword) {
        this.cedula = cedula;
        this.nombre = nombre;
        this.hashPassword = hashPassword;
    }

    public String getCedula() { return cedula; }
    public String getNombre() { return nombre; }
    public String getHashPassword() { return hashPassword; }
}
