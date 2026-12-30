package ne.uam.ifa.relation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.net.URI;
import java.net.http.*;
import ne.uam.ifa.relation.sms.SmsGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** US01 de bout en bout : API, métier et PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BaseDeTest.class)
class InscriptionIntegrationTest {
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @MockitoBean SmsGateway sms; // permet de lire le code envoyé

    private HttpResponse<String> poster(String chemin, String json) throws Exception {
        var requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build();
        try (var client = HttpClient.newHttpClient()) {
            return client.send(requete, HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    void parcoursCompletPuisDoublonRefuse() throws Exception {
        String demande = """
                {"telephone":"91000000","role":"CLIENT"}""";
        assertThat(poster("/api/inscriptions", demande).statusCode()).isEqualTo(202);

        var message = ArgumentCaptor.forClass(String.class);
        verify(sms).envoyer(eq("+22791000000"), message.capture());
        String code = message.getValue().replaceAll(".*: ", "");

        String confirmation = """
                {"telephone":"91000000","codeSms":"%s","codeSecret":"654321"}""".formatted(code);
        assertThat(poster("/api/inscriptions/confirmation", confirmation).statusCode()).isEqualTo(204);

        String empreinte = jdbc.sql("SELECT code_secret_hache FROM utilisateur WHERE telephone = ?")
                .param("+22791000000").query(String.class).single();
        assertThat(empreinte).startsWith("$2").doesNotContain("654321");

        var doublon = poster("/api/inscriptions", demande);
        assertThat(doublon.statusCode()).isEqualTo(400);
        assertThat(doublon.body()).contains("déjà utilisé");
    }

    @Test
    void numeroInvalideRefuse() throws Exception {
        var reponse = poster("/api/inscriptions", """
                {"telephone":"123","role":"CLIENT"}""");
        assertThat(reponse.statusCode()).isEqualTo(400);
        verify(sms, never()).envoyer(anyString(), anyString());
    }
}
