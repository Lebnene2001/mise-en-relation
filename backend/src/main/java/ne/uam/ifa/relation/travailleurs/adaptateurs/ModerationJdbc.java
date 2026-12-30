package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.util.*;
import ne.uam.ifa.relation.travailleurs.application.*;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ModerationJdbc implements ModerationProfils {
    private final JdbcClient jdbc;
    private final ProfilRepository profils;

    ModerationJdbc(JdbcClient jdbc, ProfilRepository profils) {
        this.jdbc = jdbc;
        this.profils = profils;
    }

    @Override
    public Optional<ProfilTravailleur> trouver(UUID id) { return profils.trouver(id); }

    @Override
    public List<ProfilTravailleur> lister(StatutVerification statut) {
        // Limité à 100 ; la pagination viendra si nécessaire
        return jdbc.sql("SELECT utilisateur_id FROM profil_travailleur WHERE statut_verification = ? LIMIT 100")
                .param(statut.name()).query(UUID.class).list().stream()
                .map(id -> profils.trouver(id).orElseThrow()).toList();
    }

    @Override
    public void changerStatut(UUID id, StatutVerification statut) {
        jdbc.sql("UPDATE profil_travailleur SET statut_verification = ? WHERE utilisateur_id = ?")
                .params(statut.name(), id).update();
    }
}
