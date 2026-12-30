package ne.uam.ifa.relation.travailleurs.domaine;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

public record ProfilTravailleur(UUID utilisateurId, LocalDate dateNaissance, UUID quartierId,
        Set<UUID> metierIds, List<Disponibilite> disponibilites, StatutVerification statut) {

    /** Crée ou remplace un profil en vérifiant les règles. */
    public static ProfilTravailleur creer(UUID id, LocalDate naissance, UUID quartier, Set<UUID> metiers,
            List<Disponibilite> plages, ProfilTravailleur ancien, LocalDate aujourdHui) {
        if (naissance == null || Period.between(naissance, aujourdHui).getYears() < 18)
            throw new ProfilException("Il faut avoir au moins 18 ans");
        if (quartier == null) throw new ProfilException("Quartier obligatoire");
        if (metiers == null || metiers.isEmpty()) throw new ProfilException("Au moins un métier est obligatoire");
        var liste = plages == null ? List.<Disponibilite>of() : List.copyOf(plages);
        for (int i = 0; i < liste.size(); i++)
            for (int j = i + 1; j < liste.size(); j++)
                if (liste.get(i).chevauche(liste.get(j)))
                    throw new ProfilException("Des plages de disponibilité se chevauchent");

        var statut = StatutVerification.NON_VERIFIE;
        if (ancien != null) {
            statut = ancien.statut();
            // Une nouvelle date de naissance doit être revérifiée
            if (statut == StatutVerification.VERIFIE && !ancien.dateNaissance().equals(naissance))
                statut = StatutVerification.NON_VERIFIE;
        }
        return new ProfilTravailleur(id, naissance, quartier, Set.copyOf(metiers), liste, statut);
    }
}
