package ne.uam.ifa.relation;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(BaseDeTest.class)
class BackendApplicationTests {
    @Test
    void contextLoads() { }
}
