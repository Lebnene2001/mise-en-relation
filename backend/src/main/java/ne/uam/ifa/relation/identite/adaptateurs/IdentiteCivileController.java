package ne.uam.ifa.relation.identite.adaptateurs;

import java.util.UUID;
import org.springframework.http.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Nom et prénom de la personne connectée. */
@RestController
@RequestMapping("/api/moi/identite")
class IdentiteCivileController {
    record Civile(String prenom, String nom) { }
    private final JdbcClient jdbc;

    IdentiteCivileController(JdbcClient jdbc) { this.jdbc = jdbc; }

    @GetMapping
    Civile lire(Authentication auth) {
        return jdbc.sql("SELECT prenom, nom FROM identite_civile WHERE utilisateur_id = ?")
                .param(UUID.fromString(auth.getName()))
                .query((rs, n) -> new Civile(rs.getString("prenom"), rs.getString("nom")))
                .optional().orElse(new Civile("", ""));
    }

    @PutMapping
    ResponseEntity<Void> enregistrer(Authentication auth, @RequestBody Civile c) {
        if (invalide(c.prenom()) || invalide(c.nom())) return ResponseEntity.badRequest().build();
        jdbc.sql("""
                INSERT INTO identite_civile VALUES (?, ?, ?) ON CONFLICT (utilisateur_id)
                DO UPDATE SET prenom = EXCLUDED.prenom, nom = EXCLUDED.nom""")
            .params(UUID.fromString(auth.getName()), c.prenom().strip(), c.nom().strip()).update();
        return ResponseEntity.noContent().build();
    }

    private static boolean invalide(String s) { return s == null || s.isBlank() || s.length() > 60; }
}
