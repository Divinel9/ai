package dev.aicompanion.mod.dialogue.verify;

import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import java.util.LinkedHashMap;
import java.util.Map;

public final class VerificationContext {
    private final String skillName;
    private final SkillCategory category;
    private final long durationTicks;
    private final int hostilesBefore;
    private final int hostilesAfter;
    private final double companionHealthBefore;
    private final double companionHealthAfter;
    private final double playerHealthBefore;
    private final double playerHealthAfter;
    private final int resourcesConsumed;
    private final int arrowHits;
    private final boolean targetEliminated;
    private final boolean targetExploded;
    private final boolean shieldUsed;
    private final boolean bossFight;
    private final boolean companionDied;
    private final boolean playerMovedAfterWarning;
    private final boolean dialogueContinued;
    private final boolean topicShifted;
    private final String playerMessage;
    private final String playerReply;
    private final long responseDelayTicks;
    private final String environment;
    private final Map<String, Object> metadata;

    private VerificationContext(Builder builder) {
        this.skillName = builder.skillName;
        this.category = builder.category;
        this.durationTicks = Math.max(0L, builder.durationTicks);
        this.hostilesBefore = Math.max(0, builder.hostilesBefore);
        this.hostilesAfter = Math.max(0, builder.hostilesAfter);
        this.companionHealthBefore = Math.max(0.0D, builder.companionHealthBefore);
        this.companionHealthAfter = Math.max(0.0D, builder.companionHealthAfter);
        this.playerHealthBefore = Math.max(0.0D, builder.playerHealthBefore);
        this.playerHealthAfter = Math.max(0.0D, builder.playerHealthAfter);
        this.resourcesConsumed = Math.max(0, builder.resourcesConsumed);
        this.arrowHits = Math.max(0, builder.arrowHits);
        this.targetEliminated = builder.targetEliminated;
        this.targetExploded = builder.targetExploded;
        this.shieldUsed = builder.shieldUsed;
        this.bossFight = builder.bossFight;
        this.companionDied = builder.companionDied;
        this.playerMovedAfterWarning = builder.playerMovedAfterWarning;
        this.dialogueContinued = builder.dialogueContinued;
        this.topicShifted = builder.topicShifted;
        this.playerMessage = builder.playerMessage == null ? "" : builder.playerMessage;
        this.playerReply = builder.playerReply == null ? "" : builder.playerReply;
        this.responseDelayTicks = Math.max(0L, builder.responseDelayTicks);
        this.environment = builder.environment == null ? "" : builder.environment;
        this.metadata = Map.copyOf(new LinkedHashMap<>(builder.metadata));
    }

    public static Builder builder() {
        return new Builder();
    }

    public String skillName() { return this.skillName; }
    public SkillCategory category() { return this.category; }
    public long durationTicks() { return this.durationTicks; }
    public int hostilesBefore() { return this.hostilesBefore; }
    public int hostilesAfter() { return this.hostilesAfter; }
    public double companionHealthBefore() { return this.companionHealthBefore; }
    public double companionHealthAfter() { return this.companionHealthAfter; }
    public double playerHealthBefore() { return this.playerHealthBefore; }
    public double playerHealthAfter() { return this.playerHealthAfter; }
    public int resourcesConsumed() { return this.resourcesConsumed; }
    public int arrowHits() { return this.arrowHits; }
    public boolean targetEliminated() { return this.targetEliminated; }
    public boolean targetExploded() { return this.targetExploded; }
    public boolean shieldUsed() { return this.shieldUsed; }
    public boolean bossFight() { return this.bossFight; }
    public boolean companionDied() { return this.companionDied; }
    public boolean playerMovedAfterWarning() { return this.playerMovedAfterWarning; }
    public boolean dialogueContinued() { return this.dialogueContinued; }
    public boolean topicShifted() { return this.topicShifted; }
    public String playerMessage() { return this.playerMessage; }
    public String playerReply() { return this.playerReply; }
    public long responseDelayTicks() { return this.responseDelayTicks; }
    public String environment() { return this.environment; }
    public Map<String, Object> metadata() { return this.metadata; }

    public double companionHealthRatio() {
        return this.companionHealthBefore <= 0.0D ? 1.0D : this.companionHealthAfter / this.companionHealthBefore;
    }

    public double allyDamageRatio() {
        double companionLoss = Math.max(0.0D, this.companionHealthBefore - this.companionHealthAfter);
        double playerLoss = Math.max(0.0D, this.playerHealthBefore - this.playerHealthAfter);
        double baseline = Math.max(1.0D, this.companionHealthBefore + this.playerHealthBefore);
        return (companionLoss + playerLoss) / baseline;
    }

    public static final class Builder {
        private String skillName = "";
        private SkillCategory category = SkillCategory.UTILITY;
        private long durationTicks;
        private int hostilesBefore;
        private int hostilesAfter;
        private double companionHealthBefore;
        private double companionHealthAfter;
        private double playerHealthBefore;
        private double playerHealthAfter;
        private int resourcesConsumed;
        private int arrowHits;
        private boolean targetEliminated;
        private boolean targetExploded;
        private boolean shieldUsed;
        private boolean bossFight;
        private boolean companionDied;
        private boolean playerMovedAfterWarning;
        private boolean dialogueContinued;
        private boolean topicShifted;
        private String playerMessage = "";
        private String playerReply = "";
        private long responseDelayTicks;
        private String environment = "";
        private final Map<String, Object> metadata = new LinkedHashMap<>();

        public Builder skillName(String value) { this.skillName = value == null ? "" : value; return this; }
        public Builder category(SkillCategory value) { this.category = value == null ? SkillCategory.UTILITY : value; return this; }
        public Builder durationTicks(long value) { this.durationTicks = value; return this; }
        public Builder hostilesBefore(int value) { this.hostilesBefore = value; return this; }
        public Builder hostilesAfter(int value) { this.hostilesAfter = value; return this; }
        public Builder companionHealthBefore(double value) { this.companionHealthBefore = value; return this; }
        public Builder companionHealthAfter(double value) { this.companionHealthAfter = value; return this; }
        public Builder playerHealthBefore(double value) { this.playerHealthBefore = value; return this; }
        public Builder playerHealthAfter(double value) { this.playerHealthAfter = value; return this; }
        public Builder resourcesConsumed(int value) { this.resourcesConsumed = value; return this; }
        public Builder arrowHits(int value) { this.arrowHits = value; return this; }
        public Builder targetEliminated(boolean value) { this.targetEliminated = value; return this; }
        public Builder targetExploded(boolean value) { this.targetExploded = value; return this; }
        public Builder shieldUsed(boolean value) { this.shieldUsed = value; return this; }
        public Builder bossFight(boolean value) { this.bossFight = value; return this; }
        public Builder companionDied(boolean value) { this.companionDied = value; return this; }
        public Builder playerMovedAfterWarning(boolean value) { this.playerMovedAfterWarning = value; return this; }
        public Builder dialogueContinued(boolean value) { this.dialogueContinued = value; return this; }
        public Builder topicShifted(boolean value) { this.topicShifted = value; return this; }
        public Builder playerMessage(String value) { this.playerMessage = value == null ? "" : value; return this; }
        public Builder playerReply(String value) { this.playerReply = value == null ? "" : value; return this; }
        public Builder responseDelayTicks(long value) { this.responseDelayTicks = value; return this; }
        public Builder environment(String value) { this.environment = value == null ? "" : value; return this; }
        public Builder metadata(String key, Object value) { if (key != null && !key.isBlank() && value != null) this.metadata.put(key, value); return this; }
        public VerificationContext build() { return new VerificationContext(this); }
    }
}
