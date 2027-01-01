package ne.uam.ifa.relation.missions.application;

import java.time.LocalDateTime;
import java.util.*;
import ne.uam.ifa.relation.missions.domaine.Mission;

public interface Candidatures {
    List<Mission> offresPubliees(Set<UUID> metiers, LocalDateTime apres);
    Set<UUID> dejaPostulees(UUID travailleur);
    /** Renvoie faux si la candidature existe déjà. */
    boolean ajouter(UUID mission, UUID travailleur);
}
