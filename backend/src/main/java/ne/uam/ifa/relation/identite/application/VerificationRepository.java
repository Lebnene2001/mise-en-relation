package ne.uam.ifa.relation.identite.application;

import java.util.Optional;
import ne.uam.ifa.relation.identite.domaine.NumeroTelephone;

public interface VerificationRepository {
    Optional<Verification> trouver(NumeroTelephone telephone);
    void enregistrer(Verification verification);
    void supprimer(NumeroTelephone telephone);
}
