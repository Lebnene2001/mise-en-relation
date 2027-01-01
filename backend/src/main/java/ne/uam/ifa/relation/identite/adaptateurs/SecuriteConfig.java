package ne.uam.ifa.relation.identite.adaptateurs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/** Règles d'accès : tout est interdit sauf ce qui est explicitement ouvert. */
@Configuration
class SecuriteConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/api/inscriptions/**", "/api/connexion", "/api/csrf",
                        "/actuator/health", "/error").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMINISTRATEUR")
                .requestMatchers("/api/travailleurs/moi/**").hasRole("TRAVAILLEUR")
                .requestMatchers("/api/missions/**").hasRole("CLIENT")
                .requestMatchers("/api/offres/**").hasRole("TRAVAILLEUR")
                .anyRequest().authenticated())
            // Jeton anti-CSRF ; l'inscription, sans session, en est dispensée
            .csrf(c -> c.spa().ignoringRequestMatchers("/api/inscriptions/**"))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .logout(l -> l.logoutUrl("/api/deconnexion")
                    .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));
        return http.build();
    }

    /** Liste vide : évite le compte par défaut généré par Spring Boot. */
    @Bean
    UserDetailsService aucunCompteParDefaut() {
        return new InMemoryUserDetailsManager();
    }
}
