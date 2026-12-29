package ne.uam.ifa.relation.identite.adaptateurs;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import ne.uam.ifa.relation.identite.application.*;
import ne.uam.ifa.relation.identite.domaine.NumeroTelephone;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class VerificationJdbc implements VerificationRepository {
    private final JdbcClient jdbc;

    VerificationJdbc(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<Verification> trouver(NumeroTelephone t) {
        return jdbc.sql("SELECT code_hache, expiration, essais_restants FROM verification WHERE telephone = ?")
            .param(t.valeur())
            .query((rs, n) -> new Verification(t, rs.getString("code_hache"),
                    rs.getObject("expiration", OffsetDateTime.class).toInstant(),
                    rs.getInt("essais_restants")))
            .optional();
    }

    @Override
    public void enregistrer(Verification v) {
        jdbc.sql("""
                INSERT INTO verification VALUES (?, ?, ?, ?)
                ON CONFLICT (telephone) DO UPDATE SET code_hache = EXCLUDED.code_hache,
                expiration = EXCLUDED.expiration, essais_restants = EXCLUDED.essais_restants""")
            .params(v.telephone().valeur(), v.codeHache(),
                    v.expiration().atOffset(ZoneOffset.UTC), v.essaisRestants())
            .update();
    }

    @Override
    public void supprimer(NumeroTelephone t) {
        jdbc.sql("DELETE FROM verification WHERE telephone = ?").param(t.valeur()).update();
    }
}
