package ne.uam.ifa.relation.identite.adaptateurs;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.*;
import ne.uam.ifa.relation.identite.application.*;
import ne.uam.ifa.relation.identite.domaine.*;
import org.junit.jupiter.api.Test;

class AdminInitialTest {
    private final List<Utilisateur> comptes = new ArrayList<>();
    private final UtilisateurRepository depot = new UtilisateurRepository() {
        public Optional<Utilisateur> trouverParTelephone(NumeroTelephone t) {
            return comptes.stream().filter(u -> u.telephone().equals(t)).findFirst();
        }
        public void enregistrer(Utilisateur u) { comptes.add(u); }
    };
    private final Hacheur hacheur = new Hacheur() {
        public String hacher(String clair) { return "h:" + clair; }
        public boolean correspond(String clair, String empreinte) { return hacher(clair).equals(empreinte); }
    };

    @Test
    void creeUnSeulAdministrateur() {
        var admin = new AdminInitial(depot, hacheur, "99000000", "123456");
        admin.run(null);
        admin.run(null);
        assertThat(comptes).singleElement().satisfies(u -> {
            assertThat(u.role()).isEqualTo(Role.ADMINISTRATEUR);
            assertThat(u.codeSecretHache()).isEqualTo("h:123456");
        });
    }

    @Test
    void sansConfigurationRienNEstCree() {
        new AdminInitial(depot, hacheur, "", "").run(null);
        assertThat(comptes).isEmpty();
    }
}
