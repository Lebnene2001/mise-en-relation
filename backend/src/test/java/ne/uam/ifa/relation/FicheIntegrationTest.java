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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BaseDeTest.class)
class FicheIntegrationTest {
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
        assertThat(envoyer("POST", "/api/connexion",
                "{\"telephone\":\"%s\",\"codeSecret\":\"654321\"}".formatted(numero)).statusCode()).isEqualTo(200);
    }

    @Test
    void unClientCompleteSaFiche() throws Exception {
        connecter("98800000", "CLIENT");
        UUID quartier = jdbc.sql("SELECT id FROM quartier WHERE actif LIMIT 1").query(UUID.class).single();
        String fiche = "{\"quartierId\":\"%s\",\"adresse\":\"Près du marché\",\"typeClient\":\"Particulier\"}"
                .formatted(quartier);
        assertThat(envoyer("PUT", "/api/moi/fiche", fiche).statusCode()).isEqualTo(204);
        assertThat(envoyer("GET", "/api/moi/fiche", "").body()).contains("Près du marché");
        assertThat(envoyer("PUT", "/api/moi/fiche", "{}").statusCode()).isEqualTo(400);
        assertThat(envoyer("GET", "/api/admin/fiches/" + UUID.randomUUID(), "").statusCode()).isEqualTo(403);
    }

    @Test
    void unTravailleurDoitIndiquerUneLangue() throws Exception {
        connecter("98900000", "TRAVAILLEUR");
        assertThat(envoyer("PUT", "/api/moi/fiche", "{\"langues\":[]}").statusCode()).isEqualTo(400);
        assertThat(envoyer("PUT", "/api/moi/fiche",
                "{\"langues\":[\"Zarma\",\"Haoussa\"],\"telephone2\":\"90 12 34 56\"}").statusCode()).isEqualTo(204);
        assertThat(envoyer("GET", "/api/moi/fiche", "").body()).contains("Zarma", "+22790123456");
    }

    @Test
    void lAdministrateurIdentifieUnePersonne() throws Exception {
        connecter("99300000", "ADMINISTRATEUR");
        UUID id = jdbc.sql("SELECT id FROM utilisateur WHERE telephone = '+22799300000'").query(UUID.class).single();
        assertThat(envoyer("GET", "/api/admin/personnes/" + id, "").body()).contains("+22799300000");
    }
}
