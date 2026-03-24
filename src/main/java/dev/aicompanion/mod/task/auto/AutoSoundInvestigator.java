package dev.aicompanion.mod.task.auto;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class AutoSoundInvestigator {
    public static final float INVESTIGATE_CONFIDENCE_MIN = 0.5f;
    private static final Set<String> INVESTIGATE_SOUND_TYPES = Set.of("explosion", "lava", "door_break", "mob_ambient");

    public Optional<BlockPos> investigateSound(String soundType, BlockPos sourcePos, float confidence) {
        String normalized = soundType == null ? "" : soundType.trim().toLowerCase(Locale.ROOT);
        float safeConfidence = Math.max(0.0f, Math.min(1.0f, confidence));
        if (sourcePos == null || safeConfidence < INVESTIGATE_CONFIDENCE_MIN || !INVESTIGATE_SOUND_TYPES.contains(normalized)) {
            return Optional.empty();
        }
        return Optional.of(sourcePos.toImmutable());
    }
}
