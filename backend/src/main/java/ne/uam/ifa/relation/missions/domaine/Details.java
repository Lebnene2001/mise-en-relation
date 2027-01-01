package ne.uam.ifa.relation.missions.domaine;

/** Informations qui décrivent l'offre. */
public record Details(String titre, String adresse, String lieu, String langue, int experienceMin,
        boolean materielFourni, String paiement) {

    public static final Details AUCUN = new Details("", "", "", "", 0, false, "");

    public void valider() {
        exiger(titre, 80, "Titre");
        exiger(adresse, 200, "Adresse ou repère");
        exiger(lieu, 20, "Type de lieu");
        exiger(langue, 20, "Langue");
        exiger(paiement, 20, "Mode de paiement");
        if (experienceMin < 0 || experienceMin > 40) throw new MissionException("Expérience entre 0 et 40 ans");
    }

    private static void exiger(String valeur, int max, String nom) {
        if (valeur == null || valeur.isBlank() || valeur.length() > max)
            throw new MissionException(nom + " : obligatoire, " + max + " caractères au plus");
    }
}
