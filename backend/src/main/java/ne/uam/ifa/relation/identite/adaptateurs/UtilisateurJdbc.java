package ne.uam.ifa.relation.identite.adaptateurs;

import java.util.Optional;
import java.util.UUID;
import ne.uam.ifa.relation.identite.application.UtilisateurRepository;
import ne.uam.ifa.relation.identite.domaine.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class UtilisateurJdbc implements UtilisateurRepository {
    private final JdbcClient jdbc;

    UtilisateurJdbc(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<Utilisateur> trouverParTelephone(NumeroTelephone telephone) {
        return jdbc.sql("""
                SELECT u.id, u.statut, u.code_secret_hache, r.role
                FROM utilisateur u JOIN utilisateur_role r ON r.utilisateur_id = u.id
                WHERE u.telephone = ? LIMIT 1""")
            .param(telephone.valeur())
            .query((rs, n) -> Utilisateur.reconstituer(rs.getObject("id", UUID.class), telephone,
                    Role.valueOf(rs.getString("role")), StatutCompte.valueOf(rs.getString("statut")),
                    rs.getString("code_secret_hache")))
            .optional();
    }

    @Override
    @Transactional // le compte et son rôle sont enregistrés ensemble
    public void enregistrer(Utilisateur u) {
        jdbc.sql("""
                INSERT INTO utilisateur (id, telephone, code_secret_hache, statut) VALUES (?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE
                SET code_secret_hache = EXCLUDED.code_secret_hache, statut = EXCLUDED.statut""")
            .params(u.id(), u.telephone().valeur(), u.codeSecretHache(), u.statut().name())
            .update();
        jdbc.sql("INSERT INTO utilisateur_role VALUES (?, ?) ON CONFLICT DO NOTHING")
            .params(u.id(), u.role().name())
            .update();
    }
}
