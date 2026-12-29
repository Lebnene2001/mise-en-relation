package ne.uam.ifa.relation.identite.domaine;

/** Numéro nigérien, toujours conservé sous la forme +227XXXXXXXX. */
public record NumeroTelephone(String valeur) {
    public NumeroTelephone {
        if (valeur == null) throw new RegleMetierException("Numéro obligatoire");
        String chiffres = valeur.replaceAll("[ .-]", "").replaceFirst("^(\\+227|00227)", "");
        if (!chiffres.matches("\\d{8}")) throw new RegleMetierException("Numéro invalide : 8 chiffres attendus");
        valeur = "+227" + chiffres;
    }
}
