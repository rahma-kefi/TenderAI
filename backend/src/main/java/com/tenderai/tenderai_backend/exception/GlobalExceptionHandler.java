package com.tenderai.tenderai_backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

    /** Capture toutes les exceptions non gérées et les log pour le débogage. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> gererException(Exception ex) {
        log.error("[GlobalExceptionHandler] Exception non geree : {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(corps("Erreur interne : " + ex.getMessage()));
    }

    private Map<String, Object> corps(String message) {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", message
        );
    }
}
