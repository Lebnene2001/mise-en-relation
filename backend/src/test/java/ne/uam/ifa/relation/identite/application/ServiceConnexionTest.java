package ne.uam.ifa.relation.identite.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.identite.domaine.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceConnexionTest {
    private final Utilisateur compte = Utilisateur.inscrire(new NumeroTelephone("90000000"), Role.CLIENT);
    private Instant maintenant = Instant.parse("2027-01-10T10:00:00Z");
    private int essais;
    private Instant expiration;

    @BeforeEach
    void activer() { compte.activer("h:654321"); }

    private ServiceConnexion service() {
        return new ServiceConnexion(new UtilisateurRepository() {
            public Optional<Utilisateur> trouverParTelephone(NumeroTelephone t) {
                return t.equals(compte.telephone()) ? Optional.of(compte) : Optional.empty();
            }
            public void enregistrer(Utilisateur u) { }
        }, new TentativeRepository() {
            public int compterEssai(UUID id, Instant now, Instant fin, int max) {
                if (expiration != null && expiration.isBefore(now)) essais = 0;
                if (essais < max) expiration = fin;
                return ++essais;
            }
            public void reinitialiser(UUID id) { essais = 0; expiration = null; }
        }, new Hacheur() {
            public String hacher(String clair) { return "h:" + clair; }
            public boolean correspond(String clair, String empreinte) { return hacher(clair).equals(empreinte); }
        }, Clock.fixed(maintenant, ZoneOffset.UTC));
    }

    private void echouer(int fois) {
        for (int i = 0; i < fois; i++)
            assertThatThrownBy(() -> service().connecter("90000000", "000000"))
                    .hasMessage("Numéro ou code incorrect");
    }

    @Test
    void leBonCodeConnecte() {
        assertThat(service().connecter("90000000", "654321")).isSameAs(compte);
    }

    @Test
    void unNumeroInconnuDonneLeMemeMessage() {
        assertThatThrownBy(() -> service().connecter("91111111", "654321"))
                .hasMessage("Numéro ou code incorrect");
    }

    @Test
    void unCompteNonActifEstRefuse() {
        var attente = Utilisateur.inscrire(new NumeroTelephone("90000000"), Role.CLIENT);
        assertThat(attente.statut()).isEqualTo(StatutCompte.EN_ATTENTE);
        var service = new ServiceConnexion(new UtilisateurRepository() {
            public Optional<Utilisateur> trouverParTelephone(NumeroTelephone t) { return Optional.of(attente); }
            public void enregistrer(Utilisateur u) { }
        }, null, null, Clock.systemUTC());
        assertThatThrownBy(() -> service.connecter("90000000", "654321"))
                .hasMessage("Numéro ou code incorrect");
    }

    @Test
    void apresCinqEchecsMemeLeBonCodeEstRefuse() {
        echouer(5);
        assertThatThrownBy(() -> service().connecter("90000000", "654321"))
                .hasMessageContaining("Trop de tentatives");
    }

    @Test
    void leBlocageFinitApresQuinzeMinutes() {
        echouer(5);
        maintenant = maintenant.plus(Duration.ofMinutes(16));
        assertThat(service().connecter("90000000", "654321")).isSameAs(compte);
    }

    @Test
    void uneReussiteRemetLeCompteurAZero() {
        echouer(4);
        service().connecter("90000000", "654321");
        echouer(5);
    }
}
