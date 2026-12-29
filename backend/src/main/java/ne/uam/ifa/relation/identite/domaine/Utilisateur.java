package ne.uam.ifa.relation.identite.domaine;

import java.util.UUID;

/** Compte d'un utilisateur et ses règles de cycle de vie. */
public class Utilisateur {
    private final UUID id;
    private final NumeroTelephone telephone;
    private final Role role;
    private StatutCompte statut = StatutCompte.EN_ATTENTE;
    private String codeSecretHache;

    private Utilisateur(UUID id, NumeroTelephone telephone, Role role) {
        this.id = id;
        this.telephone = telephone;
        this.role = role;
    }

    /** Inscription par la personne elle-même. */
    public static Utilisateur inscrire(NumeroTelephone telephone, Role role) {
        if (role != Role.CLIENT && role != Role.TRAVAILLEUR)
            throw new RegleMetierException("Inscription réservée aux clients et aux travailleurs");
        return new Utilisateur(UUID.randomUUID(), telephone, role);
    }

    /** Relecture d'un compte déjà enregistré. */
    public static Utilisateur reconstituer(UUID id, NumeroTelephone telephone, Role role,
            StatutCompte statut, String codeHache) {
        Utilisateur u = new Utilisateur(id, telephone, role);
        u.statut = statut;
        u.codeSecretHache = codeHache;
        return u;
    }

    /** Appelée après vérification du numéro. */
    public void activer(String codeHache) {
        if (statut != StatutCompte.EN_ATTENTE) throw new RegleMetierException("Compte déjà traité");
        if (codeHache == null || codeHache.isBlank()) throw new RegleMetierException("Code secret manquant");
        codeSecretHache = codeHache;
        statut = StatutCompte.ACTIF;
    }

    public UUID id() { return id; }
    public NumeroTelephone telephone() { return telephone; }
    public Role role() { return role; }
    public StatutCompte statut() { return statut; }
    public String codeSecretHache() { return codeSecretHache; }
}
