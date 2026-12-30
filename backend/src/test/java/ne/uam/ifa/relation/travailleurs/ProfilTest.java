package ne.uam.ifa.relation.travailleurs;

import static java.time.DayOfWeek.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.application.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.junit.jupiter.api.Test;

class ProfilTest {
    private static final LocalDate JOUR_J = LocalDate.of(2027, 1, 15);
    private final UUID id = UUID.randomUUID(), quartier = UUID.randomUUID(), metier = UUID.randomUUID();

    private static Disponibilite plage(DayOfWeek j, String debut, String fin) {
        return new Disponibilite(j, LocalTime.parse(debut), LocalTime.parse(fin));
    }

    private ProfilTravailleur creer(LocalDate naissance, Set<UUID> metiers, Disponibilite... plages) {
        return ProfilTravailleur.creer(id, naissance, quartier, metiers, List.of(plages), null, JOUR_J);
    }

    @Test
    void dixHuitAnsJourPourJourEstAccepte() {
        assertThat(creer(LocalDate.of(2009, 1, 15), Set.of(metier)).statut())
                .isEqualTo(StatutVerification.NON_VERIFIE);
    }

    @Test
    void unMineurEstRefuse() {
        assertThatThrownBy(() -> creer(LocalDate.of(2009, 1, 16), Set.of(metier))).hasMessageContaining("18 ans");
    }

    @Test
    void unMetierEstObligatoire() {
        assertThatThrownBy(() -> creer(LocalDate.of(1990, 1, 1), Set.of())).hasMessageContaining("métier");
    }

    @Test
    void deuxPlagesQuiSeChevauchentSontRefusees() {
        assertThatThrownBy(() -> creer(LocalDate.of(1990, 1, 1), Set.of(metier),
                plage(MONDAY, "08:00", "12:00"), plage(MONDAY, "11:00", "14:00")))
                .hasMessageContaining("chevauchent");
    }

    @Test
    void uneGardeDeNuitOccupeLeLendemain() {
        assertThat(plage(MONDAY, "18:00", "06:00").chevauche(plage(TUESDAY, "05:00", "08:00"))).isTrue();
    }

    @Test
    void laNuitDeDimancheOccupeLeLundi() {
        assertThat(plage(MONDAY, "05:00", "08:00").chevauche(plage(SUNDAY, "18:00", "06:00"))).isTrue();
    }

    @Test
    void deuxPlagesQuiSeSuiventSontAcceptees() {
        assertThat(plage(MONDAY, "08:00", "12:00").chevauche(plage(MONDAY, "12:00", "14:00"))).isFalse();
    }

    @Test
    void debutEgalFinEstRefuse() {
        assertThatThrownBy(() -> plage(MONDAY, "08:00", "08:00")).isInstanceOf(ProfilException.class);
    }

    private final Map<UUID, ProfilTravailleur> base = new HashMap<>();

    private ServiceProfil service(boolean metierActif, boolean quartierActif) {
        return new ServiceProfil(new ProfilRepository() {
            public Optional<ProfilTravailleur> trouver(UUID u) { return Optional.ofNullable(base.get(u)); }
            public void enregistrer(ProfilTravailleur p) { base.put(p.utilisateurId(), p); }
        }, new Referentiels() {
            public boolean metierActif(UUID m) { return metierActif; }
            public boolean quartierActif(UUID q) { return quartierActif; }
        }, Clock.fixed(Instant.parse("2027-01-15T10:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void unMetierInactifEstRefuse() {
        assertThatThrownBy(() -> service(false, true).enregistrer(id, LocalDate.of(1990, 1, 1), quartier,
                Set.of(metier), List.of())).hasMessage("Métier non disponible");
        assertThat(base).isEmpty();
    }

    @Test
    void unQuartierInactifEstRefuse() {
        assertThatThrownBy(() -> service(true, false).enregistrer(id, LocalDate.of(1990, 1, 1), quartier,
                Set.of(metier), List.of())).hasMessage("Quartier non disponible");
    }

    @Test
    void changerLaDateDeNaissanceAnnuleLaVerification() {
        base.put(id, new ProfilTravailleur(id, LocalDate.of(1990, 1, 1), quartier, Set.of(metier),
                List.of(), StatutVerification.VERIFIE));
        var service = service(true, true);
        assertThat(service.enregistrer(id, LocalDate.of(1990, 1, 1), quartier, Set.of(metier), List.of())
                .statut()).isEqualTo(StatutVerification.VERIFIE);
        assertThat(service.enregistrer(id, LocalDate.of(1991, 1, 1), quartier, Set.of(metier), List.of())
                .statut()).isEqualTo(StatutVerification.NON_VERIFIE);
    }
}
