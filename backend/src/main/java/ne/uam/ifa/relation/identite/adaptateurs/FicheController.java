package ne.uam.ifa.relation.identite.adaptateurs;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import ne.uam.ifa.relation.identite.domaine.NumeroTelephone;
import ne.uam.ifa.relation.identite.domaine.RegleMetierException;
import ne.uam.ifa.relation.referentiel.ReferentielService;
import ne.uam.ifa.relation.referentiel.ReferentielService.Categorie;
import org.springframework.http.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Informations complémentaires. Données sensibles : visibles par l'intéressé et l'administrateur. */
@RestController
@RequestMapping("/api")
class FicheController {
    record Fiche(UUID quartierId, String adresse, String telephone2, String typeClient, String sexe,
            List<String> langues, Integer experience, String presentation, String pieceType, String pieceNumero,
            String urgenceNom, String urgenceTelephone) { }

    private static final Fiche VIDE = new Fiche(null, null, null, null, null, List.of(), null, null, null,
            null, null, null);
    private static final Set<String> LANGUES = Set.of("Français", "Haoussa", "Zarma");

    private final JdbcClient jdbc;
    private final ReferentielService referentiel;

    FicheController(JdbcClient jdbc, ReferentielService referentiel) {
        this.jdbc = jdbc;
        this.referentiel = referentiel;
    }

    @GetMapping("/moi/fiche")
    Fiche lire(Authentication a) { return chercher(UUID.fromString(a.getName())); }

    @GetMapping("/admin/fiches/{id}")
    Fiche pourAdministrateur(@PathVariable UUID id) { return chercher(id); }

    @PutMapping("/moi/fiche")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void enregistrer(Authentication a, @RequestBody Fiche f) {
        var langues = f.langues() == null ? List.<String>of() : f.langues();
        if (a.getAuthorities().stream().anyMatch(r -> r.getAuthority().equals("ROLE_CLIENT"))) {
            if (f.quartierId() == null || !referentiel.estActif(Categorie.QUARTIER, f.quartierId()))
                throw new RegleMetierException("Choisissez un quartier disponible");
            if (vide(f.adresse())) throw new RegleMetierException("L'adresse ou le repère est obligatoire");
            if (!"Particulier".equals(f.typeClient()) && !"Entreprise".equals(f.typeClient()))
                throw new RegleMetierException("Précisez : particulier ou entreprise");
        } else if (a.getAuthorities().stream().anyMatch(r -> r.getAuthority().equals("ROLE_TRAVAILLEUR"))) {
            if (langues.isEmpty()) throw new RegleMetierException("Choisissez au moins une langue");
        }
        if (!LANGUES.containsAll(langues)) throw new RegleMetierException("Langue inconnue");
        if (f.experience() != null && (f.experience() < 0 || f.experience() > 60))
            throw new RegleMetierException("Expérience entre 0 et 60 ans");
        if (vide(f.pieceType()) != vide(f.pieceNumero()))
            throw new RegleMetierException("Indiquez le type ET le numéro de la pièce");
        jdbc.sql("""
                INSERT INTO fiche VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (utilisateur_id) DO UPDATE SET quartier_id = EXCLUDED.quartier_id,
                adresse = EXCLUDED.adresse, telephone2 = EXCLUDED.telephone2, type_client = EXCLUDED.type_client,
                sexe = EXCLUDED.sexe, langues = EXCLUDED.langues, experience = EXCLUDED.experience,
                presentation = EXCLUDED.presentation, piece_type = EXCLUDED.piece_type,
                piece_numero = EXCLUDED.piece_numero, urgence_nom = EXCLUDED.urgence_nom,
                urgence_telephone = EXCLUDED.urgence_telephone""")
            .params(UUID.fromString(a.getName()), f.quartierId(), f.adresse(), telephone(f.telephone2()),
                    f.typeClient(), f.sexe(), String.join(",", langues), f.experience(), f.presentation(),
                    f.pieceType(), f.pieceNumero(), f.urgenceNom(), telephone(f.urgenceTelephone()))
            .update();
    }

    private static boolean vide(String s) { return s == null || s.isBlank(); }

    private static String telephone(String s) { return vide(s) ? null : new NumeroTelephone(s).valeur(); }

    private Fiche chercher(UUID id) {
        return jdbc.sql("SELECT * FROM fiche WHERE utilisateur_id = ?").param(id)
                .query(FicheController::convertir).optional().orElse(VIDE);
    }

    private static Fiche convertir(ResultSet r, int n) throws SQLException {
        String langues = r.getString("langues");
        return new Fiche(r.getObject("quartier_id", UUID.class), r.getString("adresse"), r.getString("telephone2"),
                r.getString("type_client"), r.getString("sexe"),
                vide(langues) ? List.of() : List.of(langues.split(",")), r.getObject("experience", Integer.class),
                r.getString("presentation"), r.getString("piece_type"), r.getString("piece_numero"),
                r.getString("urgence_nom"), r.getString("urgence_telephone"));
    }

    @ExceptionHandler(RegleMetierException.class)
    ProblemDetail refus(RegleMetierException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
