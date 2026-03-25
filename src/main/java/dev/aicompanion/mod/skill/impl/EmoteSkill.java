package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;

/**
 * Plays an emote animation (wave, dance, sit, nod, etc.).
 */
public final class EmoteSkill implements Skill {
    private final String emoteName;
    private int ticksElapsed;
    private static final int EMOTE_DURATION_TICKS = 40;

    public EmoteSkill(String emoteName) {
        this.emoteName = emoteName;
    }

    @Override
    public String name() { return "emote"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("emote")
            .controls(ControlLane.EMOTE)
            .timeoutTicks(60)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        ticksElapsed++;
        if (ticksElapsed >= EMOTE_DURATION_TICKS) {
            return SkillResult.success("Emote played: " + emoteName);
        }
        return SkillResult.running("Playing emote: " + emoteName);
    }

    @Override
    public void cancel() {}
}
