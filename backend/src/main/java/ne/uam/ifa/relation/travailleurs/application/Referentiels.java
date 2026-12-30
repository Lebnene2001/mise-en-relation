package ne.uam.ifa.relation.travailleurs.application;

import java.util.UUID;

/** Port : ce que ce module attend du référentiel. */
public interface Referentiels {
    boolean metierActif(UUID id);
    boolean quartierActif(UUID id);
}
