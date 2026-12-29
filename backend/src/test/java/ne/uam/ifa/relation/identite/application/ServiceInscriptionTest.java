package ne.uam.ifa.relation.identite.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.identite.domaine.*;
import org.junit.jupiter.api.Test;

class ServiceInscriptionTest {
    private static final String NUMERO = "90000000";
    private final Map<NumeroTelephone, Utilisateur> comptes = new HashMap<>();
    private final Map<NumeroTelephone, Verification> codes = new HashMap<>();
    private final List<String> messages = new ArrayList<>();
    private final Instant maintenant = Instant.parse("2027-01-10T10:00:00Z");
    private final ServiceInscription service = serviceA(maintenant);

    private ServiceInscription serviceA(Instant instant) {
        return new ServiceInscription(new UtilisateurRepository() {
            public Optional<Utilisateur> trouverParTelephone(NumeroTelephone t) { return Optional.ofNullable(comptes.get(t)); }
            public void enregistrer(Utilisateur u) { comptes.put(u.telephone(), u); }
        }, new VerificationRepository() {
            public Optional<Verification> trouver(NumeroTelephone t) { return Optional.ofNullable(codes.get(t)); }
            public void enregistrer(Verification v) { codes.put(v.telephone(), v); }
            public void supprimer(NumeroTelephone t) { codes.remove(t); }
        }, (numero, message) -> messages.add(message), new Hacheur() {
            public String hacher(String clair) { return "h:" + clair; }
            public boolean correspond(String clair, String empreinte) { return hacher(clair).equals(empreinte); }
        }, () -> "123456", Clock.fixed(instant, ZoneOffset.UTC));
    }

    private Utilisateur compte() { return comptes.get(new NumeroTelephone(NUMERO)); }

    @Test
    void laDemandeCreeUnCompteEnAttenteEtEnvoieLeCode() {
        service.demander(NUMERO, Role.CLIENT);
        assertThat(compte().statut()).isEqualTo(StatutCompte.EN_ATTENTE);
        assertThat(messages).singleElement().asString().contains("123456");
    }

    @Test
    void leBonCodeActiveLeCompte() {
        service.demander(NUMERO, Role.CLIENT);
        service.confirmer(NUMERO, "123456", "654321");
        assertThat(compte().statut()).isEqualTo(StatutCompte.ACTIF);
        assertThat(codes).isEmpty();
    }

    @Test
    void unNumeroDejaActifEstRefuse() {
        service.demander(NUMERO, Role.CLIENT);
        service.confirmer(NUMERO, "123456", "654321");
        assertThatThrownBy(() -> service.demander(NUMERO, Role.CLIENT)).hasMessageContaining("déjà utilisé");
    }

    @Test
    void unCompteEnAttentePeutRedemanderUnCode() {
        service.demander(NUMERO, Role.CLIENT);
        service.demander(NUMERO, Role.CLIENT);
        assertThat(comptes).hasSize(1);
        assertThat(messages).hasSize(2);
    }

    @Test
    void apresCinqErreursLeCodeNeSertPlus() {
        service.demander(NUMERO, Role.CLIENT);
        for (int i = 0; i < 5; i++)
            assertThatThrownBy(() -> service.confirmer(NUMERO, "000000", "654321")).hasMessage("Code incorrect");
        assertThatThrownBy(() -> service.confirmer(NUMERO, "123456", "654321")).hasMessageContaining("expiré");
    }

    @Test
    void unCodeExpireEstRefuse() {
        service.demander(NUMERO, Role.CLIENT);
        var plusTard = serviceA(maintenant.plus(Duration.ofMinutes(11)));
        assertThatThrownBy(() -> plusTard.confirmer(NUMERO, "123456", "654321")).hasMessageContaining("expiré");
    }
}
