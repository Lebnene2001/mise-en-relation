package ne.uam.ifa.relation.missions.application;

import java.util.*;
import ne.uam.ifa.relation.missions.domaine.*;

public interface Missions {
    void creer(Mission mission);
    Optional<Mission> trouver(UUID id);
    List<Mission> duClient(UUID clientId);
    void modifier(Mission mission, UUID auteur);
    /** Ne modifie que si l'état n'a pas changé entre-temps, et garde l'historique. */
    void changerEtat(Mission mission, Statut ancien, UUID auteur, String motif);
}
