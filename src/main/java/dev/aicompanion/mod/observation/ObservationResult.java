package dev.aicompanion.mod.observation;

import net.minecraft.util.math.BlockPos;

/**
 * A single observation result from an {@link EnvironmentObserver}.
 *
 * @param type        category string (e.g. "hostile", "ore", "village", "animal", "dark_spot", "portal")
 * @param description human-readable description (e.g. "zombie at 10,64,-30")
 * @param priority    importance score; higher = more important
 * @param location    world position of the observed thing, or null if area-wide
 */
public record ObservationResult(
    String type,
    String description,
    int priority,
    BlockPos location
) {}
