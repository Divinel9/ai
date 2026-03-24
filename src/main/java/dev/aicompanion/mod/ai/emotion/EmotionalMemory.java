package dev.aicompanion.mod.ai.emotion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class EmotionalMemory {
    static final int MAX_EMOTIONAL_MEMORIES = 100;
    static final long EMOTIONAL_MEMORY_EXPIRE_TICKS = 144000L;
    static final int ASSOCIATION_RADIUS = 20;

    private final List<EmotionalTriggerRecord> records = new ArrayList<>();

    public void recordEmotionalTrigger(EmotionState emotion, String triggerType, BlockPos location) {
        if (location == null) {
            return;
        }
        this.records.add(new EmotionalTriggerRecord(emotion == null ? EmotionState.CALM : emotion, triggerType == null ? "emotion.trigger.unknown" : triggerType, location, 0L));
        while (this.records.size() > MAX_EMOTIONAL_MEMORIES) {
            this.records.remove(0);
        }
    }

    public EmotionState getEmotionalAssociation(BlockPos location) {
        if (location == null) {
            return EmotionState.CALM;
        }
        for (int i = this.records.size() - 1; i >= 0; i--) {
            EmotionalTriggerRecord record = this.records.get(i);
            if (record.location().isWithinDistance(location, ASSOCIATION_RADIUS)) {
                return record.emotion();
            }
        }
        return EmotionState.CALM;
    }

    public List<EmotionalTriggerRecord> getRecords() {
        return List.copyOf(this.records);
    }

    public record EmotionalTriggerRecord(EmotionState emotion, String triggerType, BlockPos location, long tick) {
    }
}
