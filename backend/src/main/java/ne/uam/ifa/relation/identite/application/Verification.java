package ne.uam.ifa.relation.identite.application;

import java.time.Instant;
import ne.uam.ifa.relation.identite.domaine.NumeroTelephone;

/** Code SMS en attente de confirmation (seule son empreinte est gardée). */
public record Verification(NumeroTelephone telephone, String codeHache,
                           Instant expiration, int essaisRestants) { }
