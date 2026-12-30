package ne.uam.ifa.relation.travailleurs.application;

import java.util.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;

public interface ModerationProfils {
    Optional<ProfilTravailleur> trouver(UUID travailleurId);
    List<ProfilTravailleur> lister(StatutVerification statut);
    void changerStatut(UUID travailleurId, StatutVerification statut);
}
