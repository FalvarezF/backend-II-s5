package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.exception.MascotaDuplicadaException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = MascotaController.class)
public class MascotaExceptionHandler {

    @ExceptionHandler(MascotaDuplicadaException.class)
    public ResponseEntity<ProblemDetail> manejarMascotaDuplicada(
            MascotaDuplicadaException excepcion,
            HttpServletRequest request
    ) {
        return crearProblema(
                HttpStatus.CONFLICT,
                "Mascota duplicada",
                excepcion.getMessage(),
                request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> manejarConflictoDeIntegridad(
            DataIntegrityViolationException excepcion,
            HttpServletRequest request
    ) {
        return crearProblema(
                HttpStatus.CONFLICT,
                "Conflicto de datos",
                "El registro entra en conflicto con datos ya existentes.",
                request
        );
    }

    private ResponseEntity<ProblemDetail> crearProblema(
            HttpStatus status,
            String titulo,
            String detalle,
            HttpServletRequest request
    ) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalle);
        problema.setTitle(titulo);
        problema.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(status).body(problema);
    }
}
