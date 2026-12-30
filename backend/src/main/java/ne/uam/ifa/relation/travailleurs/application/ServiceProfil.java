package ne.uam.ifa.relation.travailleurs.application;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;

/** Cas d'utilisation US04. */
public class ServiceProfil {
    private final ProfilRepository profils;
    private final Referentiels referentiels;
    private final Clock horloge;

    public ServiceProfil(ProfilRepository profils, Referentiels referentiels, Clock horloge) {
        this.profils = profils;
        this.referentiels = referentiels;
        this.horloge = horloge;
    }

    public Optional<ProfilTravailleur> consulter(UUID utilisateurId) { return profils.trouver(utilisateurId); }

    public ProfilTravailleur enregistrer(UUID utilisateurId, LocalDate naissance, UUID quartier,
            Set<UUID> metiers, List<Disponibilite> plages) {
        var profil = ProfilTravailleur.creer(utilisateurId, naissance, quartier, metiers, plages,
                profils.trouver(utilisateurId).orElse(null), LocalDate.now(horloge));
        if (!referentiels.quartierActif(quartier)) throw new ProfilException("Quartier non disponible");
        if (!profil.metierIds().stream().allMatch(referentiels::metierActif))
            throw new ProfilException("Métier non disponible");
        profils.enregistrer(profil);
        return profil;
    }
}
