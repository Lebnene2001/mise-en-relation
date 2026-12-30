package ne.uam.ifa.relation.identite.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import ne.uam.ifa.relation.identite.domaine.*;

/** Cas d'utilisation US02 : vérifier l'identité d'un utilisateur. */
public class ServiceConnexion {
    static final int ESSAIS_MAXIMUM = 5;
    static final Duration BLOCAGE = Duration.ofMinutes(15);
    private static final String REFUS = "Numéro ou code incorrect";

    private final UtilisateurRepository utilisateurs;
    private final TentativeRepository tentatives;
    private final Hacheur hacheur;
    private final Clock horloge;

    public ServiceConnexion(UtilisateurRepository utilisateurs, TentativeRepository tentatives,
            Hacheur hacheur, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.tentatives = tentatives;
        this.hacheur = hacheur;
        this.horloge = horloge;
    }

    public Utilisateur connecter(String telephone, String codeSecret) {
        // Même message pour un numéro inconnu et un mauvais code : on ne révèle rien
        var utilisateur = utilisateurs.trouverParTelephone(new NumeroTelephone(telephone))
                .filter(u -> u.statut() == StatutCompte.ACTIF)
                .orElseThrow(() -> new RegleMetierException(REFUS));

        // L'essai est compté AVANT la vérification, pour résister aux requêtes simultanées
        Instant maintenant = horloge.instant();
        int essai = tentatives.compterEssai(utilisateur.id(), maintenant,
                maintenant.plus(BLOCAGE), ESSAIS_MAXIMUM);
        if (essai > ESSAIS_MAXIMUM)
            throw new RegleMetierException("Trop de tentatives : réessayez plus tard");

        if (!hacheur.correspond(codeSecret, utilisateur.codeSecretHache()))
            throw new RegleMetierException(REFUS);

        tentatives.reinitialiser(utilisateur.id());
        return utilisateur;
    }
}
