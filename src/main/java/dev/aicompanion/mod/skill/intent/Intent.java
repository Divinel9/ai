package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;

import java.util.Objects;
import java.util.UUID;

/**
 * IntentArena에서 경쟁하는 의도 단위.
 * Immutable snapshot — 상태 변경은 새 인스턴스 생성.
 */
public final class Intent {

    private final UUID id;
    private final IntentType type;
    private IntentState state;
    private final String description;
    private final String skillName;
    private final String args;
    private final GoalCategory goalCategory;
    private final ControlArbiter.Priority priority;
    private IntentScore score;
    private final long createdTick;
    private long lastUpdatedTick;
    private final long expirationTick;
    private String dropReason;
    private int attemptCount;

    // Player-specific fields
    private final String originalText;

    // Reactive-specific fields
    private final String threatType;
    private final float threatLevel;

    // Commitment-specific fields
    private final String promiseId;

    // Autonomous-specific fields
    private final String generationReason;

    private Intent(Builder b) {
        this.id = b.id != null ? b.id : UUID.randomUUID();
        this.type = Objects.requireNonNull(b.type, "type required");
        this.state = IntentState.CREATED;
        this.description = b.description != null ? b.description : "";
        this.skillName = b.skillName;
        this.args = b.args;
        this.goalCategory = b.goalCategory;
        this.priority = b.priority != null ? b.priority : ControlArbiter.Priority.TASK;
        this.score = b.score != null ? b.score : IntentScore.zero();
        this.createdTick = b.createdTick;
        this.lastUpdatedTick = b.createdTick;
        this.expirationTick = b.expirationTick > 0 ? b.expirationTick : b.createdTick + 6000; // 기본 5분
        this.originalText = b.originalText;
        this.threatType = b.threatType;
        this.threatLevel = b.threatLevel;
        this.promiseId = b.promiseId;
        this.generationReason = b.generationReason;
        this.attemptCount = 0;
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public UUID id() { return id; }
    public IntentType type() { return type; }
    public IntentState state() { return state; }
    public String description() { return description; }
    public String skillName() { return skillName; }
    public String args() { return args; }
    public GoalCategory goalCategory() { return goalCategory; }
    public ControlArbiter.Priority priority() { return priority; }
    public IntentScore score() { return score; }
    public long createdTick() { return createdTick; }
    public long lastUpdatedTick() { return lastUpdatedTick; }
    public long expirationTick() { return expirationTick; }
    public String dropReason() { return dropReason; }
    public int attemptCount() { return attemptCount; }
    public String originalText() { return originalText; }
    public String threatType() { return threatType; }
    public float threatLevel() { return threatLevel; }
    public String promiseId() { return promiseId; }
    public String generationReason() { return generationReason; }

    // ── State transitions ────────────────────────────────────────────────

    public void select(long tick) {
        this.state = IntentState.SELECTED;
        this.lastUpdatedTick = tick;
        this.attemptCount++;
    }

    public void suspend(long tick, String reason) {
        this.state = IntentState.SUSPENDED;
        this.lastUpdatedTick = tick;
        this.dropReason = reason;
    }

    public void resume(long tick) {
        this.state = IntentState.RESUMED;
        this.lastUpdatedTick = tick;
    }

    public void drop(long tick, String reason) {
        this.state = IntentState.DROPPED;
        this.lastUpdatedTick = tick;
        this.dropReason = reason;
    }

    public void expire(long tick) {
        this.state = IntentState.EXPIRED;
        this.lastUpdatedTick = tick;
        this.dropReason = "expired";
    }

    public void complete(long tick) {
        this.state = IntentState.COMPLETED;
        this.lastUpdatedTick = tick;
    }

    public void updateScore(IntentScore newScore, long tick) {
        this.score = newScore;
        this.lastUpdatedTick = tick;
    }

    public boolean isExpired(long currentTick) {
        return currentTick >= expirationTick;
    }

    public boolean isActive() {
        return state == IntentState.CREATED
                || state == IntentState.SELECTED
                || state == IntentState.RESUMED;
    }

    public boolean isTerminal() {
        return state == IntentState.DROPPED
                || state == IntentState.EXPIRED
                || state == IntentState.COMPLETED;
    }

    /**
     * 두 intent가 같은 목표를 가리키는지 (중복 병합용).
     * 같은 skillName + 같은 goalCategory면 중복으로 판단.
     */
    public boolean isDuplicateOf(Intent other) {
        if (other == null) return false;
        if (this.skillName != null && this.skillName.equals(other.skillName)) {
            return this.goalCategory == other.goalCategory;
        }
        return false;
    }

    @Override
    public String toString() {
        return String.format("Intent{%s/%s skill=%s state=%s score=%.2f}",
                type, goalCategory, skillName, state, score.aggregate());
    }

    // ── Builder ──────────────────────────────────────────────────────────

    public static Builder builder(IntentType type) {
        return new Builder(type);
    }

    public static final class Builder {
        private final IntentType type;
        private UUID id;
        private String description;
        private String skillName;
        private String args;
        private GoalCategory goalCategory;
        private ControlArbiter.Priority priority;
        private IntentScore score;
        private long createdTick;
        private long expirationTick;
        private String originalText;
        private String threatType;
        private float threatLevel;
        private String promiseId;
        private String generationReason;

        private Builder(IntentType type) { this.type = type; }

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder description(String d) { this.description = d; return this; }
        public Builder skillName(String s) { this.skillName = s; return this; }
        public Builder args(String a) { this.args = a; return this; }
        public Builder goalCategory(GoalCategory g) { this.goalCategory = g; return this; }
        public Builder priority(ControlArbiter.Priority p) { this.priority = p; return this; }
        public Builder score(IntentScore s) { this.score = s; return this; }
        public Builder createdTick(long t) { this.createdTick = t; return this; }
        public Builder expirationTick(long t) { this.expirationTick = t; return this; }
        public Builder originalText(String t) { this.originalText = t; return this; }
        public Builder threatType(String t) { this.threatType = t; return this; }
        public Builder threatLevel(float l) { this.threatLevel = l; return this; }
        public Builder promiseId(String p) { this.promiseId = p; return this; }
        public Builder generationReason(String r) { this.generationReason = r; return this; }

        public Intent build() { return new Intent(this); }
    }
}
