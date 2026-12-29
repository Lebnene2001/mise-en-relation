package ne.uam.ifa.relation.identite.adaptateurs;

import ne.uam.ifa.relation.identite.application.ServiceInscription;
import ne.uam.ifa.relation.identite.domaine.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inscriptions")
class InscriptionController {
    record Demande(String telephone, Role role) { }
    record Confirmation(String telephone, String codeSms, String codeSecret) { }

    private final ServiceInscription service;

    InscriptionController(ServiceInscription service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void demander(@RequestBody Demande d) { service.demander(d.telephone(), d.role()); }

    @PostMapping("/confirmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmer(@RequestBody Confirmation c) {
        service.confirmer(c.telephone(), c.codeSms(), c.codeSecret());
    }

    /** Une règle non respectée donne une réponse 400 lisible. */
    @ExceptionHandler(RegleMetierException.class)
    ProblemDetail regleNonRespectee(RegleMetierException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
