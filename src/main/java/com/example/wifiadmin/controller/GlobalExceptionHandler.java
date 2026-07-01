package com.example.wifiadmin.controller;

import com.example.wifiadmin.dto.ErrorBody;
import com.example.wifiadmin.exception.WifiPlatformException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(WifiPlatformException.class)
    public ResponseEntity<ErrorBody> handleWifiPlatformException(WifiPlatformException e) {
        log.error("WiFi Platform Exception - Code: {}, Message: {}", e.getCode(), e.getMessage());
        
        ErrorBody errorBody = ErrorBody.builder()
                .code(e.getCode())
                .message(e.getMessage())
                .build();
        
        return ResponseEntity
                .status(e.getHttpStatus())
                .body(errorBody);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        
        log.warn("Validation error: {}", message);
        
        ErrorBody errorBody = ErrorBody.builder()
                .code("VALIDATION_ERROR")
                .message(message)
                .build();
        
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorBody);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleGenericException(Exception e) {
        log.error("Unexpected error", e);
        
        ErrorBody errorBody = ErrorBody.builder()
                .code("INTERNAL_ERROR")
                .message("Neočekivana greška na serveru")
                .build();
        
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorBody);
    }
}
