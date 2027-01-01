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
class MissionIntegrationTest {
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
    void unClientCreeEtPublie() throws Exception {
        connecter("98600000", "CLIENT");
        String demande = """
                {"metierId":"%s","quartierId":"%s","debut":"2099-01-10T08:00","fin":"2099-01-10T11:00",
                 "montant":5000,"description":"Nettoyer le salon",
                 "details":{"titre":"Ménage","adresse":"Près du marché","lieu":"Maison","langue":"Français",
                 "experienceMin":0,"materielFourni":true,"paiement":"Espèces"}}""".formatted(
                jdbc.sql("SELECT id FROM metier WHERE actif LIMIT 1").query(UUID.class).single(),
                jdbc.sql("SELECT id FROM quartier WHERE actif LIMIT 1").query(UUID.class).single());
        var creee = envoyer("POST", "/api/missions", demande);
        assertThat(creee.statusCode()).isEqualTo(201);
        String id = creee.body().replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");
        assertThat(envoyer("POST", "/api/missions/" + id + "/publication", "").body()).contains("PUBLIEE");
        assertThat(envoyer("POST", "/api/missions/" + id + "/publication", "").statusCode()).isEqualTo(400);
        assertThat(jdbc.sql("SELECT count(*) FROM historique_statut WHERE mission_id = ?::uuid")
                .param(id).query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void unTravailleurNePublieRien() throws Exception {
        connecter("98700000", "TRAVAILLEUR");
        assertThat(envoyer("GET", "/api/missions", "").statusCode()).isEqualTo(403);
    }
}
