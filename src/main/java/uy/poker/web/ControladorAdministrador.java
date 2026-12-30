package uy.poker.web;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uy.poker.dominio.Administrador;
import uy.poker.dominio.Mesa;
import uy.poker.dominio.PokerException;
import uy.poker.servicios.Fachada;
import uy.poker.web.dto.ManoDto;
import uy.poker.web.dto.MesaDto;

@RestController
@RequestMapping("/api/admin")
public class ControladorAdministrador {

    record Tablero(String nombre, long recaudado, List<MesaDto> mesas) { }
    record NuevaMesa(int jugadores, long apuestaBase, int comision) { }

    private final Fachada fachada;

    public ControladorAdministrador(Fachada fachada) {
        this.fachada = fachada;
    }

    @GetMapping("/mesas")
    Tablero mesas(@RequestAttribute("usuario") Administrador administrador) {
        return fachada.consultar(() -> new Tablero(administrador.getNombre(),
                fachada.getMesas().stream().mapToLong(Mesa::getRecaudado).sum(),
                fachada.getMesas().stream().map(MesaDto::de).toList()));
    }

    @GetMapping("/mesas/{numero}/manos")
    List<ManoDto> manos(@PathVariable int numero) {
        return fachada.consultar(() -> fachada.getMesas().stream().filter(m -> m.getNumero() == numero)
                .flatMap(m -> m.getManos().stream()).map(ManoDto::de).toList());
    }

    @PostMapping("/mesas")
    @ResponseStatus(HttpStatus.CREATED)
    MesaDto crear(@RequestBody NuevaMesa datos) throws PokerException {
        return MesaDto.de(fachada.crearMesa(datos.jugadores(), datos.apuestaBase(), datos.comision()));
    }
}
