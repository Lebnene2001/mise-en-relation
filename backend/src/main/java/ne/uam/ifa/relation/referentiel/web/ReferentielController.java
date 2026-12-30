package ne.uam.ifa.relation.referentiel.web;

import java.util.*;
import ne.uam.ifa.relation.referentiel.ReferentielService;
import ne.uam.ifa.relation.referentiel.ReferentielService.Categorie;
import ne.uam.ifa.relation.referentiel.ReferentielService.Element;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ReferentielController {
    record Nom(String nom) { }
    record Etat(Boolean actif) { }

    private static final String TYPES = "{type:metiers|quartiers}";
    private final ReferentielService service;

    ReferentielController(ReferentielService service) { this.service = service; }

    private static Categorie categorie(String type) {
        return type.equals("metiers") ? Categorie.METIER : Categorie.QUARTIER;
    }

    @GetMapping("/" + TYPES)
    List<Element> actifs(@PathVariable String type) { return service.lister(categorie(type), false); }

    // Les routes /api/admin/** sont réservées à l'administrateur (SecuriteConfig)
    @GetMapping("/admin/" + TYPES)
    List<Element> tous(@PathVariable String type) { return service.lister(categorie(type), true); }

    @PostMapping("/admin/" + TYPES)
    @ResponseStatus(HttpStatus.CREATED)
    Element ajouter(@PathVariable String type, @RequestBody Nom n) {
        return service.ajouter(categorie(type), n.nom());
    }

    @PatchMapping("/admin/" + TYPES + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changer(@PathVariable String type, @PathVariable UUID id, @RequestBody Etat e) {
        if (e.actif() == null) throw new IllegalArgumentException("Le champ actif est obligatoire");
        service.changerEtat(categorie(type), id, e.actif());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalide(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ProblemDetail doublon() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Ce nom existe déjà");
    }

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail introuvable(NoSuchElementException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
