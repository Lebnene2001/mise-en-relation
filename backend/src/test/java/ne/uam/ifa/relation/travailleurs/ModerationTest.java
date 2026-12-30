package ne.uam.ifa.relation.travailleurs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.application.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.junit.jupiter.api.Test;

class ModerationTest {
    private final UUID admin = UUID.randomUUID(), id = UUID.randomUUID();
    private final List<ProfilModere> publies = new ArrayList<>();
    private StatutVerification statut = StatutVerification.NON_VERIFIE;

    private final ServiceModeration service = new ServiceModeration(new ModerationProfils() {
        public Optional<ProfilTravailleur> trouver(UUID t) {
            return t.equals(id) ? Optional.of(new ProfilTravailleur(id, LocalDate.of(1990, 1, 1),
                    UUID.randomUUID(), Set.of(), List.of(), statut)) : Optional.empty();
        }
        public List<ProfilTravailleur> lister(StatutVerification s) { return List.of(); }
        public void changerStatut(UUID t, StatutVerification s) { statut = s; }
    }, publies::add, Clock.systemUTC());

    @Test
    void laVerificationEstPubliee() {
        service.changer(admin, id, StatutVerification.VERIFIE, null);
        assertThat(statut).isEqualTo(StatutVerification.VERIFIE);
        assertThat(publies).singleElement().satisfies(e -> assertThat(e.auteurId()).isEqualTo(admin));
    }

    @Test
    void suspendreSansMotifEstRefuse() {
        assertThatThrownBy(() -> service.changer(admin, id, StatutVerification.SUSPENDU, " "))
                .hasMessageContaining("motif");
        assertThat(publies).isEmpty();
    }

    @Test
    void leMemeStatutEstRefuse() {
        statut = StatutVerification.VERIFIE;
        assertThatThrownBy(() -> service.changer(admin, id, StatutVerification.VERIFIE, null))
                .hasMessageContaining("déjà");
    }

    @Test
    void onNeRevientPasANonVerifie() {
        assertThatThrownBy(() -> service.changer(admin, id, StatutVerification.NON_VERIFIE, null))
                .isInstanceOf(ProfilException.class);
    }

    @Test
    void unProfilInconnuEstSignale() {
        assertThatThrownBy(() -> service.changer(admin, UUID.randomUUID(), StatutVerification.VERIFIE, null))
                .isInstanceOf(NoSuchElementException.class);
    }
}
