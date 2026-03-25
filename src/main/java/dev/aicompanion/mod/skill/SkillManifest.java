package dev.aicompanion.mod.skill;

import java.util.EnumSet;
import java.util.List;

/**
 * Immutable execution contract for a skill.
 * Declares resource lanes, timing, preconditions, postconditions, and failure modes.
 */
public record SkillManifest(
    String name,
    EnumSet<ControlLane> controls,
    int timeoutTicks,
    InterruptPolicy interruptPolicy,
    List<Precondition> preconditions,
    List<Postcondition> postconditions,
    ProgressProbe progressProbe,
    List<FailureCode> knownFailures,
    boolean visibleInPrompt
) {
    public static Builder builder(String name) { return new Builder(name); }

    public static final class Builder {
        private final String name;
        private EnumSet<ControlLane> controls = EnumSet.noneOf(ControlLane.class);
        private int timeoutTicks = 1200;
        private InterruptPolicy interruptPolicy = InterruptPolicy.SAFE_CANCEL;
        private List<Precondition> preconditions = List.of();
        private List<Postcondition> postconditions = List.of();
        private ProgressProbe progressProbe = ProgressProbe.NONE;
        private List<FailureCode> knownFailures = List.of();
        private boolean visibleInPrompt = true;

        Builder(String name) { this.name = name; }

        public Builder controls(ControlLane... lanes) {
            this.controls = lanes.length == 0
                ? EnumSet.noneOf(ControlLane.class)
                : EnumSet.of(lanes[0], lanes);
            return this;
        }

        public Builder timeoutTicks(int t) { this.timeoutTicks = t; return this; }
        public Builder interruptPolicy(InterruptPolicy p) { this.interruptPolicy = p; return this; }
        public Builder preconditions(Precondition... p) { this.preconditions = List.of(p); return this; }
        public Builder postconditions(Postcondition... p) { this.postconditions = List.of(p); return this; }
        public Builder progressProbe(ProgressProbe p) { this.progressProbe = p; return this; }
        public Builder knownFailures(FailureCode... f) { this.knownFailures = List.of(f); return this; }
        public Builder visibleInPrompt(boolean v) { this.visibleInPrompt = v; return this; }

        public SkillManifest build() {
            return new SkillManifest(
                name, controls, timeoutTicks, interruptPolicy,
                preconditions, postconditions, progressProbe,
                knownFailures, visibleInPrompt
            );
        }
    }
}
