package com.tenderai.tenderai_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${tenderai.ia-service.url:http://localhost:8080/ia}")
    private String iaServiceUrl;

    @Value("${tenderai.auth-service.url:http://localhost:8081}")
    private String authServiceUrl;

    // Bean WebClient pour communiquer avec le service IA Python (flux réactif)
    @Bean
    public WebClient iaWebClient() {
        return WebClient.builder()
                .baseUrl(iaServiceUrl)
                .build();
    }

    // Bean RestClient pour communiquer avec auth-service (appels bloquants simples)
    @Bean
    public RestClient authServiceRestClient() {
        return RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();
    }
}
