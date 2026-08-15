package com.tenderai.tenderai_backend.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Configuration
public class WebClientConfig {

    @Value("${tenderai.ia-service.url:http://localhost:8080/ia}")
    private String iaServiceUrl;

    @Value("${tenderai.auth-service.url:http://localhost:8083}")
    private String authServiceUrl;

    // Bean WebClient pour communiquer avec le service IA Python (flux réactif)
    // Timeout de 5 minutes : les appels LLM peuvent être lents (retries 429, gros PDFs)
    @Bean
    public WebClient iaWebClient() {
        HttpClient httpClient = HttpClient.create()
                // Timeout de connexion TCP : 10s max pour établir la connexion
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                // Timeout de réponse global : 5 minutes pour que le LLM réponde
                .responseTimeout(Duration.ofMinutes(5));

        return WebClient.builder()
                .baseUrl(iaServiceUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter((request, next) -> {
                    var auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                        return next.exchange(org.springframework.web.reactive.function.client.ClientRequest.from(request)
                                .headers(headers -> headers.setBearerAuth(jwt.getTokenValue()))
                                .build());
                    }
                    return next.exchange(request);
                })
                .build();
    }


    // Bean RestClient pour communiquer avec auth-service (appels bloquants simples)
    // Bean RestClient pour communiquer avec auth-service (appels bloquants simples).
    // Relaie le JWT de l'utilisateur courant (Token Relay) : auth-service protege
    // /internal/** avec .authenticated(), donc chaque appel sortant doit porter
    // le meme Authorization: Bearer <token> que la requete entrante recue par le backend.
    @Bean
    public RestClient authServiceRestClient() {
        return RestClient.builder()
                .baseUrl(authServiceUrl)
                .requestInterceptor((request, body, execution) -> {
                    var auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                        request.getHeaders().setBearerAuth(jwt.getTokenValue());
                    }
                    return execution.execute(request, body);
                })
                .build();
    }
}
