package ne.uam.ifa.relation.missions.application;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.missions.domaine.*;

/** Cas d'utilisation US06. */
public class ServiceMissions {
    private final Missions missions;
    private final Referentiels referentiels;
    private final Clock horloge;

    public ServiceMissions(Missions missions, Referentiels referentiels, Clock horloge) {
        this.missions = missions;
        this.referentiels = referentiels;
        this.horloge = horloge;
    }

    public Mission creer(UUID client, UUID metier, UUID quartier, LocalDateTime debut, LocalDateTime fin,
            long montant, String description) {
        var mission = new Mission(UUID.randomUUID(), client, metier, quartier, debut, fin, montant,
                description, Statut.BROUILLON);
        controler(mission);
        missions.creer(mission);
        return mission;
    }

    public Mission creer(UUID client, UUID metier, UUID quartier, LocalDateTime debut, LocalDateTime fin,
            long montant, String description, Details details) {
        if (details == null) throw new MissionException("Les détails de l'offre sont obligatoires");
        details.valider();
        var mission = new Mission(UUID.randomUUID(), client, metier, quartier, debut, fin, montant,
                description, Statut.BROUILLON, details);
        controler(mission);
        missions.creer(mission);
        return mission;
    }

    public Mission publier(UUID client, UUID id) {
        var mission = dUnClient(client, id);
        var nouveau = EtatMission.de(mission.etat()).publier();
        controler(mission); // un brouillon ancien peut être périmé
        return appliquer(mission, nouveau, client, null);
    }

    public Mission modifier(UUID client, UUID id, UUID metier, UUID quartier, LocalDateTime debut,
            LocalDateTime fin, long montant, String description, Details details) {
        var ancienne = dUnClient(client, id);
        EtatMission.de(ancienne.etat()).modifier();
        if (details == null) throw new MissionException("Les détails de l'offre sont obligatoires");
        details.valider();
        var mission = new Mission(id, client, metier, quartier, debut, fin, montant, description,
                ancienne.etat(), details);
        controler(mission);
        missions.modifier(mission, client);
        return mission;
    }

    public Mission cloturer(UUID client, UUID id) {
        var mission = dUnClient(client, id);
        return appliquer(mission, EtatMission.de(mission.etat()).cloturer(), client, null);
    }

    public Mission annuler(UUID client, UUID id, String motif) {
        var mission = dUnClient(client, id);
        if (motif == null || motif.isBlank() || motif.length() > 500)
            throw new MissionException("Un motif est obligatoire");
        return appliquer(mission, EtatMission.de(mission.etat()).annuler(), client, motif);
    }

    public List<Mission> duClient(UUID client) { return missions.duClient(client); }

    private void controler(Mission m) {
        if (!m.debut().isAfter(LocalDateTime.now(horloge))) throw new MissionException("La date doit être future");
        if (!referentiels.ouverts(m.metierId(), m.quartierId()))
            throw new MissionException("Métier ou quartier non disponible");
    }

    private Mission dUnClient(UUID client, UUID id) {
        return missions.trouver(id).filter(m -> m.clientId().equals(client))
                .orElseThrow(() -> new NoSuchElementException("Mission introuvable"));
    }

    private Mission appliquer(Mission m, EtatMission nouveau, UUID auteur, String motif) {
        var modifiee = m.avec(nouveau);
        missions.changerEtat(modifiee, m.etat(), auteur, motif);
        return modifiee;
    }
}
