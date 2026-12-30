package uy.poker.web;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import uy.poker.observador.Observable;
import uy.poker.observador.Observador;
import uy.poker.servicios.Fachada;
import uy.poker.servicios.Sesion;

/**
 * Avisa a las pantallas abiertas qué mesa cambió (Server-Sent Events); cada una vuelve a pedir lo que muestra.
 * Los envíos van en un hilo aparte para que una conexión lenta no detenga el juego.
 */
@Component
public class Avisos implements Observador {

    private static final long SIN_VENCIMIENTO = 0L;

    private final Fachada fachada;
    private final Map<SseEmitter, Sesion> conexiones = new ConcurrentHashMap<>();
    private final ExecutorService envios = Executors.newSingleThreadExecutor();

    public Avisos(Fachada fachada) {
        this.fachada = fachada;
        fachada.agregarObservador(this);
    }

    public SseEmitter conectar(Sesion sesion) {
        SseEmitter conexion = new SseEmitter(SIN_VENCIMIENTO);
        conexiones.put(conexion, sesion);
        sesion.conectar();
        conexion.onCompletion(() -> quitar(conexion));
        conexion.onError(e -> quitar(conexion));
        enviar(conexion, "conectado", "");
        return conexion;
    }

    private void quitar(SseEmitter conexion) {
        Sesion sesion = conexiones.remove(conexion);
        if (sesion != null) {
            sesion.desconectar();
        }
    }

    @Override
    public void actualizar(Observable origen, Object numeroMesa) {
        enviarATodos("cambio", numeroMesa);
    }

    /** Además de mantener viva la conexión, permite descubrir las pantallas que se cerraron. */
    @Scheduled(fixedDelay = 3000)
    void latido() {
        enviarATodos("latido", "");
    }

    private void enviarATodos(String evento, Object dato) {
        envios.execute(() -> conexiones.keySet().forEach(c -> enviar(c, evento, dato)));
    }

    private void enviar(SseEmitter conexion, String evento, Object dato) {
        Sesion sesion = conexiones.get(conexion);
        try {
            if (sesion == null || fachada.buscarSesion(sesion.getToken()) == null) {
                conexion.complete();
            } else {
                conexion.send(SseEmitter.event().name(evento).data(dato));
            }
        } catch (IOException | IllegalStateException e) {
            quitar(conexion);
        }
    }

    @PreDestroy
    void cerrar() {
        envios.shutdownNow();
        conexiones.keySet().forEach(SseEmitter::complete);
    }
}
