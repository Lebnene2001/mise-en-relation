package ne.uam.ifa.relation.missions.adaptateurs;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import ne.uam.ifa.relation.missions.application.Missions;
import ne.uam.ifa.relation.missions.domaine.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class MissionJdbc implements Missions {
    private final JdbcClient jdbc;

    MissionJdbc(JdbcClient jdbc) { this.jdbc = jdbc; }

    private static Mission lire(ResultSet r, int n) throws SQLException {
        return new Mission(r.getObject("id", UUID.class), r.getObject("client_id", UUID.class),
                r.getObject("metier_id", UUID.class), r.getObject("quartier_id", UUID.class),
                r.getObject("debut", LocalDateTime.class), r.getObject("fin", LocalDateTime.class),
                r.getLong("montant"), r.getString("description"), Statut.valueOf(r.getString("etat")),
                new Details(r.getString("titre"), r.getString("adresse"), r.getString("lieu"), r.getString("langue"),
                        r.getInt("experience_min"), r.getBoolean("materiel_fourni"), r.getString("paiement")));
    }

    public void creer(Mission m) {
        jdbc.sql("INSERT INTO mission VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
            .params(m.id(), m.clientId(), m.metierId(), m.quartierId(), m.debut(), m.fin(), m.montant(),
                    m.description(), m.etat().name(),
                    m.details().titre(), m.details().adresse(), m.details().lieu(), m.details().langue(),
                    m.details().experienceMin(), m.details().materielFourni(), m.details().paiement()).update();
    }

    public Optional<Mission> trouver(UUID id) {
        return jdbc.sql("SELECT * FROM mission WHERE id = ?").param(id).query(MissionJdbc::lire).optional();
    }

    public List<Mission> duClient(UUID client) {
        return jdbc.sql("SELECT * FROM mission WHERE client_id = ? ORDER BY debut DESC LIMIT 100")
                .param(client).query(MissionJdbc::lire).list();
    }

    @Transactional
    public void modifier(Mission m, UUID auteur) {
        int n = jdbc.sql("""
                UPDATE mission SET metier_id = ?, quartier_id = ?, debut = ?, fin = ?, montant = ?, description = ?,
                titre = ?, adresse = ?, lieu = ?, langue = ?, experience_min = ?, materiel_fourni = ?, paiement = ?
                WHERE id = ? AND etat = ?""")
            .params(m.metierId(), m.quartierId(), m.debut(), m.fin(), m.montant(), m.description(),
                    m.details().titre(), m.details().adresse(), m.details().lieu(), m.details().langue(),
                    m.details().experienceMin(), m.details().materielFourni(), m.details().paiement(),
                    m.id(), m.etat().name()).update();
        if (n == 0) throw new MissionException("La mission a changé : rechargez la page");
        jdbc.sql("INSERT INTO historique_statut (mission_id, ancien, nouveau, auteur_id, motif) VALUES (?, ?, ?, ?, ?)")
            .params(m.id(), m.etat().name(), m.etat().name(), auteur, "Modification").update();
    }

    @Transactional
    public void changerEtat(Mission m, Statut ancien, UUID auteur, String motif) {
        int n = jdbc.sql("UPDATE mission SET etat = ? WHERE id = ? AND etat = ?")
                .params(m.etat().name(), m.id(), ancien.name()).update();
        if (n == 0) throw new MissionException("La mission a changé : rechargez la page");
        jdbc.sql("INSERT INTO historique_statut (mission_id, ancien, nouveau, auteur_id, motif) VALUES (?, ?, ?, ?, ?)")
            .params(m.id(), ancien.name(), m.etat().name(), auteur, motif).update();
    }
}
