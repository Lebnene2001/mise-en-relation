package ne.uam.ifa.relation.identite.adaptateurs;

import java.security.SecureRandom;
import java.time.Clock;
import ne.uam.ifa.relation.identite.application.*;
import ne.uam.ifa.relation.sms.SmsGateway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Assemble le cas d'utilisation avec ses adaptateurs. */
@Configuration
class IdentiteConfig {

    @Bean
    Hacheur hacheur() {
        var bcrypt = new BCryptPasswordEncoder();
        return new Hacheur() {
            public String hacher(String clair) { return bcrypt.encode(clair); }
            public boolean correspond(String clair, String empreinte) {
                return clair != null && bcrypt.matches(clair, empreinte);
            }
        };
    }

    @Bean
    ServiceInscription serviceInscription(UtilisateurRepository utilisateurs,
            VerificationRepository verifications, SmsGateway sms, Hacheur hacheur) {
        var alea = new SecureRandom();
        return new ServiceInscription(utilisateurs, verifications, sms, hacheur,
                () -> String.format("%06d", alea.nextInt(1_000_000)), Clock.systemUTC());
    }
}
