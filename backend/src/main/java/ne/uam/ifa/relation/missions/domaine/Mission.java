package ne.uam.ifa.relation.missions.domaine;

import java.time.LocalDateTime;
import java.util.UUID;

public record Mission(UUID id, UUID clientId, UUID metierId, UUID quartierId, LocalDateTime debut,
        LocalDateTime fin, long montant, String description, Statut etat, Details details) {

    public Mission(UUID id, UUID clientId, UUID metierId, UUID quartierId, LocalDateTime debut,
            LocalDateTime fin, long montant, String description, Statut etat) {
        this(id, clientId, metierId, quartierId, debut, fin, montant, description, etat, Details.AUCUN);
    }

    public Mission {
        if (metierId == null || quartierId == null) throw new MissionException("Métier et quartier obligatoires");
        if (debut == null || fin == null || !fin.isAfter(debut))
            throw new MissionException("La fin doit suivre le début");
        if (montant <= 0) throw new MissionException("La rémunération doit être positive");
        if (description == null || description.isBlank() || description.length() > 500)
            throw new MissionException("Description obligatoire, 500 caractères au plus");
    }

    public Mission avec(EtatMission nouveau) {
        return new Mission(id, clientId, metierId, quartierId, debut, fin, montant, description, nouveau.statut(), details);
    }
}
