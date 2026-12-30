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

/** US04 de bout en bout. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BaseDeTest.class)
class ProfilIntegrationTest {
    private static final String URL = "/api/travailleurs/moi/profil";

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

    private UUID premier(String table) {
        return jdbc.sql("SELECT id FROM " + table + " WHERE actif LIMIT 1").query(UUID.class).single();
    }

    @Test
    void unTravailleurEnregistreEtRelitSonProfil() throws Exception {
        connecter("98100000", "TRAVAILLEUR");
        assertThat(envoyer("GET", URL, "").statusCode()).isEqualTo(404);
        String profil = """
                {"dateNaissance":"1995-03-12","quartierId":"%s","metierIds":["%s"],
                 "disponibilites":[{"jour":"MONDAY","debut":"18:00","fin":"06:00"}]}"""
                .formatted(premier("quartier"), premier("metier"));
        assertThat(envoyer("PUT", URL, profil).statusCode()).isEqualTo(200);
        assertThat(envoyer("PUT", URL, profil).statusCode()).isEqualTo(200); // remplacement sans doublon
        assertThat(envoyer("GET", URL, "").body()).contains("NON_VERIFIE", "MONDAY", "18:00");

        String inconnu = profil.replaceFirst("\"quartierId\":\"[^\"]+\"",
                "\"quartierId\":\"" + UUID.randomUUID() + "\"");
        assertThat(envoyer("PUT", URL, inconnu).statusCode()).isEqualTo(400);
    }

    @Test
    void unClientNAPasDeProfilTravailleur() throws Exception {
        connecter("98200000", "CLIENT");
        assertThat(envoyer("GET", URL, "").statusCode()).isEqualTo(403);
    }
}
