package ne.uam.ifa.relation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import ne.uam.ifa.relation.identite.application.TentativeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(BaseDeTest.class)
class TentativeJdbcIntegrationTest {
    @Autowired JdbcClient jdbc;
    @Autowired TentativeRepository tentatives;

    @Test
    void desEssaisSimultanesSontTousComptes() throws Exception {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO utilisateur (id, telephone, statut) VALUES (?, '+22792000000', 'ACTIF')")
                .param(id).update();
        Instant now = Instant.now();
        try (var fils = Executors.newFixedThreadPool(8)) {
            var taches = IntStream.range(0, 20)
                    .<Callable<Integer>>mapToObj(i -> () -> tentatives.compterEssai(id, now, now.plusSeconds(900), 5))
                    .toList();
            var rangs = fils.invokeAll(taches).stream().map(Future::resultNow).sorted().toList();
            assertThat(rangs).containsExactlyElementsOf(IntStream.rangeClosed(1, 20).boxed().toList());
        }
    }
}
