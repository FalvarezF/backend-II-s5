package com.petsalud.backendpetsalud.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Errores de los controladores que no tienen manejador propio (Cita y Mascota sí lo tienen).
 * Responde RFC 7807 (ProblemDetail), igual que CitaExceptionHandler.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail argumentoInvalido(IllegalArgumentException ex) {
        String mensaje = ex.getMessage() == null ? "Solicitud inválida" : ex.getMessage();
        HttpStatus status = mensaje.toLowerCase().contains("encontrad")
                ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, mensaje);
        problema.setTitle(status == HttpStatus.NOT_FOUND ? "Recurso no encontrado" : "Solicitud inválida");
        return problema;
    }

    // Email o contraseña incorrectos en POST /api/auth/login.
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail credencialesInvalidas(AuthenticationException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Email o contraseña incorrectos");
        problema.setTitle("Credenciales inválidas");
        return problema;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflicto(DataIntegrityViolationException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "No se puede completar la operación: el recurso tiene datos asociados o está duplicado");
        problema.setTitle("Conflicto de datos");
        return problema;
    }
}
