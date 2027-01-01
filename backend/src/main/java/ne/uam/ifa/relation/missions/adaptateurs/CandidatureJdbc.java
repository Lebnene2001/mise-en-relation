package ne.uam.ifa.relation.missions.adaptateurs;

import java.time.LocalDateTime;
import java.util.*;
import ne.uam.ifa.relation.missions.application.*;
import ne.uam.ifa.relation.missions.domaine.Mission;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class CandidatureJdbc implements Candidatures {
    private final JdbcClient jdbc;
    private final Missions missions;

    CandidatureJdbc(JdbcClient jdbc, Missions missions) {
        this.jdbc = jdbc;
        this.missions = missions;
    }

    public List<Mission> offresPubliees(Set<UUID> metiers, LocalDateTime apres) {
        return jdbc.sql("SELECT id FROM mission WHERE etat = 'PUBLIEE' AND debut > :apres "
                        + "AND metier_id IN (:metiers) ORDER BY debut LIMIT 100")
                .param("apres", apres).param("metiers", metiers).query(UUID.class).list().stream()
                .map(id -> missions.trouver(id).orElseThrow()).toList();
    }

    public Set<UUID> dejaPostulees(UUID travailleur) {
        return new HashSet<>(jdbc.sql("SELECT mission_id FROM candidature WHERE travailleur_id = ?")
                .param(travailleur).query(UUID.class).list());
    }

    public boolean ajouter(UUID mission, UUID travailleur) {
        return jdbc.sql("INSERT INTO candidature (mission_id, travailleur_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(mission, travailleur).update() == 1;
    }
}
