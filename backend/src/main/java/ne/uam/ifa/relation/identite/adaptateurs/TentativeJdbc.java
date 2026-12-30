package ne.uam.ifa.relation.identite.adaptateurs;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import ne.uam.ifa.relation.identite.application.TentativeRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class TentativeJdbc implements TentativeRepository {
    private final JdbcClient jdbc;

    TentativeJdbc(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public int compterEssai(UUID id, Instant maintenant, Instant expiration, int maximum) {
        // Une seule requête : PostgreSQL verrouille la ligne pendant la mise à jour
        return jdbc.sql("""
                INSERT INTO tentative_connexion AS t VALUES (:id, 1, :expiration)
                ON CONFLICT (utilisateur_id) DO UPDATE SET
                  essais = CASE WHEN t.expiration < :maintenant THEN 1 ELSE t.essais + 1 END,
                  expiration = CASE WHEN t.expiration < :maintenant OR t.essais < :maximum
                               THEN :expiration ELSE t.expiration END
                RETURNING essais""")
            .param("id", id)
            .param("maintenant", maintenant.atOffset(ZoneOffset.UTC))
            .param("expiration", expiration.atOffset(ZoneOffset.UTC))
            .param("maximum", maximum)
            .query(Integer.class)
            .single();
    }

    @Override
    public void reinitialiser(UUID id) {
        jdbc.sql("DELETE FROM tentative_connexion WHERE utilisateur_id = ?").param(id).update();
    }
}
