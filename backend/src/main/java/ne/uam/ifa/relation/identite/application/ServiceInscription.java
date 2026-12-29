package ne.uam.ifa.relation.identite.application;

import java.time.Clock;
import java.time.Duration;
import ne.uam.ifa.relation.identite.domaine.*;
import ne.uam.ifa.relation.sms.SmsGateway;

/** Cas d'utilisation US01 : créer un compte et vérifier le numéro. */
public class ServiceInscription {
    private static final Duration VALIDITE = Duration.ofMinutes(10);
    private static final int ESSAIS = 5;

    private final UtilisateurRepository utilisateurs;
    private final VerificationRepository verifications;
    private final SmsGateway sms;
    private final Hacheur hacheur;
    private final GenerateurCode generateur;
    private final Clock horloge;

    public ServiceInscription(UtilisateurRepository utilisateurs, VerificationRepository verifications,
            SmsGateway sms, Hacheur hacheur, GenerateurCode generateur, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.verifications = verifications;
        this.sms = sms;
        this.hacheur = hacheur;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    public void demander(String telephone, Role role) {
        var numero = new NumeroTelephone(telephone);
        var existant = utilisateurs.trouverParTelephone(numero);
        if (existant.isEmpty()) {
            utilisateurs.enregistrer(Utilisateur.inscrire(numero, role));
        } else if (existant.get().statut() != StatutCompte.EN_ATTENTE) {
            throw new RegleMetierException("Ce numéro est déjà utilisé");
        }
        String code = generateur.nouveauCode();
        verifications.enregistrer(new Verification(numero, hacheur.hacher(code),
                horloge.instant().plus(VALIDITE), ESSAIS));
        sms.envoyer(numero.valeur(), "Votre code de vérification : " + code);
    }

    public void confirmer(String telephone, String codeSms, String codeSecret) {
        var numero = new NumeroTelephone(telephone);
        var secret = new CodeSecret(codeSecret); // vérifié avant de consommer un essai
        var v = verifications.trouver(numero)
                .orElseThrow(() -> new RegleMetierException("Aucun code en attente"));
        if (v.essaisRestants() <= 0 || horloge.instant().isAfter(v.expiration()))
            throw new RegleMetierException("Code expiré : demandez-en un nouveau");
        if (!hacheur.correspond(codeSms, v.codeHache())) {
            verifications.enregistrer(new Verification(numero, v.codeHache(),
                    v.expiration(), v.essaisRestants() - 1));
            throw new RegleMetierException("Code incorrect");
        }
        var utilisateur = utilisateurs.trouverParTelephone(numero)
                .orElseThrow(() -> new RegleMetierException("Compte introuvable"));
        utilisateur.activer(hacheur.hacher(secret.valeur()));
        utilisateurs.enregistrer(utilisateur);
        verifications.supprimer(numero);
    }
}
