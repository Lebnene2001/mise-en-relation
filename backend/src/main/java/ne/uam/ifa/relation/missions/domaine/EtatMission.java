package ne.uam.ifa.relation.missions.domaine;

/** Patron State : chaque état n'autorise que ses propres transitions. */
public interface EtatMission {
    Statut statut();

    default EtatMission publier() { throw interdit("publier"); }
    default EtatMission attribuer() { throw interdit("attribuer"); }
    default EtatMission seDesister() { throw interdit("se désister"); }
    default EtatMission demarrer() { throw interdit("démarrer"); }
    default EtatMission terminer() { throw interdit("terminer"); }
    default EtatMission valider() { throw interdit("valider"); }
    default EtatMission contester() { throw interdit("contester"); }
    default EtatMission trancher(boolean travailAccepte) { throw interdit("trancher"); }
    default EtatMission annuler() { throw interdit("annuler"); }
    default EtatMission modifier() { throw interdit("modifier"); }
    default EtatMission cloturer() { throw interdit("clôturer"); }

    private MissionException interdit(String action) {
        return new MissionException("Impossible de " + action + " une mission à l'état " + statut());
    }

    static EtatMission de(Statut s) {
        return switch (s) {
            case BROUILLON -> new Brouillon();
            case PUBLIEE -> new Publiee();
            case ATTRIBUEE -> new Attribuee();
            case EN_COURS -> new EnCours();
            case TERMINEE -> new Terminee();
            case EN_LITIGE -> new EnLitige();
            case VALIDEE -> () -> Statut.VALIDEE;   // état final
            case POURVUE -> () -> Statut.POURVUE;   // état final
            case ANNULEE -> () -> Statut.ANNULEE;   // état final
        };
    }

    final class Brouillon implements EtatMission {
        public Statut statut() { return Statut.BROUILLON; }
        public EtatMission publier() { return new Publiee(); }
        public EtatMission modifier() { return this; }
        public EtatMission annuler() { return de(Statut.ANNULEE); }
    }
    final class Publiee implements EtatMission {
        public Statut statut() { return Statut.PUBLIEE; }
        public EtatMission attribuer() { return new Attribuee(); }
        public EtatMission modifier() { return this; }
        public EtatMission cloturer() { return de(Statut.POURVUE); }
        public EtatMission annuler() { return de(Statut.ANNULEE); }
    }
    final class Attribuee implements EtatMission {
        public Statut statut() { return Statut.ATTRIBUEE; }
        public EtatMission seDesister() { return new Publiee(); }
        public EtatMission demarrer() { return new EnCours(); }
        public EtatMission annuler() { return de(Statut.ANNULEE); }
    }
    final class EnCours implements EtatMission {
        public Statut statut() { return Statut.EN_COURS; }
        public EtatMission terminer() { return new Terminee(); }
        public EtatMission contester() { return new EnLitige(); }
    }
    final class Terminee implements EtatMission {
        public Statut statut() { return Statut.TERMINEE; }
        public EtatMission valider() { return de(Statut.VALIDEE); }
        public EtatMission contester() { return new EnLitige(); }
    }
    final class EnLitige implements EtatMission {
        public Statut statut() { return Statut.EN_LITIGE; }
        public EtatMission trancher(boolean ok) { return de(ok ? Statut.VALIDEE : Statut.ANNULEE); }
    }
}
