package dev.aicompanion.mod.combat;

import java.util.ArrayList;
import java.util.List;

public final class CombatHighlightRecorder {
    static final String HIGHLIGHT_BOSS_KILL = "highlight.boss_kill";
    static final String HIGHLIGHT_STREAK = "highlight.kill_streak";
    static final String HIGHLIGHT_CLOSE_CALL = "highlight.close_call";
    static final int MAX_HIGHLIGHTS = 50;

    private final List<Highlight> highlights = new ArrayList<>();

    public void recordHighlight(String highlightType, String details, long gameTick) {
        this.highlights.add(new Highlight(highlightType == null ? HIGHLIGHT_CLOSE_CALL : highlightType, details == null ? "combat.highlight.none" : details, Math.max(0L, gameTick)));
        while (this.highlights.size() > MAX_HIGHLIGHTS) {
            this.highlights.remove(0);
        }
    }

    public Highlight getRandomHighlight() {
        return this.highlights.isEmpty() ? null : this.highlights.get(this.highlights.size() - 1);
    }

    public List<Highlight> getHighlights() {
        return List.copyOf(this.highlights);
    }

    public record Highlight(String highlightType, String details, long gameTick) {
    }
}
