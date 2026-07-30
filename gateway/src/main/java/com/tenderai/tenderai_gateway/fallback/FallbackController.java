package com.tenderai.tenderai_gateway.fallback;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Contrôleur de fallback appelé par le Circuit Breaker du Gateway
 * quand un service backend ou IA est indisponible.
 *
 * Retourne une réponse HTTP 503 avec un message clair pour le Frontend.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private static final Logger log = LoggerFactory.getLogger(FallbackController.class);

    /**
     * Fallback pour le Backend Spring Boot (toutes méthodes).
     * Appelé quand le circuit "backendCB" est ouvert.
     */
    @GetMapping("/backend")
    @PostMapping("/backend")
    public ResponseEntity<Map<String, String>> backendFallback() {
        log.warn("[Gateway] Circuit OUVERT : Backend indisponible, fallback activé");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "erreur", "Service temporairement indisponible",
                        "detail", "Le service de gestion des appels d'offres est momentanément indisponible. Veuillez réessayer dans quelques instants.",
                        "service", "tenderai-backend"
                ));
    }

    /**
     * Fallback pour le Service IA FastAPI (toutes méthodes).
     * Appelé quand le circuit "iaCB" est ouvert.
     */
    @GetMapping("/ia")
    @PostMapping("/ia")
    public ResponseEntity<Map<String, String>> iaFallback() {
        log.warn("[Gateway] Circuit OUVERT : Service IA indisponible, fallback activé");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "erreur", "Service IA temporairement indisponible",
                        "detail", "Le moteur d'extraction IA est momentanément indisponible. Veuillez réessayer dans quelques instants.",
                        "service", "tenderai-ia"
                ));
    }

    /**
     * Fallback pour le service d'authentification (toutes méthodes).
     * Appelé quand le circuit "authCB" est ouvert.
     */
    @GetMapping("/auth")
    @PostMapping("/auth")
    public ResponseEntity<Map<String, String>> authFallback() {
        log.warn("[Gateway] Circuit OUVERT : Service Auth indisponible, fallback activé");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "erreur", "Service d'authentification temporairement indisponible",
                        "detail", "Impossible de se connecter pour le moment. Veuillez réessayer dans quelques instants.",
                        "service", "tenderai-auth"
                ));
    }
}