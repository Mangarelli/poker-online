package uy.poker.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import uy.poker.dominio.Administrador;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.PokerException;
import uy.poker.servicios.Fachada;
import uy.poker.servicios.Sesion;

@RestController
@RequestMapping("/api")
public class ControladorSesion {

    record Credenciales(String cedula, String password) { }
    record Ingreso(String token) { }

    private final Fachada fachada;
    private final Avisos avisos;

    public ControladorSesion(Fachada fachada, Avisos avisos) {
        this.fachada = fachada;
        this.avisos = avisos;
    }

    @PostMapping("/ingreso/jugador")
    Ingreso ingresarJugador(@RequestBody Credenciales datos) throws PokerException {
        return new Ingreso(fachada.ingresar(datos.cedula(), datos.password(), Jugador.class).getToken());
    }

    @PostMapping("/ingreso/administrador")
    Ingreso ingresarAdministrador(@RequestBody Credenciales datos) throws PokerException {
        return new Ingreso(fachada.ingresar(datos.cedula(), datos.password(), Administrador.class).getToken());
    }

    @PostMapping("/sesion/salir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void salir(@RequestAttribute Sesion sesion) {
        fachada.salir(sesion);
    }

    @GetMapping(path = "/sesion/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter eventos(@RequestAttribute Sesion sesion) {
        return avisos.conectar(sesion);
    }
}
