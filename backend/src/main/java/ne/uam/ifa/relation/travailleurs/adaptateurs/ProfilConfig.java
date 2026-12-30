package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import ne.uam.ifa.relation.referentiel.ReferentielService;
import ne.uam.ifa.relation.referentiel.ReferentielService.Categorie;
import ne.uam.ifa.relation.travailleurs.application.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProfilConfig {
    @Bean
    Referentiels referentiels(ReferentielService service) {
        return new Referentiels() {
            public boolean metierActif(UUID id) { return service.estActif(Categorie.METIER, id); }
            public boolean quartierActif(UUID id) { return service.estActif(Categorie.QUARTIER, id); }
        };
    }

    @Bean
    ServiceProfil serviceProfil(ProfilRepository profils, Referentiels referentiels) {
        return new ServiceProfil(profils, referentiels, Clock.system(ZoneId.of("Africa/Niamey")));
    }
}
