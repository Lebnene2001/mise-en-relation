package ne.uam.ifa.relation.administration;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class JournalController {
    private final JournalAudit journal;

    JournalController(JournalAudit journal) { this.journal = journal; }

    @GetMapping("/api/admin/journal")
    List<JournalAudit.Entree> consulter() { return journal.dernieres(); }
}
