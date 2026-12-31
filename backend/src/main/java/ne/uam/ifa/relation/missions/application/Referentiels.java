package ne.uam.ifa.relation.missions.application;

import java.util.UUID;

public interface Referentiels {
    boolean ouverts(UUID metierId, UUID quartierId);
}
