package com.medilabo.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

// Démarre le gateway sans vrai serveur, avec un identifiant et un mot de passe inventés pour le test
@SpringBootTest(properties = {"spring.security.user.name=medecin", "spring.security.user.password=secret"})
@AutoConfigureWebTestClient
class SecurityConfigTest {
    // Envoie de fausses requêtes au gateway et vérifie les réponses.
    // MockMvc teste seulement Spring MVC,
    // et le gateway utilise Spring WebFlux (réactif). WebTestClient est l'équivalent pour WebFlux.
    @Autowired
    private WebTestClient client;

    // exchange = envoie la requête. Unauthorized = 401
    @Test
    void request_withoutPassword() {
        client.get().uri("/inconnu")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void request_wrongPassword() {
        client.get().uri("/inconnu")
                .headers(headers -> headers.setBasicAuth("medecin", "faux"))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    // Bon mot de passe : la sécurité laisse passer la requête.
    // On reçoit 404 car l'adresse /inconnu n'existe pas, mais pas 401 : on a donc bien passé la sécurité.
    // POST et pas GET : si on efface la ligne csrf.disable() de SecurityConfig, un POST est refusé (403), pas un GET.
    @Test
    void request_validPassword() {
        client.post().uri("/inconnu")
                .headers(headers -> headers.setBasicAuth("medecin", "secret"))
                .exchange()
                .expectStatus().isNotFound();
    }
}
