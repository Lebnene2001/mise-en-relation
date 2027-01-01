package ne.uam.ifa.relation.missions.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import ne.uam.ifa.relation.missions.domaine.*;

/** Cas d'utilisation US09. */
public class ServiceOffres {
    /** Offre vue par un travailleur : sans l'adresse (règle RG07). */
    public record Offre(UUID id, String titre, UUID metierId, UUID quartierId, LocalDateTime debut,
            LocalDateTime fin, long montant, String description, String lieu, String langue, String paiement,
            boolean dejaPostule) { }

    private final Candidatures candidatures;
    private final Function<UUID, Set<UUID>> metiersDe;
    private final Clock horloge;

    public ServiceOffres(Candidatures candidatures, Function<UUID, Set<UUID>> metiersDe, Clock horloge) {
        this.candidatures = candidatures;
        this.metiersDe = metiersDe;
        this.horloge = horloge;
    }

    public List<Offre> pour(UUID travailleur) {
        var metiers = metiersDe.apply(travailleur);
        if (metiers.isEmpty()) return List.of();
        var postulees = candidatures.dejaPostulees(travailleur);
        return candidatures.offresPubliees(metiers, LocalDateTime.now(horloge)).stream()
                .map(m -> new Offre(m.id(), m.details().titre(), m.metierId(), m.quartierId(), m.debut(), m.fin(),
                        m.montant(), m.description(), m.details().lieu(), m.details().langue(),
                        m.details().paiement(), postulees.contains(m.id())))
                .toList();
    }

    public void postuler(UUID travailleur, UUID mission) {
        if (pour(travailleur).stream().noneMatch(o -> o.id().equals(mission)))
            throw new NoSuchElementException("Offre introuvable");
        if (!candidatures.ajouter(mission, travailleur))
            throw new MissionException("Vous avez déjà répondu à cette offre");
    }
}
