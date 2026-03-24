package dev.aicompanion.mod.ai.emotion;

import net.minecraft.util.math.BlockPos;

public final class EmotionMemoryLink {
    private final EmotionalMemory emotionalMemory = new EmotionalMemory();

    public MemoryAssociation link(BlockPos location, EmotionState emotion, String trigger, long tick) {
        this.emotionalMemory.recordEmotionalTrigger(emotion, trigger, location);
        EmotionState associated = this.emotionalMemory.getEmotionalAssociation(location);
        return new MemoryAssociation(location == null ? BlockPos.ORIGIN : location, associated, tick);
    }

    public EmotionState recall(BlockPos location) {
        return this.emotionalMemory.getEmotionalAssociation(location);
    }

    public record MemoryAssociation(BlockPos location, EmotionState emotion, long tick) {
    }
}
