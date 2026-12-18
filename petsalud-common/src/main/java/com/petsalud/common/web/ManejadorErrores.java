package com.petsalud.common.web;

import com.petsalud.common.security.MonitorSeguridad;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.format.DateTimeParseException;

/** Traduce las excepciones a respuestas JSON con mensajes genericos, sin exponer detalles internos. */
@RestControllerAdvice
public class ManejadorErrores {

    private final MonitorSeguridad monitor;

    public ManejadorErrores(MonitorSeguridad monitor) {
        this.monitor = monitor;
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorRespuesta> datosInvalidos(Exception e, HttpServletRequest request) {
        monitor.entradaRechazada(request);
        return error(HttpStatus.BAD_REQUEST, "Los datos enviados no son validos");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, DateTimeParseException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorRespuesta> formatoInvalido() {
        return error(HttpStatus.BAD_REQUEST, "El formato de la solicitud no es valido");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorRespuesta> reglaDeNegocio(IllegalArgumentException e) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> noEncontrado(RecursoNoEncontradoException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ErrorRespuesta> conflicto(ConflictoException e) {
        return error(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorRespuesta> integridad() {
        return error(HttpStatus.CONFLICT, "La operacion entra en conflicto con datos existentes");
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<ErrorRespuesta> servicioCaido(ServicioNoDisponibleException e) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }

    private ResponseEntity<ErrorRespuesta> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(new ErrorRespuesta(estado.value(), mensaje));
    }
}
