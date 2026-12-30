package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.util.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Réservé à l'administrateur par la règle /api/admin/**. */
@RestController
@RequestMapping("/api/admin/travailleurs")
class ModerationController {
    record Decision(StatutVerification statut, String motif) { }

    private final ModerationTransactionnelle service;

    ModerationController(ModerationTransactionnelle service) { this.service = service; }

    @GetMapping
    List<ProfilTravailleur> lister(@RequestParam(defaultValue = "NON_VERIFIE") StatutVerification statut) {
        return service.lister(statut);
    }

    @PatchMapping("/{id}/verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decider(Authentication auth, @PathVariable UUID id, @RequestBody Decision d) {
        service.changer(UUID.fromString(auth.getName()), id, d.statut(), d.motif());
    }

    @ExceptionHandler(ProfilException.class)
    ProblemDetail refus(ProfilException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail introuvable(NoSuchElementException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
