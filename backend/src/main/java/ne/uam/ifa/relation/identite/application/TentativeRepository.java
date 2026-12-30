package ne.uam.ifa.relation.identite.application;

import java.time.Instant;
import java.util.UUID;

public interface TentativeRepository {
    /** Compte un essai de façon atomique et renvoie son rang dans la série en cours. */
    int compterEssai(UUID utilisateurId, Instant maintenant, Instant nouvelleExpiration, int maximum);

    void reinitialiser(UUID utilisateurId);
}
