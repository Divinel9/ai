package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import net.minecraft.util.math.BlockPos;

public final class MemoryReferenceDialogueSkill extends AbstractSkill {
    public static final int MEMORY_SEARCH_RADIUS = 32;

    public MemoryReferenceDialogueSkill() {
        super("memory_reference_dialogue", "skill:dialogue:memory_reference", SkillCategory.DIALOGUE, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        BlockPos anchor = context.targetPos() == null ? companion.getBlockPos() : context.targetPos();
        MemoryEvent memory = companion.getMemorySystem().findNearby(anchor, MEMORY_SEARCH_RADIUS, "").stream().findFirst().orElse(null);
        String fallback = memory == null ? "dialogue:skill:memory_reference:none" : "dialogue:skill:memory_reference";
        emitDialogue(companion, "proactive_memory_recall", fallback);
        return output("dialogue:skill:memory_reference", startedAt, mapOutput("found", memory != null));
    }
}
