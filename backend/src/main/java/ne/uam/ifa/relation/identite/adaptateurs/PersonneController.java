package ne.uam.ifa.relation.identite.adaptateurs;

import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

/** Nom et téléphone d'une personne, réservés à l'administrateur (/api/admin/**). */
@RestController
class PersonneController {
    record Personne(String telephone, String prenom, String nom) { }
    private final JdbcClient jdbc;

    PersonneController(JdbcClient jdbc) { this.jdbc = jdbc; }

    @GetMapping("/api/admin/personnes/{id}")
    ResponseEntity<Personne> lire(@PathVariable UUID id) {
        return ResponseEntity.of(jdbc.sql("""
                SELECT u.telephone, c.prenom, c.nom FROM utilisateur u
                LEFT JOIN identite_civile c ON c.utilisateur_id = u.id WHERE u.id = ?""")
            .param(id)
            .query((r, n) -> new Personne(r.getString("telephone"), r.getString("prenom"), r.getString("nom")))
            .optional());
    }
}
