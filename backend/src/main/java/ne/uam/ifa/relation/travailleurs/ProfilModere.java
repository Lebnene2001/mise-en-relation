package ne.uam.ifa.relation.travailleurs;

import java.time.Instant;
import java.util.UUID;

/** Événement public : un administrateur a changé le statut d'un profil. */
public record ProfilModere(UUID auteurId, UUID travailleurId, String statut, String motif, Instant date) { }
