package ne.uam.ifa.relation.referentiel;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Métiers et quartiers. Module simple : en couches, sans hexagone. */
@Service
public class ReferentielService {
    public enum Categorie { METIER, QUARTIER }
    public record Element(UUID id, String nom, boolean actif) { }

    private final JdbcClient jdbc;

    ReferentielService(JdbcClient jdbc) { this.jdbc = jdbc; }

    /** Le nom de table vient de l'énumération, jamais de l'utilisateur. */
    private static String table(Categorie c) { return c.name().toLowerCase(Locale.ROOT); }

    private static Element lire(ResultSet rs, int n) throws SQLException {
        return new Element(rs.getObject("id", UUID.class), rs.getString("nom"), rs.getBoolean("actif"));
    }

    public List<Element> lister(Categorie c, boolean avecInactifs) {
        return jdbc.sql("SELECT id, nom, actif FROM " + table(c) + " WHERE actif OR ? ORDER BY nom")
                .param(avecInactifs).query(ReferentielService::lire).list();
    }

    public boolean estActif(Categorie c, UUID id) {
        return jdbc.sql("SELECT count(*) FROM " + table(c) + " WHERE id = ? AND actif")
                .param(id).query(Integer.class).single() == 1;
    }

    public Element ajouter(Categorie c, String nom) {
        if (nom == null || nom.isBlank() || nom.strip().length() > 60)
            throw new IllegalArgumentException("Nom obligatoire, 60 caractères au plus");
        return jdbc.sql("INSERT INTO " + table(c) + " (nom) VALUES (?) RETURNING id, nom, actif")
                .param(nom.strip()).query(ReferentielService::lire).single();
    }

    /** On désactive sans supprimer : l'historique reste intact. */
    public void changerEtat(Categorie c, UUID id, boolean actif) {
        int n = jdbc.sql("UPDATE " + table(c) + " SET actif = ? WHERE id = ?").params(actif, id).update();
        if (n == 0) throw new NoSuchElementException("Élément introuvable");
    }
}
