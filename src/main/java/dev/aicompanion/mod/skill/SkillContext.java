package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.UUID;

/**
 * Immutable execution context passed to every skill tick.
 * Carries plan identity, source, target information, and arbitrary args/metadata.
 */
public record SkillContext(
    long planId,
    long commandSeq,
    SkillSource source,
    int priority,
    JsonObject args,

    UUID initiatorPlayerId,
    UUID targetEntityId,
    BlockPos targetPos,
    String targetDimension,

    String itemId,
    int itemCount,

    String structureId,
    Map<String, String> metadata
) {
    /** Compact constructor: normalises null metadata to an empty map to prevent NPE. */
    public SkillContext {
        metadata = metadata != null ? metadata : Map.of();
    }

    public boolean hasTargetPos() { return targetPos != null; }
    public boolean hasInitiator() { return initiatorPlayerId != null; }
    public boolean hasTargetEntity() { return targetEntityId != null; }

    /**
     * Creates a minimal context for legacy/backward-compatible usage.
     */
    public static SkillContext legacy() {
        return new SkillContext(
            0L, 0L, SkillSource.PLAYER_FAST_PATH, 0,
            new JsonObject(),
            null, null, null, null,
            null, 0,
            null, Map.of()
        );
    }

    /**
     * Creates a context for player-initiated fast-path commands.
     */
    public static SkillContext playerFastPath(UUID playerId, JsonObject args) {
        return new SkillContext(
            0L, 0L, SkillSource.PLAYER_FAST_PATH, 0,
            args != null ? args : new JsonObject(),
            playerId, null, null, null,
            null, 0,
            null, Map.of()
        );
    }
}
