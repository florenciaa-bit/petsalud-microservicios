package com.petsalud.common.web;

/** Se lanza cuando el recurso solicitado no existe (404). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
