package ne.uam.ifa.relation.travailleurs;

import java.util.Set;
import java.util.UUID;

/** Ce que le module travailleurs expose aux autres modules. */
public interface ProfilsPublics {
    Set<UUID> metiers(UUID travailleurId);
}
