package ne.uam.ifa.relation.travailleurs.application;

import ne.uam.ifa.relation.travailleurs.ProfilModere;

/** Port de publication : le module ignore qui écoute. */
public interface Publication {
    void publier(ProfilModere evenement);
}
