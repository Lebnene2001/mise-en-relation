package ne.uam.ifa.relation.identite.adaptateurs;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import ne.uam.ifa.relation.identite.application.ServiceConnexion;
import ne.uam.ifa.relation.identite.domaine.RegleMetierException;
import ne.uam.ifa.relation.identite.domaine.Utilisateur;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ConnexionController {
    record Identifiants(String telephone, String codeSecret) { }
    record Profil(String id, String role) { }

    private final ServiceConnexion service;
    private final HttpSessionSecurityContextRepository sessions = new HttpSessionSecurityContextRepository();

    ConnexionController(ServiceConnexion service) { this.service = service; }

    /** À appeler avant la connexion pour recevoir le cookie XSRF-TOKEN. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf(CsrfToken jeton) { jeton.getToken(); }

    @PostMapping("/connexion")
    Profil connecter(@RequestBody Identifiants i, HttpServletRequest requete, HttpServletResponse reponse) {
        Utilisateur u = service.connecter(i.telephone(), i.codeSecret());
        var auth = UsernamePasswordAuthenticationToken.authenticated(u.id().toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + u.role().name())));
        if (requete.getSession(false) != null) requete.changeSessionId(); // contre la fixation de session
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(auth);
        sessions.saveContext(contexte, requete, reponse);
        return new Profil(u.id().toString(), u.role().name());
    }

    @GetMapping("/moi")
    Profil moi(Authentication auth) {
        String role = auth.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_")).findFirst().orElseThrow();
        return new Profil(auth.getName(), role.substring(5));
    }

    @ExceptionHandler(RegleMetierException.class)
    ProblemDetail refus(RegleMetierException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }
}
