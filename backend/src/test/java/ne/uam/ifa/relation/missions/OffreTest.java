package ne.uam.ifa.relation.missions;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.missions.application.*;
import ne.uam.ifa.relation.missions.domaine.*;
import org.junit.jupiter.api.Test;

class OffreTest {
    private final UUID metier = UUID.randomUUID(), travailleur = UUID.randomUUID();
    private final Mission mission = new Mission(UUID.randomUUID(), UUID.randomUUID(), metier, UUID.randomUUID(),
            LocalDateTime.parse("2099-01-01T08:00"), LocalDateTime.parse("2099-01-01T10:00"), 5000, "Travail",
            Statut.PUBLIEE);
    private final Set<UUID> postulees = new HashSet<>();
    private final ServiceOffres service = new ServiceOffres(new Candidatures() {
        public List<Mission> offresPubliees(Set<UUID> m, LocalDateTime apres) {
            return m.contains(metier) ? List.of(mission) : List.of();
        }
        public Set<UUID> dejaPostulees(UUID t) { return postulees; }
        public boolean ajouter(UUID m, UUID t) { return postulees.add(m); }
    }, t -> t.equals(travailleur) ? Set.of(metier) : Set.of(UUID.randomUUID()), Clock.systemUTC());

    @Test
    void onNePostulePasHorsDeSonMetier() {
        assertThatThrownBy(() -> service.postuler(UUID.randomUUID(), mission.id()))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void uneSeuleCandidatureParOffre() {
        service.postuler(travailleur, mission.id());
        assertThatThrownBy(() -> service.postuler(travailleur, mission.id())).hasMessageContaining("déjà");
    }
}
