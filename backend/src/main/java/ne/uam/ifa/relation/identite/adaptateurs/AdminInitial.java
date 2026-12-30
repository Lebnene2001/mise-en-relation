package ne.uam.ifa.relation.identite.adaptateurs;

import java.util.UUID;
import ne.uam.ifa.relation.identite.application.Hacheur;
import ne.uam.ifa.relation.identite.application.UtilisateurRepository;
import ne.uam.ifa.relation.identite.domaine.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Crée le premier administrateur s'il est configuré et s'il n'existe pas. */
@Component
class AdminInitial implements ApplicationRunner {
    private final UtilisateurRepository utilisateurs;
    private final Hacheur hacheur;
    private final String telephone;
    private final String code;

    AdminInitial(UtilisateurRepository utilisateurs, Hacheur hacheur,
            @Value("${ADMIN_TELEPHONE:}") String telephone, @Value("${ADMIN_CODE:}") String code) {
        this.utilisateurs = utilisateurs;
        this.hacheur = hacheur;
        this.telephone = telephone;
        this.code = code;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (telephone.isBlank() || code.isBlank()) return;
        var numero = new NumeroTelephone(telephone);
        if (utilisateurs.trouverParTelephone(numero).isPresent()) return; // rien n'est écrasé
        utilisateurs.enregistrer(Utilisateur.reconstituer(UUID.randomUUID(), numero,
                Role.ADMINISTRATEUR, StatutCompte.ACTIF, hacheur.hacher(new CodeSecret(code).valeur())));
    }
}
