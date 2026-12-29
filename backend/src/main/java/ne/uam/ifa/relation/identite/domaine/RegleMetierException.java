package ne.uam.ifa.relation.identite.domaine;

/** Levée lorsqu'une règle métier n'est pas respectée. */
public class RegleMetierException extends RuntimeException {
    public RegleMetierException(String message) { super(message); }
}
