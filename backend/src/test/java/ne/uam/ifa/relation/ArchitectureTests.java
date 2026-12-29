package ne.uam.ifa.relation;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Vérifie les frontières entre les modules de l'application. */
class ArchitectureTests {

    @Test
    void lesModulesRespectentLeursFrontieres() {
        ApplicationModules modules = ApplicationModules.of(BackendApplication.class);
        modules.forEach(System.out::println); // liste les modules détectés
        modules.verify(); // échoue en cas de cycle ou d'accès interdit
    }
}
