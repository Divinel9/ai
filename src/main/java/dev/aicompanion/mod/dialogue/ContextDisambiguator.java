package dev.aicompanion.mod.dialogue;

public final class ContextDisambiguator {
    public Disambiguation disambiguate(String term, String priorIntent, boolean targetVisible, boolean inventoryOpen) {
        String resolved = term == null ? "" : term.trim().toLowerCase();
        String prior = priorIntent == null ? "" : priorIntent.trim().toLowerCase();
        String decision;
        if ("home".equals(resolved)) {
            decision = prior.contains("navigation") || !inventoryOpen ? "navigation:home" : "storage:home_slot";
        } else if ("bow".equals(resolved)) {
            decision = targetVisible ? "combat:bow" : "inventory:bow";
        } else {
            decision = prior.isBlank() ? resolved : prior + ":" + resolved;
        }
        return new Disambiguation(decision, !decision.equals(resolved));
    }

    public record Disambiguation(String decision, boolean contextUsed) {
    }
}
