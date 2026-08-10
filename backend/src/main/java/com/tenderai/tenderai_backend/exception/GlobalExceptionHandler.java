package com.tenderai.tenderai_backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;


//Centralise en un seul endroit la conversion de toutes les exceptions métier de
//l'application en réponses HTTP uniformes, évitant de dupliquer cette logique dans chaque contrôleur.

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> gererIllegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(corps(ex.getMessage()));
    }

    @ExceptionHandler(ServiceIndisponibleException.class)
    public ResponseEntity<Map<String, Object>> gererServiceIndisponible(ServiceIndisponibleException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(corps(ex.getMessage()));
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<Map<String, Object>> gererIntrouvable(RessourceIntrouvableException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(corps(ex.getMessage()));
    }

    @ExceptionHandler(TransitionInvalideException.class)
    public ResponseEntity<Map<String, Object>> gererTransitionInvalide(TransitionInvalideException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corps(ex.getMessage()));
    }

    @ExceptionHandler(AccesInterditException.class)
    public ResponseEntity<Map<String, Object>> gererAccesInterdit(AccesInterditException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(corps(ex.getMessage()));
    }

    @ExceptionHandler(DemandeInscriptionDejaExistanteException.class)
    public ResponseEntity<Map<String,Object>> gererDemandeExistante(DemandeInscriptionDejaExistanteException ex){
        return  ResponseEntity.status(HttpStatus.CONFLICT).body(corps(ex.getMessage()));
    }

    private Map<String, Object> corps(String message) {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", message
        );
    }
}
