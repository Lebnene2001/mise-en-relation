package ne.uam.ifa.relation.identite.domaine;

/** Code secret en clair, utilisé seulement le temps de le hacher. */
public record CodeSecret(String valeur) {
    public CodeSecret {
        if (valeur == null || !valeur.matches("\\d{6}"))
            throw new RegleMetierException("Le code secret doit contenir 6 chiffres");
    }

    @Override
    public String toString() { return "******"; } // jamais visible dans les journaux
}
