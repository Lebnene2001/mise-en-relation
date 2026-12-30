package ne.uam.ifa.relation.travailleurs.adaptateurs;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import ne.uam.ifa.relation.travailleurs.application.ProfilRepository;
import ne.uam.ifa.relation.travailleurs.domaine.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class ProfilJdbc implements ProfilRepository {
    private final JdbcClient jdbc;

    ProfilJdbc(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<ProfilTravailleur> trouver(UUID id) {
        var metiers = new HashSet<>(jdbc.sql("SELECT metier_id FROM travailleur_metier WHERE utilisateur_id = ?")
                .param(id).query(UUID.class).list());
        var plages = jdbc.sql("SELECT jour, debut, fin FROM disponibilite WHERE utilisateur_id = ? ORDER BY jour, debut")
                .param(id)
                .query((rs, n) -> new Disponibilite(DayOfWeek.of(rs.getInt("jour")),
                        rs.getObject("debut", LocalTime.class), rs.getObject("fin", LocalTime.class)))
                .list();
        return jdbc.sql("SELECT * FROM profil_travailleur WHERE utilisateur_id = ?").param(id)
                .query((rs, n) -> new ProfilTravailleur(id, rs.getObject("date_naissance", LocalDate.class),
                        rs.getObject("quartier_id", UUID.class), metiers, plages,
                        StatutVerification.valueOf(rs.getString("statut_verification"))))
                .optional();
    }

    @Override
    @Transactional
    public void enregistrer(ProfilTravailleur p) {
        jdbc.sql("""
                INSERT INTO profil_travailleur VALUES (?, ?, ?, ?)
                ON CONFLICT (utilisateur_id) DO UPDATE SET date_naissance = EXCLUDED.date_naissance,
                quartier_id = EXCLUDED.quartier_id, statut_verification = EXCLUDED.statut_verification""")
            .params(p.utilisateurId(), p.dateNaissance(), p.quartierId(), p.statut().name()).update();
        jdbc.sql("DELETE FROM travailleur_metier WHERE utilisateur_id = ?").param(p.utilisateurId()).update();
        jdbc.sql("DELETE FROM disponibilite WHERE utilisateur_id = ?").param(p.utilisateurId()).update();
        for (UUID metier : p.metierIds())
            jdbc.sql("INSERT INTO travailleur_metier VALUES (?, ?)").params(p.utilisateurId(), metier).update();
        for (Disponibilite d : p.disponibilites())
            jdbc.sql("INSERT INTO disponibilite VALUES (?, ?, ?, ?)")
                .params(p.utilisateurId(), d.jour().getValue(), d.debut(), d.fin()).update();
    }
}
