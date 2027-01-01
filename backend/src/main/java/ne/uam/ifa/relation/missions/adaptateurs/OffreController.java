package ne.uam.ifa.relation.missions.adaptateurs;

import java.time.Clock;
import java.time.ZoneId;
import java.util.*;
import ne.uam.ifa.relation.missions.application.*;
import ne.uam.ifa.relation.missions.domaine.MissionException;
import ne.uam.ifa.relation.travailleurs.ProfilsPublics;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/offres")
class OffreController {
    private final ServiceOffres service;

    OffreController(Candidatures candidatures, ProfilsPublics profils) {
        this.service = new ServiceOffres(candidatures, profils::metiers, Clock.system(ZoneId.of("Africa/Niamey")));
    }

    @GetMapping
    List<ServiceOffres.Offre> lister(Authentication a) { return service.pour(UUID.fromString(a.getName())); }

    @PostMapping("/{id}/candidature")
    @ResponseStatus(HttpStatus.CREATED)
    void postuler(Authentication a, @PathVariable UUID id) { service.postuler(UUID.fromString(a.getName()), id); }

    @ExceptionHandler(MissionException.class)
    ProblemDetail refus(MissionException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail introuvable(NoSuchElementException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
