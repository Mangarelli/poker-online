package uy.poker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "poker.tic-ms=3600000")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ApiTest {

    @Autowired
    private MockMvc mvc;

    private ResultActions ingresar(String rol, String cedula, String password) throws Exception {
        return mvc.perform(post("/api/ingreso/" + rol).contentType(MediaType.APPLICATION_JSON)
                .content("{\"cedula\":\"" + cedula + "\",\"password\":\"" + password + "\"}"));
    }

    private String token(String rol, String cedula) throws Exception {
        return JsonPath.read(ingresar(rol, cedula, cedula).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions ver(String token, String ruta) throws Exception {
        return mvc.perform(get("/api" + ruta).header("Authorization", "Bearer " + token));
    }

    private ResultActions hacer(String token, String ruta, String json) throws Exception {
        return mvc.perform(post("/api" + ruta).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void cadaRolSoloAccedeALoSuyo() throws Exception {
        mvc.perform(get("/api/jugador/estado")).andExpect(status().isUnauthorized());
        String jugador = token("jugador", "1");
        ver(jugador, "/jugador/estado").andExpect(status().isOk()).andExpect(jsonPath("$.saldo").value(1000));
        ver(jugador, "/admin/mesas").andExpect(status().isUnauthorized());
        ingresar("administrador", "1", "1").andExpect(status().isConflict());
        ingresar("jugador", "1", "mala").andExpect(jsonPath("$.mensaje").value("Credenciales incorrectas"));
    }

    @Test
    void unUsuarioConectadoNoPuedeIngresarDosVeces() throws Exception {
        String anterior = token("jugador", "1");
        String actual = token("jugador", "1"); // la anterior no tenía ninguna pantalla abierta
        ver(anterior, "/jugador/estado").andExpect(status().isUnauthorized());
        ver(actual, "/sesion/eventos").andExpect(status().isOk());
        ingresar("jugador", "1", "1").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Acceso denegado. El usuario ya está logueado"));
        hacer(actual, "/sesion/salir", "").andExpect(status().isNoContent());
        ingresar("jugador", "1", "1").andExpect(status().isOk());
    }

    @Test
    void lasCartasAjenasNoSalenDelServidorHastaMostrarlas() throws Exception {
        String ana = token("jugador", "1");
        String bruno = token("jugador", "2");
        hacer(ana, "/jugador/mesas/1/ingresar", "").andExpect(status().isNoContent());
        hacer(bruno, "/jugador/mesas/1/ingresar", "").andExpect(status().isNoContent());
        ver(ana, "/jugador/estado")
                .andExpect(jsonPath("$.partida.mano.yo.cartas", everyItem(notNullValue())))
                .andExpect(jsonPath("$.partida.mano.rivales[0].cartas", everyItem(nullValue())))
                .andExpect(jsonPath("$.partida.mano.rivales[0].figura").value(nullValue()));
        hacer(ana, "/jugador/apostar", "{\"monto\":100}").andExpect(status().isNoContent());
        hacer(bruno, "/jugador/pagar", "").andExpect(status().isNoContent());
        hacer(ana, "/jugador/cartas", "{\"posiciones\":[0,1]}").andExpect(status().isNoContent());
        ver(ana, "/jugador/estado")
                .andExpect(jsonPath("$.partida.mano.yo.cartas[0]").value(nullValue()))
                .andExpect(jsonPath("$.partida.mano.yo.cartas[2]").value(notNullValue()))
                .andExpect(jsonPath("$.partida.mano.yo.situacion").value("Pidió 2"));
        hacer(bruno, "/jugador/cartas", "{\"posiciones\":[]}").andExpect(status().isNoContent());
        ver(ana, "/jugador/estado")
                .andExpect(jsonPath("$.partida.mano.estado").value("Terminada"))
                .andExpect(jsonPath("$.partida.mano.premio").value(285))
                .andExpect(jsonPath("$.partida.mano.rivales[0].cartas", everyItem(notNullValue())));
    }

    @Test
    void siNadiePagaElGanadorNoMuestraSusCartas() throws Exception {
        String ana = token("jugador", "1");
        String bruno = token("jugador", "2");
        hacer(ana, "/jugador/mesas/1/ingresar", "");
        hacer(bruno, "/jugador/mesas/1/ingresar", "");
        hacer(ana, "/jugador/apostar", "{\"monto\":100}");
        hacer(bruno, "/jugador/pasar", "").andExpect(status().isNoContent());
        ver(bruno, "/jugador/estado")
                .andExpect(jsonPath("$.partida.mano.rivales[0].ganador").value(true))
                .andExpect(jsonPath("$.partida.mano.rivales[0].cartas", everyItem(nullValue())));
    }

    @Test
    void elAdministradorCreaMesasYVeElHistorial() throws Exception {
        String admin = token("administrador", "100");
        hacer(admin, "/admin/mesas", "{\"jugadores\":2,\"apuestaBase\":10,\"comision\":10}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value(4));
        hacer(admin, "/admin/mesas", "{\"jugadores\":9,\"apuestaBase\":10,\"comision\":10}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.mensaje").value("Cantidad de jugadores no válida"));
        hacer(admin, "/admin/mesas", "{\"jugadores\":\"x\"}").andExpect(status().isBadRequest());
        String ana = token("jugador", "1");
        String bruno = token("jugador", "2");
        hacer(ana, "/jugador/mesas/4/ingresar", "");
        hacer(bruno, "/jugador/mesas/4/ingresar", "");
        hacer(ana, "/jugador/apostar", "{\"monto\":40}");
        hacer(bruno, "/jugador/pasar", "");
        ver(admin, "/admin/mesas").andExpect(jsonPath("$.recaudado").value(6)).andExpect(jsonPath("$.mesas", hasSize(4)));
        ver(admin, "/admin/mesas/4/manos").andExpect(jsonPath("$[0].ganador").value("Ana"))
                .andExpect(jsonPath("$[0].apostado").value(60));
    }

    @Test
    void sePuedePracticarContraBotsYPedirFichas() throws Exception {
        String julia = token("jugador", "0");
        hacer(julia, "/jugador/practica", "{\"rivales\":2}").andExpect(jsonPath("$.mensaje").value("Saldo insuficiente"));
        hacer(julia, "/jugador/fichas", "").andExpect(status().isNoContent());
        hacer(julia, "/jugador/practica", "{\"rivales\":2}").andExpect(status().isNoContent());
        ver(julia, "/jugador/estado").andExpect(jsonPath("$.partida.mano.rivales", hasSize(2)))
                .andExpect(jsonPath("$.saldo").value(1950));
        hacer(julia, "/jugador/fichas", "").andExpect(status().isConflict());
        hacer(julia, "/sesion/salir", "").andExpect(status().isNoContent());
        String otraVez = token("jugador", "0");
        assertThat(ver(otraVez, "/jugador/estado").andReturn().getResponse().getContentAsString()).contains("\"partida\":null");
    }
}
