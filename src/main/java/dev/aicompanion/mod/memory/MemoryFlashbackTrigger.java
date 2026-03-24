package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class MemoryFlashbackTrigger {
    private static final double LOCATION_TRIGGER_RADIUS = 16.0D;
    private static final int MAX_FLASHBACKS = 5;
    private static final int MIN_IMPORTANCE_FOR_FLASHBACK = 4;
    private static final long MIN_AGE_TICKS = 6000L;

    private final MemorySystem memorySystem;

    public MemoryFlashbackTrigger(MemorySystem memorySystem) {
        this.memorySystem = memorySystem;
    }

    public List<MemoryEvent> triggerByLocation(BlockPos currentPos, long currentGameTime) {
        try {
            List<MemoryEvent> memories = memorySystem.getRecentMemories(512);
            List<MemoryEvent> candidates = new ArrayList<>();
            for (MemoryEvent event : memories) {
                if (event.position() == null) {
                    continue;
                }
                double dist = Math.sqrt(currentPos.getSquaredDistance(event.position()));
                long age = currentGameTime - event.gameTime();
                if (dist <= LOCATION_TRIGGER_RADIUS
                        && age >= MIN_AGE_TICKS
                        && event.importance() >= MIN_IMPORTANCE_FOR_FLASHBACK) {
                    candidates.add(event);
                }
            }
            candidates.sort(Comparator.comparingInt(MemoryEvent::importance).reversed());
            return candidates.subList(0, Math.min(MAX_FLASHBACKS, candidates.size()));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryFlashbackTrigger.triggerByLocation failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<MemoryEvent> triggerBySituation(MemoryEventType currentSituation, long currentGameTime) {
        try {
            List<MemoryEvent> memories = memorySystem.getRecentMemories(512);
            List<MemoryEvent> candidates = new ArrayList<>();
            for (MemoryEvent event : memories) {
                long age = currentGameTime - event.gameTime();
                if (event.type() == currentSituation
                        && age >= MIN_AGE_TICKS
                        && event.importance() >= MIN_IMPORTANCE_FOR_FLASHBACK) {
                    candidates.add(event);
                }
            }
            candidates.sort(Comparator.comparingInt(MemoryEvent::importance).reversed());
            return candidates.subList(0, Math.min(MAX_FLASHBACKS, candidates.size()));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryFlashbackTrigger.triggerBySituation failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<MemoryEvent> triggerByKeyword(String keyword, long currentGameTime) {
        try {
            String lower = keyword.toLowerCase(Locale.ROOT);
            List<MemoryEvent> memories = memorySystem.getRecentMemories(512);
            List<MemoryEvent> candidates = new ArrayList<>();
            for (MemoryEvent event : memories) {
                long age = currentGameTime - event.gameTime();
                if (age >= MIN_AGE_TICKS
                        && event.summary().toLowerCase(Locale.ROOT).contains(lower)
                        && event.importance() >= MIN_IMPORTANCE_FOR_FLASHBACK) {
                    candidates.add(event);
                }
            }
            candidates.sort(Comparator.comparingInt(MemoryEvent::importance).reversed());
            return candidates.subList(0, Math.min(MAX_FLASHBACKS, candidates.size()));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryFlashbackTrigger.triggerByKeyword failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<MemoryEvent> triggerByCombatContext(String mobType, long currentGameTime) {
        try {
            return triggerByKeyword(mobType, currentGameTime).stream()
                .filter(e -> e.type() == MemoryEventType.COMBAT || e.type() == MemoryEventType.HAZARD)
                .toList();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryFlashbackTrigger.triggerByCombatContext failed: {}", e.getMessage());
            return List.of();
        }
    }
}
