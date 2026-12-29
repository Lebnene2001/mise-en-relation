package ne.uam.ifa.relation.identite.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class UtilisateurTest {

    private final NumeroTelephone numero = new NumeroTelephone("90000000");

    @Test
    void unNouveauCompteEstEnAttente() {
        assertThat(Utilisateur.inscrire(numero, Role.CLIENT).statut()).isEqualTo(StatutCompte.EN_ATTENTE);
    }

    @Test
    void onNePeutPasSInscrireCommeAdministrateur() {
        assertThatThrownBy(() -> Utilisateur.inscrire(numero, Role.ADMINISTRATEUR))
                .isInstanceOf(RegleMetierException.class);
    }

    @Test
    void lActivationRendLeCompteActif() {
        Utilisateur u = Utilisateur.inscrire(numero, Role.TRAVAILLEUR);
        u.activer("empreinte");
        assertThat(u.statut()).isEqualTo(StatutCompte.ACTIF);
    }

    @Test
    void unCompteNeSActivePasDeuxFois() {
        Utilisateur u = Utilisateur.inscrire(numero, Role.CLIENT);
        u.activer("empreinte");
        assertThatThrownBy(() -> u.activer("autre")).isInstanceOf(RegleMetierException.class);
    }

    @Test
    void leCodeSecretASixChiffres() {
        assertThatThrownBy(() -> new CodeSecret("1234")).isInstanceOf(RegleMetierException.class);
        assertThat(new CodeSecret("123456").toString()).doesNotContain("123456");
    }
}
