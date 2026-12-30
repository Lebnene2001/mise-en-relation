package ne.uam.ifa.relation.travailleurs.application;

import java.util.Optional;
import java.util.UUID;
import ne.uam.ifa.relation.travailleurs.domaine.ProfilTravailleur;

public interface ProfilRepository {
    Optional<ProfilTravailleur> trouver(UUID utilisateurId);
    void enregistrer(ProfilTravailleur profil);
}
