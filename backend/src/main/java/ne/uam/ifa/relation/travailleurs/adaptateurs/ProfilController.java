package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.application.ServiceProfil;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** L'identité vient de la session : on ne peut modifier que son propre profil. */
@RestController
@RequestMapping("/api/travailleurs/moi/profil")
class ProfilController {
    record Plage(DayOfWeek jour, LocalTime debut, LocalTime fin) { }
    record Demande(LocalDate dateNaissance, UUID quartierId, Set<UUID> metierIds, List<Plage> disponibilites) { }

    private final ServiceProfil service;

    ProfilController(ServiceProfil service) { this.service = service; }

    @GetMapping
    ResponseEntity<ProfilTravailleur> consulter(Authentication auth) {
        return ResponseEntity.of(service.consulter(UUID.fromString(auth.getName())));
    }

    @PutMapping
    ProfilTravailleur enregistrer(Authentication auth, @RequestBody Demande d) {
        var plages = d.disponibilites() == null ? List.<Disponibilite>of() : d.disponibilites().stream()
                .map(p -> new Disponibilite(p.jour(), p.debut(), p.fin())).toList();
        return service.enregistrer(UUID.fromString(auth.getName()), d.dateNaissance(), d.quartierId(),
                d.metierIds(), plages);
    }

    @ExceptionHandler(ProfilException.class)
    ProblemDetail refus(ProfilException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
