package uy.poker.web;

import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import uy.poker.dominio.PokerException;

@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler
    ResponseEntity<Map<String, String>> regla(PokerException e) {
        return responder(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> sesion(SesionInvalidaException e) {
        return responder(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<Map<String, String>> datos(Exception e) {
        return responder(HttpStatus.BAD_REQUEST, "Los datos enviados no son válidos");
    }

    /** El navegador cerró la conexión de avisos: no hay a quién responderle. */
    @ExceptionHandler
    void conexionCerrada(IOException e) { }

    private ResponseEntity<Map<String, String>> responder(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).contentType(MediaType.APPLICATION_JSON).body(Map.of("mensaje", mensaje));
    }
}
