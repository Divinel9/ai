package dev.aicompanion.mod.relationship;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RelationshipEventLogger {
    private static final int MAX_EVENTS = 50;
    static final int MAX_RELATIONSHIP_LOG = 200;
    static final String EVENT_GIFT = "rel.gift";
    static final String EVENT_COMBAT = "rel.combat";
    static final String EVENT_BETRAYAL = "rel.betrayal";

    private final List<RelationshipEvent> events = new ArrayList<>();

    public void log(String eventType, int trustBefore, int trustAfter, int familiarityBefore, int familiarityAfter) {
        if (this.events.size() >= MAX_EVENTS) {
            this.events.remove(0);
        }
        this.events.add(new RelationshipEvent(eventType, trustBefore, trustAfter, familiarityBefore, familiarityAfter));
    }

    public void logFromState(String eventType, RelationshipState before, RelationshipState after) {
        log(eventType, before.trust(), after.trust(), before.familiarity(), after.familiarity());
    }

    public List<RelationshipEvent> getRecentEvents(int count) {
        int start = Math.max(0, this.events.size() - count);
        return Collections.unmodifiableList(this.events.subList(start, this.events.size()));
    }

    public int eventCount() {
        return this.events.size();
    }

    public void logRelationshipEvent(String eventType, double trustBefore, double trustAfter, long gameTick) {
        if (this.events.size() >= MAX_RELATIONSHIP_LOG) {
            this.events.remove(0);
        }
        this.events.add(new RelationshipEvent(eventType, (int) Math.round(trustBefore), (int) Math.round(trustAfter), 0, 0, gameTick));
    }

    public record RelationshipEvent(String eventType, int trustBefore, int trustAfter,
                                    int familiarityBefore, int familiarityAfter, long gameTick) {
        public RelationshipEvent(String eventType, int trustBefore, int trustAfter, int familiarityBefore, int familiarityAfter) {
            this(eventType, trustBefore, trustAfter, familiarityBefore, familiarityAfter, 0L);
        }
    }
}
