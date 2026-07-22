package com.tenderai.tenderai_backend.services;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
public class ExtractionIaService {

    //private final WebClient webClient;

   /*

    @CircuitBreaker(name = "fastapiExtraction", fallbackMethod = "extractionIndisponible")
    @Retry(name = "fastapiExtraction")
    @TimeLimiter(name = "fastapiExtraction")
    public CompletableFuture<ExtractionResponse> extraireExigences(Long appelOffresId) {
        return webClient.post()
                .uri("/extract/{id}", appelOffresId)
                .retrieve()
                .bodyToMono(ExtractionResponse.class)
                .toFuture();
    }

    private CompletableFuture<ExtractionResponse> extractionIndisponible(Long appelOffresId, Throwable t) {
        // appelé automatiquement si le circuit est ouvert ou si tous les retries échouent
        // ex: repasser le statut de l'AO à TEL, logger l'erreur, notifier l'utilisateur
        throw new ServiceIndisponibleException("Le service d'extraction IA est indisponible pour le moment");
    }*/
}