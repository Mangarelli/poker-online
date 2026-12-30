package uy.poker.web;

import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uy.poker.dominio.EstadoMesa;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.PokerException;
import uy.poker.servicios.Fachada;
import uy.poker.web.dto.FiguraDto;
import uy.poker.web.dto.MesaDto;
import uy.poker.web.dto.PartidaDto;

@RestController
@RequestMapping("/api/jugador")
@ResponseStatus(HttpStatus.NO_CONTENT)
public class ControladorJugador {

    /** @param partida null si no está en una mesa */
    record Estado(String nombre, long saldo, String aviso, boolean puedePedirFichas, List<MesaDto> mesas, PartidaDto partida) { }
    record Practica(int rivales) { }
    record Apuesta(long monto) { }
    record Descarte(Set<Integer> posiciones) { }

    private final Fachada fachada;

    public ControladorJugador(Fachada fachada) {
        this.fachada = fachada;
    }

    @GetMapping("/estado")
    @ResponseStatus(HttpStatus.OK)
    Estado estado(@RequestAttribute("usuario") Jugador jugador) {
        return fachada.consultar(() -> new Estado(jugador.getNombre(), jugador.getSaldo(), jugador.getAviso(),
                fachada.puedePedirFichas(jugador),
                fachada.getMesas().stream().filter(m -> m.getEstado() == EstadoMesa.ABIERTA).map(MesaDto::de).toList(),
                jugador.getMesa() == null ? null : PartidaDto.de(jugador.getMesa(), jugador)));
    }

    @GetMapping("/figuras")
    @ResponseStatus(HttpStatus.OK)
    List<FiguraDto> figuras() {
        return fachada.getFiguras().stream().map(FiguraDto::de).toList();
    }

    @PostMapping("/mesas/{numero}/ingresar")
    void ingresarAMesa(@RequestAttribute("usuario") Jugador jugador, @PathVariable int numero) throws PokerException {
        fachada.ingresarAMesa(jugador, numero);
    }

    @PostMapping("/practica")
    void practicar(@RequestAttribute("usuario") Jugador jugador, @RequestBody Practica datos) throws PokerException {
        fachada.crearPractica(jugador, datos.rivales());
    }

    @PostMapping("/fichas")
    void pedirFichas(@RequestAttribute("usuario") Jugador jugador) throws PokerException {
        fachada.pedirFichas(jugador);
    }

    @PostMapping("/pasar")
    void pasar(@RequestAttribute("usuario") Jugador jugador) throws PokerException {
        fachada.pasar(jugador);
    }

    @PostMapping("/apostar")
    void apostar(@RequestAttribute("usuario") Jugador jugador, @RequestBody Apuesta datos) throws PokerException {
        fachada.apostar(jugador, datos.monto());
    }

    @PostMapping("/pagar")
    void pagar(@RequestAttribute("usuario") Jugador jugador) throws PokerException {
        fachada.pagarApuesta(jugador);
    }

    @PostMapping("/cartas")
    void cambiarCartas(@RequestAttribute("usuario") Jugador jugador, @RequestBody Descarte datos) throws PokerException {
        fachada.cambiarCartas(jugador, datos.posiciones() == null ? Set.of() : datos.posiciones());
    }

    @PostMapping("/continuar")
    void continuar(@RequestAttribute("usuario") Jugador jugador) throws PokerException {
        fachada.continuar(jugador);
    }

    @PostMapping("/abandonar")
    void abandonar(@RequestAttribute("usuario") Jugador jugador) throws PokerException {
        fachada.abandonarMesa(jugador);
    }
}
