package ne.uam.ifa.relation;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.*;
import java.net.http.*;
import java.util.UUID;
import ne.uam.ifa.relation.identite.application.Hacheur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** US03 : métiers et quartiers. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BaseDeTest.class)
class ReferentielIntegrationTest {
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Hacheur hacheur;

    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

    private HttpResponse<String> envoyer(String methode, String chemin, String json) throws Exception {
        var r = HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
                .header("Content-Type", "application/json")
                .method(methode, HttpRequest.BodyPublishers.ofString(json));
        if (!methode.equals("GET")) {
            envoyer("GET", "/api/csrf", "");
            r.header("X-XSRF-TOKEN", cookies.getCookieStore().getCookies().stream()
                    .filter(c -> c.getName().equals("XSRF-TOKEN"))
                    .map(HttpCookie::getValue).findFirst().orElseThrow());
        }
        return client.send(r.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void connecter(String numero, String role) throws Exception {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO utilisateur VALUES (?, ?, ?, 'ACTIF')")
                .params(id, "+227" + numero, hacheur.hacher("654321")).update();
        jdbc.sql("INSERT INTO utilisateur_role VALUES (?, ?)").params(id, role).update();
        var reponse = envoyer("POST", "/api/connexion",
                "{\"telephone\":\"%s\",\"codeSecret\":\"654321\"}".formatted(numero));
        assertThat(reponse.statusCode()).isEqualTo(200);
    }

    @Test
    void unVisiteurNAPasAcces() throws Exception {
        assertThat(envoyer("GET", "/api/metiers", "").statusCode()).isEqualTo(401);
    }

    @Test
    void unClientLitMaisNAdministrePas() throws Exception {
        connecter("96000000", "CLIENT");
        assertThat(envoyer("GET", "/api/quartiers", "").body()).contains("Yantala");
        assertThat(envoyer("POST", "/api/admin/metiers", "{\"nom\":\"Test\"}").statusCode()).isEqualTo(403);
    }

    @Test
    void lAdministrateurGereLesMetiers() throws Exception {
        connecter("97000000", "ADMINISTRATEUR");
        String plomberie = "{\"nom\":\"Plomberie\"}";
        assertThat(envoyer("POST", "/api/admin/metiers", plomberie).statusCode()).isEqualTo(201);
        assertThat(envoyer("POST", "/api/admin/metiers", plomberie).statusCode()).isEqualTo(409);
        assertThat(envoyer("POST", "/api/admin/metiers", "{\"nom\":\" \"}").statusCode()).isEqualTo(400);

        UUID id = jdbc.sql("SELECT id FROM metier WHERE nom = 'Gardiennage'").query(UUID.class).single();
        String chemin = "/api/admin/metiers/" + id;
        assertThat(envoyer("PATCH", chemin, "{\"actif\":false}").statusCode()).isEqualTo(204);
        assertThat(envoyer("GET", "/api/metiers", "").body()).doesNotContain("Gardiennage");
        assertThat(envoyer("GET", "/api/admin/metiers", "").body()).contains("Gardiennage");
        assertThat(envoyer("PATCH", chemin, "{\"actif\":true}").statusCode()).isEqualTo(204);
    }
}
