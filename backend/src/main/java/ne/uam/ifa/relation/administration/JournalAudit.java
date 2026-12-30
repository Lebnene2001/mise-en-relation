package ne.uam.ifa.relation.administration;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.ProfilModere;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Observateur : écrit dans le journal sans que le module émetteur le connaisse. */
@Component
class JournalAudit {
    record Entree(Instant date, UUID auteurId, String action, UUID cibleId, String detail) { }

    private final JdbcClient jdbc;

    JournalAudit(JdbcClient jdbc) { this.jdbc = jdbc; }

    @EventListener // synchrone : même transaction que la décision
    void surProfilModere(ProfilModere e) {
        jdbc.sql("INSERT INTO journal_audit (date_action, auteur_id, action, cible_id, detail) VALUES (?, ?, ?, ?, ?)")
            .params(e.date().atOffset(ZoneOffset.UTC), e.auteurId(), "PROFIL_" + e.statut(),
                    e.travailleurId(), e.motif())
            .update();
    }

    List<Entree> dernieres() {
        return jdbc.sql("SELECT * FROM journal_audit ORDER BY date_action DESC LIMIT 100")
            .query((rs, n) -> new Entree(rs.getObject("date_action", OffsetDateTime.class).toInstant(),
                    rs.getObject("auteur_id", UUID.class), rs.getString("action"),
                    rs.getObject("cible_id", UUID.class), rs.getString("detail")))
            .list();
    }
}
