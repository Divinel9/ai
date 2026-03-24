package dev.aicompanion.mod.observation;

import java.util.List;

public record PlayerActionRecognizer(String primaryAction, int intensity, boolean hostileAction) {
    public static PlayerActionRecognizer recognize(List<String> actionHints) {
        List<String> safeHints = actionHints == null ? List.of() : List.copyOf(actionHints);
        String primary = ObservationRound2Support.dominant(safeHints);
        int intensity = Math.max(0, Math.min(100, safeHints.size() * 15));
        boolean hostile = ObservationRound2Support.hasAny(safeHints, "attack", "hit", "shoot");
        return new PlayerActionRecognizer(primary, intensity, hostile);
    }

    public String statusCode() {
        return "observation:player_action:primary=" + this.primaryAction + ":intensity=" + this.intensity + ":hostile=" + this.hostileAction;
    }

    public String summary() {
        return "primary=" + this.primaryAction + ",intensity=" + this.intensity;
    }
}
