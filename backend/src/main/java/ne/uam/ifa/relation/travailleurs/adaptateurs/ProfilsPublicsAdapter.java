package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.util.Set;
import java.util.UUID;
import ne.uam.ifa.relation.travailleurs.ProfilsPublics;
import ne.uam.ifa.relation.travailleurs.application.ProfilRepository;
import ne.uam.ifa.relation.travailleurs.domaine.StatutVerification;
import org.springframework.stereotype.Component;

@Component
class ProfilsPublicsAdapter implements ProfilsPublics {
    private final ProfilRepository profils;

    ProfilsPublicsAdapter(ProfilRepository profils) { this.profils = profils; }

    @Override
    public Set<UUID> metiers(UUID id) {
        // Un profil suspendu ne reçoit aucune offre
        return profils.trouver(id).filter(p -> p.statut() != StatutVerification.SUSPENDU)
                .map(p -> p.metierIds()).orElse(Set.of());
    }
}
