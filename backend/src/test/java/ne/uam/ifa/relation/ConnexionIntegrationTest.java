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

/** US02 de bout en bout : session, CSRF et rôles. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BaseDeTest.class)
class ConnexionIntegrationTest {
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Hacheur hacheur;

    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

    private void creerCompte(String telephone, String role) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO utilisateur VALUES (?, ?, ?, 'ACTIF')")
                .params(id, telephone, hacheur.hacher("654321")).update();
        jdbc.sql("INSERT INTO utilisateur_role VALUES (?, ?)").params(id, role).update();
    }

    private HttpRequest.Builder requete(String chemin) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin));
    }

    private HttpResponse<String> envoyer(HttpRequest.Builder r) throws Exception {
        return client.send(r.build(), HttpResponse.BodyHandlers.ofString());
    }

    private int lire(String chemin) throws Exception {
        return envoyer(requete(chemin)).statusCode();
    }

    private HttpResponse<String> poster(String chemin, String json, boolean avecJeton) throws Exception {
        var r = requete(chemin).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (avecJeton) {
            lire("/api/csrf");
            String jeton = cookies.getCookieStore().getCookies().stream()
                    .filter(c -> c.getName().equals("XSRF-TOKEN"))
                    .map(HttpCookie::getValue).findFirst().orElseThrow();
            r.header("X-XSRF-TOKEN", jeton);
        }
        return envoyer(r);
    }

    private String identifiants(String telephone, String code) {
        return "{\"telephone\":\"%s\",\"codeSecret\":\"%s\"}".formatted(telephone, code);
    }

    @Test
    void sansSessionLAccesEstRefuse() throws Exception {
        assertThat(lire("/api/moi")).isEqualTo(401);
        assertThat(lire("/api/admin/essai")).isEqualTo(401);
    }

    @Test
    void parcoursDUnClient() throws Exception {
        creerCompte("+22793000000", "CLIENT");
        String id = identifiants("93000000", "654321");

        assertThat(poster("/api/connexion", id, false).statusCode()).isEqualTo(403); // sans jeton CSRF
        assertThat(poster("/api/connexion", id, true).statusCode()).isEqualTo(200);
        assertThat(envoyer(requete("/api/moi")).body()).contains("CLIENT");
        assertThat(lire("/api/admin/essai")).isEqualTo(403);
        assertThat(poster("/api/deconnexion", "", true).statusCode()).isEqualTo(204);
        assertThat(lire("/api/moi")).isEqualTo(401);
    }

    @Test
    void unAdministrateurFranchitLeControle() throws Exception {
        creerCompte("+22794000000", "ADMINISTRATEUR");
        assertThat(poster("/api/connexion", identifiants("94000000", "654321"), true).statusCode())
                .isEqualTo(200);
        assertThat(lire("/api/admin/essai")).isEqualTo(404); // autorisé, mais la page n'existe pas
    }

    @Test
    void unMauvaisCodeNOuvrePasDeSession() throws Exception {
        creerCompte("+22795000000", "CLIENT");
        assertThat(poster("/api/connexion", identifiants("95000000", "000000"), true).statusCode())
                .isEqualTo(401);
        assertThat(lire("/api/moi")).isEqualTo(401);
    }
}
