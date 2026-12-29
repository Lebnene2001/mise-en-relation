package ne.uam.ifa.relation.identite.application;

import java.util.Optional;
import ne.uam.ifa.relation.identite.domaine.NumeroTelephone;
import ne.uam.ifa.relation.identite.domaine.Utilisateur;

public interface UtilisateurRepository {
    Optional<Utilisateur> trouverParTelephone(NumeroTelephone telephone);
    void enregistrer(Utilisateur utilisateur);
}
