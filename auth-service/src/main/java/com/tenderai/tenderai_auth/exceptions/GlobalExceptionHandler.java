package com.tenderai.tenderai_auth.exceptions;

import com.tenderai.tenderai_auth.exceptions.InvalidCredentialsException;
import com.tenderai.tenderai_auth.exceptions.KeycloakAdminException;
import com.tenderai.tenderai_auth.exceptions.KeycloakUnavailableException;
import com.tenderai.tenderai_auth.exceptions.UtilisateurDejaExistantException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("erreur", "Identifiants invalides"));
    }

    @ExceptionHandler(KeycloakAdminException.class)
    public ResponseEntity<Map<String, String>> handleKeycloakAdmin(KeycloakAdminException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("erreur", ex.getMessage()));
    }

    @ExceptionHandler(UtilisateurDejaExistantException.class)
    public ResponseEntity<Map<String, String>> handleDejaExistant(UtilisateurDejaExistantException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("erreur", ex.getMessage()));
    }

    @ExceptionHandler(KeycloakUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleKeycloakUnavailable(KeycloakUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("erreur", "Le service d'authentification est momentanement indisponible"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }
}
