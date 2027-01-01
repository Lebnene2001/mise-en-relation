package ne.uam.ifa.relation.missions;

import static ne.uam.ifa.relation.missions.domaine.Statut.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.missions.application.*;
import ne.uam.ifa.relation.missions.domaine.*;
import org.junit.jupiter.api.Test;

class MissionTest {
    private final Map<UUID, Mission> base = new HashMap<>();
    private final UUID client = UUID.randomUUID();
    private final ServiceMissions service = new ServiceMissions(new Missions() {
        public void creer(Mission m) { base.put(m.id(), m); }
        public Optional<Mission> trouver(UUID id) { return Optional.ofNullable(base.get(id)); }
        public List<Mission> duClient(UUID c) { return List.copyOf(base.values()); }
        public void modifier(Mission m, UUID auteur) { base.put(m.id(), m); }
        public void changerEtat(Mission m, Statut ancien, UUID auteur, String motif) { base.put(m.id(), m); }
    }, (metier, quartier) -> true, Clock.fixed(Instant.parse("2027-01-10T08:00:00Z"), ZoneOffset.UTC));

    private Mission creer(String debut, long montant) {
        var d = LocalDateTime.parse(debut);
        return service.creer(client, UUID.randomUUID(), UUID.randomUUID(), d, d.plusHours(3), montant, "Ménage");
    }

    @Test
    void cheminNominal() {
        var e = EtatMission.de(BROUILLON).publier().attribuer().demarrer().terminer().valider();
        assertThat(e.statut()).isEqualTo(VALIDEE);
    }

    @Test
    void transitionsInterdites() {
        assertThatThrownBy(() -> EtatMission.de(BROUILLON).demarrer()).isInstanceOf(MissionException.class);
        assertThatThrownBy(() -> EtatMission.de(EN_COURS).annuler()).isInstanceOf(MissionException.class);
    }

    @Test
    void desistementEtLitige() {
        assertThat(EtatMission.de(ATTRIBUEE).seDesister().statut()).isEqualTo(PUBLIEE);
        assertThat(EtatMission.de(TERMINEE).contester().trancher(false).statut()).isEqualTo(ANNULEE);
    }

    @Test
    void lesEtatsFinauxNeChangentPlus() {
        assertThatThrownBy(() -> EtatMission.de(VALIDEE).contester()).isInstanceOf(MissionException.class);
        assertThatThrownBy(() -> EtatMission.de(ANNULEE).publier()).isInstanceOf(MissionException.class);
    }

    @Test
    void montantNulRefuse() {
        assertThatThrownBy(() -> creer("2027-01-11T08:00", 0)).hasMessageContaining("positive");
    }

    @Test
    void datePasseeRefusee() {
        assertThatThrownBy(() -> creer("2027-01-09T08:00", 5000)).hasMessageContaining("future");
    }

    @Test
    void missionDUnAutreIntrouvable() {
        var m = creer("2027-01-11T08:00", 5000);
        assertThatThrownBy(() -> service.publier(UUID.randomUUID(), m.id()))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void publierPuisAnnulerAvecMotif() {
        var m = creer("2027-01-11T08:00", 5000);
        assertThat(service.publier(client, m.id()).etat()).isEqualTo(PUBLIEE);
        assertThatThrownBy(() -> service.annuler(client, m.id(), " ")).hasMessageContaining("motif");
        assertThat(service.annuler(client, m.id(), "Changement").etat()).isEqualTo(ANNULEE);
    }

    private Mission creerAvec(String titre) {
        var d = LocalDateTime.parse("2027-01-11T08:00");
        return service.creer(client, UUID.randomUUID(), UUID.randomUUID(), d, d.plusHours(3), 5000, "Travail",
                new Details(titre, "Près du marché", "Maison", "Français", 1, true, "Espèces"));
    }

    @Test
    void uneOffreSansTitreEstRefusee() {
        assertThatThrownBy(() -> creerAvec(" ")).hasMessageContaining("Titre");
    }

    @Test
    void detailsConserves() {
        var m = creerAvec("Ménage hebdomadaire");
        assertThat(service.publier(client, m.id()).details().titre()).isEqualTo("Ménage hebdomadaire");
    }

    private Mission modifierTitre(Mission m, String titre) {
        return service.modifier(client, m.id(), m.metierId(), m.quartierId(), m.debut(), m.fin(), 7000, "Travail",
                new Details(titre, "Près du marché", "Maison", "Français", 0, true, "Espèces"));
    }

    @Test
    void uneOffrePublieeSeModifie() {
        var m = creerAvec("Ancien titre");
        service.publier(client, m.id());
        var modifiee = modifierTitre(m, "Nouveau titre");
        assertThat(modifiee.etat()).isEqualTo(PUBLIEE);
        assertThat(base.get(m.id()).details().titre()).isEqualTo("Nouveau titre");
    }

    @Test
    void offrePourvueNeChangePlus() {
        var m = creerAvec("Titre");
        service.publier(client, m.id());
        assertThat(service.cloturer(client, m.id()).etat()).isEqualTo(POURVUE);
        assertThatThrownBy(() -> modifierTitre(m, "Autre")).isInstanceOf(MissionException.class);
    }
}
