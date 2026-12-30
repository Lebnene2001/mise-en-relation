package ne.uam.ifa.relation.travailleurs.application;

import java.time.Clock;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.ProfilModere;
import ne.uam.ifa.relation.travailleurs.domaine.*;

/** Cas d'utilisation US05. */
public class ServiceModeration {
    private final ModerationProfils profils;
    private final Publication publication;
    private final Clock horloge;

    public ServiceModeration(ModerationProfils profils, Publication publication, Clock horloge) {
        this.profils = profils;
        this.publication = publication;
        this.horloge = horloge;
    }

    public List<ProfilTravailleur> lister(StatutVerification statut) { return profils.lister(statut); }

    public void changer(UUID auteurId, UUID travailleurId, StatutVerification nouveau, String motif) {
        var profil = profils.trouver(travailleurId)
                .orElseThrow(() -> new NoSuchElementException("Profil introuvable"));
        RegleModeration.controler(profil.statut(), nouveau, motif);
        profils.changerStatut(travailleurId, nouveau);
        publication.publier(new ProfilModere(auteurId, travailleurId, nouveau.name(), motif, horloge.instant()));
    }
}
