package com.finguard.api.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        return ResponseEntity.badRequest().body(
                Map.of(
                        "error", "Validation failed",
                        "timestamp", Instant.now().toString()
                )
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflict(
            DataIntegrityViolationException ex
    ) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                Map.of(
                        "error", "Database constraint violation"
                )
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(
            ResponseStatusException ex
    ) {

        return ResponseEntity.status(ex.getStatusCode()).body(
                Map.of(
                        "error",
                        ex.getReason() == null
                                ? "Request failed"
                                : ex.getReason()
                )
        );
    }
}