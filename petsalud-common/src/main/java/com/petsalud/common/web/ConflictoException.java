package com.petsalud.common.web;

/** Se lanza cuando la operacion choca con el estado actual, por ejemplo un horario ya tomado (409). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
