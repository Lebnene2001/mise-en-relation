package ne.uam.ifa.relation.travailleurs.domaine;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Plage hebdomadaire. Si la fin précède le début, elle se termine le lendemain (garde de nuit). */
public record Disponibilite(DayOfWeek jour, LocalTime debut, LocalTime fin) {
    private static final int JOUR = 24 * 60;
    private static final int SEMAINE = 7 * JOUR;

    public Disponibilite {
        if (jour == null || debut == null || fin == null) throw new ProfilException("Jour, début et fin obligatoires");
        if (debut.equals(fin)) throw new ProfilException("La fin doit différer du début");
    }

    private int depart() { return (jour.getValue() - 1) * JOUR + debut.toSecondOfDay() / 60; }

    private int arrivee() {
        int duree = (fin.toSecondOfDay() - debut.toSecondOfDay()) / 60;
        return depart() + (duree > 0 ? duree : duree + JOUR);
    }

    public boolean chevauche(Disponibilite autre) {
        // Les décalages d'une semaine gèrent la nuit du dimanche au lundi
        for (int d : new int[] {-SEMAINE, 0, SEMAINE})
            if (depart() < autre.arrivee() + d && autre.depart() + d < arrivee()) return true;
        return false;
    }
}
