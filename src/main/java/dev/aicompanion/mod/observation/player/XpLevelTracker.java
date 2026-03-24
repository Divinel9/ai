package dev.aicompanion.mod.observation.player;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;

public final class XpLevelTracker {
    public static final int XP_GAIN_NOTIFICATION_THRESHOLD = 5;

    private final Map<UUID, XpSnapshot> previousByPlayer = new LinkedHashMap<>();

    public XpDelta trackXp(PlayerEntity player) {
        if (player == null) {
            return new XpDelta(0, 0, false, false);
        }
        XpSnapshot current = new XpSnapshot(player.experienceLevel, player.totalExperience);
        XpSnapshot previous = this.previousByPlayer.getOrDefault(player.getUuid(), current);
        this.previousByPlayer.put(player.getUuid(), current);
        return trackXp(previous.level(), previous.total(), current.level(), current.total());
    }

    static XpDelta trackXp(int previousLevel, int previousTotal, int currentLevel, int currentTotal) {
        int levelDelta = currentLevel - previousLevel;
        int totalDelta = currentTotal - previousTotal;
        return new XpDelta(
            levelDelta,
            totalDelta,
            levelDelta > 0,
            totalDelta >= XP_GAIN_NOTIFICATION_THRESHOLD
        );
    }

    private record XpSnapshot(int level, int total) {}

    public record XpDelta(int levelDelta, int totalXpDelta, boolean leveledUp, boolean notifyGain) {}
}
