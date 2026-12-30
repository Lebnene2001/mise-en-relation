package ne.uam.ifa.relation.identite.adaptateurs;

import java.time.Clock;
import ne.uam.ifa.relation.identite.application.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ConnexionConfig {
    @Bean
    ServiceConnexion serviceConnexion(UtilisateurRepository utilisateurs,
            TentativeRepository tentatives, Hacheur hacheur) {
        return new ServiceConnexion(utilisateurs, tentatives, hacheur, Clock.systemUTC());
    }
}
