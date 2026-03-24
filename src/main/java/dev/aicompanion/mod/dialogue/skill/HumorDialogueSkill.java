package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class HumorDialogueSkill extends AbstractSkill {
    public static final int HUMOR_COOLDOWN_MINUTES = 10;
    private static final long COOLDOWN_TICKS = HUMOR_COOLDOWN_MINUTES * 20L * 60L;
    private static final Map<UUID, Long> LAST_USED = new LinkedHashMap<>();

    public HumorDialogueSkill() {
        super("humor_dialogue", "skill:dialogue:humor", SkillCategory.DIALOGUE, 1);
    }

    @Override
    public long cooldownTicks() {
        return COOLDOWN_TICKS;
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        UUID uuid = companion.getUuid();
        long now = companion.getWorld().getTime();
        long last = LAST_USED.getOrDefault(uuid, Long.MIN_VALUE);
        if (now - last < COOLDOWN_TICKS) {
            return failure("dialogue:skill:humor:cooldown", startedAt, "cooldown");
        }
        LAST_USED.put(uuid, now);
        String humorType = context.stringParam("humor_type", "idle");
        emitDialogue(companion, "humor_" + humorType, "dialogue:skill:humor");
        return output("dialogue:skill:humor", startedAt, mapOutput("humor_type", humorType));
    }
}
