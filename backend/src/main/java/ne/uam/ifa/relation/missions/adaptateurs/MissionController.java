package ne.uam.ifa.relation.missions.adaptateurs;

import java.time.*;
import java.util.*;
import ne.uam.ifa.relation.missions.application.*;
import ne.uam.ifa.relation.missions.domaine.*;
import ne.uam.ifa.relation.referentiel.ReferentielService;
import ne.uam.ifa.relation.referentiel.ReferentielService.Categorie;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/missions")
class MissionController {
    record Demande(UUID metierId, UUID quartierId, LocalDateTime debut, LocalDateTime fin, long montant,
            String description, Details details) { }
    record Motif(String motif) { }

    private final ServiceMissions service;

    MissionController(Missions missions, ReferentielService referentiel) {
        Referentiels ouverts = (metier, quartier) -> referentiel.estActif(Categorie.METIER, metier)
                && referentiel.estActif(Categorie.QUARTIER, quartier);
        this.service = new ServiceMissions(missions, ouverts, Clock.system(ZoneId.of("Africa/Niamey")));
    }

    private static UUID moi(Authentication a) { return UUID.fromString(a.getName()); }

    @GetMapping
    List<Mission> lister(Authentication a) { return service.duClient(moi(a)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Mission creer(Authentication a, @RequestBody Demande d) {
        return service.creer(moi(a), d.metierId(), d.quartierId(), d.debut(), d.fin(), d.montant(), d.description(), d.details());
    }

    @PostMapping("/{id}/publication")
    Mission publier(Authentication a, @PathVariable UUID id) { return service.publier(moi(a), id); }

    @PutMapping("/{id}")
    Mission modifier(Authentication a, @PathVariable UUID id, @RequestBody Demande d) {
        return service.modifier(moi(a), id, d.metierId(), d.quartierId(), d.debut(), d.fin(), d.montant(),
                d.description(), d.details());
    }

    @PostMapping("/{id}/cloture")
    Mission cloturer(Authentication a, @PathVariable UUID id) { return service.cloturer(moi(a), id); }

    @PostMapping("/{id}/annulation")
    Mission annuler(Authentication a, @PathVariable UUID id, @RequestBody Motif m) {
        return service.annuler(moi(a), id, m.motif());
    }

    @ExceptionHandler(MissionException.class)
    ProblemDetail refus(MissionException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail introuvable(NoSuchElementException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
