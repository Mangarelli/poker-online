package uy.poker.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import uy.poker.dominio.Administrador;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.PokerException;
import uy.poker.servicios.Fachada;

/** Datos ficticios con los que arranca el sistema. La contraseña de cada jugador es su misma cédula. */
@Component
public class DatosPrueba implements CommandLineRunner {

    private static final String[] JUGADORES = {
        "Julia", "Ana", "Bruno", "Carla", "Diego", "Elena", "Fabián", "Gabriela", "Hugo", "Inés"};

    private final Fachada fachada;
    private final PasswordEncoder encoder;

    public DatosPrueba(Fachada fachada, PasswordEncoder encoder) {
        this.fachada = fachada;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) throws PokerException {
        fachada.agregarUsuario(new Administrador("100", "Administración 1", encoder.encode("100")));
        fachada.agregarUsuario(new Administrador("200", "Administración 2", encoder.encode("101")));
        for (int i = 0; i < JUGADORES.length; i++) {
            String cedula = String.valueOf(i);
            fachada.agregarUsuario(new Jugador(cedula, JUGADORES[i], encoder.encode(cedula), i * 1000L));
        }
        fachada.crearMesa(2, 50, 5);
        fachada.crearMesa(3, 100, 5);
        fachada.crearMesa(5, 250, 10);
    }
}
