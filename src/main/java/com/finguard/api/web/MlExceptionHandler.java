package com.finguard.api.web;

import com.finguard.api.client.MlServiceException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class MlExceptionHandler {

    @ExceptionHandler(MlServiceException.class)
    public ResponseEntity<Map<String, String>> handleMlServiceException(
            MlServiceException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "ML_SERVICE_UNAVAILABLE",
                        "message", ex.getMessage()
                ));
    }
}