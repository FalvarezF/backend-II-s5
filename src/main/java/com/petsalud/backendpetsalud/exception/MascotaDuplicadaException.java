package com.petsalud.backendpetsalud.exception;

public class MascotaDuplicadaException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public MascotaDuplicadaException(String message) {
        super(message);
    }
}
