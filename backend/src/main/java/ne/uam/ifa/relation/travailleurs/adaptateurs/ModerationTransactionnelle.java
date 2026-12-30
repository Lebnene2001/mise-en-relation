package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.time.Clock;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.application.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Le changement et son journal sont enregistrés ensemble, ou pas du tout. */
@Service
class ModerationTransactionnelle {
    private final ServiceModeration service;

    ModerationTransactionnelle(ModerationProfils profils, ApplicationEventPublisher evenements) {
        this.service = new ServiceModeration(profils, evenements::publishEvent, Clock.systemUTC());
    }

    public List<ProfilTravailleur> lister(StatutVerification statut) { return service.lister(statut); }

    @Transactional
    public void changer(UUID auteur, UUID travailleur, StatutVerification statut, String motif) {
        service.changer(auteur, travailleur, statut, motif);
    }
}
