package com.lydevtech.agritech.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Cablage des appels sortants vers les systemes de l'Etat.
 *
 * <p>Spring Boot 4 etant modulaire, aucun {@code RestClient.Builder} n'est
 * auto-configure par le seul starter web MVC. Le declarer ici rend la
 * dependance explicite et donne un point unique ou brancher plus tard les
 * reglages communs a tous les appels sortants (timeouts, entetes
 * d'authentification inter-administrations, journalisation).</p>
 */
@Configuration
public class HttpClientConfiguration {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
