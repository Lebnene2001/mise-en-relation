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

/** US05 de bout en bout. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BaseDeTest.class)
class ModerationIntegrationTest {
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

    private UUID creer(String numero, String role) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO utilisateur VALUES (?, ?, ?, 'ACTIF')")
                .params(id, "+227" + numero, hacheur.hacher("654321")).update();
        jdbc.sql("INSERT INTO utilisateur_role VALUES (?, ?)").params(id, role).update();
        return id;
    }

    private void connecter(String numero) throws Exception {
        assertThat(envoyer("POST", "/api/connexion",
                "{\"telephone\":\"%s\",\"codeSecret\":\"654321\"}".formatted(numero)).statusCode()).isEqualTo(200);
    }

    @Test
    void laDecisionDeLAdministrateurEstJournalisee() throws Exception {
        UUID travailleur = creer("98300000", "TRAVAILLEUR");
        jdbc.sql("""
                INSERT INTO profil_travailleur
                SELECT ?, DATE '1990-01-01', id, 'NON_VERIFIE' FROM quartier LIMIT 1""")
                .param(travailleur).update();
        UUID admin = creer("98400000", "ADMINISTRATEUR");
        connecter("98400000");
        String chemin = "/api/admin/travailleurs/" + travailleur + "/verification";

        assertThat(envoyer("GET", "/api/admin/travailleurs", "").body()).contains(travailleur.toString());
        assertThat(envoyer("PATCH", chemin, "{\"statut\":\"SUSPENDU\"}").statusCode()).isEqualTo(400);
        assertThat(envoyer("PATCH", chemin, "{\"statut\":\"VERIFIE\"}").statusCode()).isEqualTo(204);
        assertThat(envoyer("GET", "/api/admin/journal", "").body())
                .contains("PROFIL_VERIFIE", travailleur.toString(), admin.toString());
    }

    @Test
    void unClientNePeutPasModerer() throws Exception {
        creer("98500000", "CLIENT");
        connecter("98500000");
        assertThat(envoyer("GET", "/api/admin/journal", "").statusCode()).isEqualTo(403);
    }
}
