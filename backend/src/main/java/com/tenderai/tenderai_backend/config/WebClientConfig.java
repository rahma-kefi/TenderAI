package com.tenderai.tenderai_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${tenderai.ia-service.url:http://localhost:8080/ia}")
    private String iaServiceUrl;
    //Configurer l'outil qui va discuter avec le service Python IA
    @Bean
    public WebClient iaWebClient() {
        return WebClient.builder()
                .baseUrl(iaServiceUrl)  // Récupère l'URL Python depuis application.yml (http://tenderai-ai:8000)
                .build();
    }
}
