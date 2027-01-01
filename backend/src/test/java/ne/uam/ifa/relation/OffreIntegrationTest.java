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
class OffreIntegrationTest {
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

    @Test
    void leTravailleurVoitLOffreEtPostuleUneFois() throws Exception {
        UUID patron = creer("99100000", "CLIENT"), t = creer("99200000", "TRAVAILLEUR"), m = UUID.randomUUID();
        UUID metier = jdbc.sql("SELECT id FROM metier WHERE actif LIMIT 1").query(UUID.class).single();
        UUID quartier = jdbc.sql("SELECT id FROM quartier WHERE actif LIMIT 1").query(UUID.class).single();
        jdbc.sql("INSERT INTO profil_travailleur VALUES (?, DATE '1990-01-01', ?, 'NON_VERIFIE')")
                .params(t, quartier).update();
        jdbc.sql("INSERT INTO travailleur_metier VALUES (?, ?)").params(t, metier).update();
        jdbc.sql("""
                INSERT INTO mission (id, client_id, metier_id, quartier_id, debut, fin, montant, description, etat, adresse)
                VALUES (?, ?, ?, ?, TIMESTAMP '2099-01-01 08:00', TIMESTAMP '2099-01-01 10:00', 5000, 'Travail',
                'PUBLIEE', 'Adresse secrète')""").params(m, patron, metier, quartier).update();

        assertThat(envoyer("POST", "/api/connexion",
                "{\"telephone\":\"99200000\",\"codeSecret\":\"654321\"}").statusCode()).isEqualTo(200);
        assertThat(envoyer("GET", "/api/offres", "").body()).contains(m.toString()).doesNotContain("Adresse secrète");
        assertThat(envoyer("POST", "/api/offres/" + m + "/candidature", "").statusCode()).isEqualTo(201);
        assertThat(envoyer("POST", "/api/offres/" + m + "/candidature", "").statusCode()).isEqualTo(400);
    }
}
