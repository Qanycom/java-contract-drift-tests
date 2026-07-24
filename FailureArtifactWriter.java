package com.qanycom.contractdrift.api;

import com.qanycom.contractdrift.service.UnknownCatalogValueException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(UnknownCatalogValueException.class)
    ResponseEntity<ApiError> handleUnknownCatalogValue(UnknownCatalogValueException exception) {
        return ResponseEntity.badRequest().body(new ApiError(
                "UNKNOWN_CATALOG_VALUE",
                exception.getMessage(),
                Instant.now()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Request validation failed");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                "VALIDATION_ERROR",
                message,
                Instant.now()
        ));
    }
}
