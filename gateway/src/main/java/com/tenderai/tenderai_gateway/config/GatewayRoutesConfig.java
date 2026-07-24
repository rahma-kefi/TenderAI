package com.tenderai.tenderai_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;


import static org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions.circuitBreaker;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

/**
 * Configuration des routes du Gateway TenderAI.
 *
 * Flux :  Frontend (:4200)
 *              │
 *              ▼
 *         Gateway (:8080)
 *         ├── /api/**  → Backend (:8082) via Eureka load-balancer
 *         └── /ia/**   → Service IA (:8000) directement (Python, pas Eureka)
 */
@Configuration
public class GatewayRoutesConfig {

    /**
     * Route vers le Backend Spring Boot.
     * - Load-balancé via Eureka (service-id: tenderai-backend)
     * - Circuit Breaker activé avec fallback vers /fallback/backend
     */
    @Bean
    public RouterFunction<ServerResponse> backendRoute() {
        return route("tenderai-backend")
                .route(path("/api/**"), http())
                .filter(lb("tenderai-backend"))
                .filter(circuitBreaker("backendCB", URI.create("forward:/fallback/backend")))
                .build();
    }

}