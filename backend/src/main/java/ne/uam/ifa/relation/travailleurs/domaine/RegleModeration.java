package ne.uam.ifa.relation.travailleurs.domaine;

public final class RegleModeration {
    private RegleModeration() { }

    public static void controler(StatutVerification actuel, StatutVerification nouveau, String motif) {
        if (nouveau == null || nouveau == StatutVerification.NON_VERIFIE)
            throw new ProfilException("Statut attendu : VERIFIE ou SUSPENDU");
        if (nouveau == actuel) throw new ProfilException("Le profil a déjà ce statut");
        if (nouveau == StatutVerification.SUSPENDU && (motif == null || motif.isBlank()))
            throw new ProfilException("La suspension exige un motif");
        if (motif != null && motif.length() > 500) throw new ProfilException("Motif trop long");
    }
}
