package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class MemoryDreamProcessor {
    private static final double CONSOLIDATION_IMPORTANCE_BOOST = 1;
    private static final double TRIVIAL_THRESHOLD = 3;
    private static final double TRIVIAL_FADE_FACTOR = 0.5D;
    private static final int MAX_CONSOLIDATIONS = 50;

    private final MemoryForgettingCurve forgettingCurve;
    private long lastProcessTime;

    public MemoryDreamProcessor(MemoryForgettingCurve forgettingCurve) {
        this.forgettingCurve = forgettingCurve;
        this.lastProcessTime = 0L;
    }

    public DreamResult processSleep(List<MemoryEvent> memories, long currentGameTime) {
        try {
            List<MemoryEvent> strengthened = new ArrayList<>();
            List<MemoryEvent> faded = new ArrayList<>();
            List<MemoryEvent> consolidated = new ArrayList<>();

            int processCount = 0;
            for (MemoryEvent event : memories) {
                if (processCount >= MAX_CONSOLIDATIONS) {
                    break;
                }
                if (event.importance() >= 6) {
                    forgettingCurve.rehearse(event);
                    strengthened.add(event);
                } else if (event.importance() <= TRIVIAL_THRESHOLD) {
                    faded.add(event);
                } else {
                    consolidated.add(event);
                }
                processCount++;
            }

            lastProcessTime = currentGameTime;
            return new DreamResult(strengthened, faded, consolidated);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryDreamProcessor.processSleep failed: {}", e.getMessage());
            return new DreamResult(List.of(), List.of(), List.of());
        }
    }

    public List<MemoryEvent> getImportantUnsorted(List<MemoryEvent> memories) {
        try {
            List<MemoryEvent> important = new ArrayList<>();
            for (MemoryEvent event : memories) {
                if (event.importance() >= 6) {
                    important.add(event);
                }
            }
            return important;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryDreamProcessor.getImportantUnsorted failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<MemoryEvent> getTrivialForFading(List<MemoryEvent> memories, long currentGameTime) {
        try {
            List<MemoryEvent> trivial = new ArrayList<>();
            for (MemoryEvent event : memories) {
                if (event.importance() <= TRIVIAL_THRESHOLD
                        && forgettingCurve.computeRetention(event, currentGameTime) < 0.4D) {
                    trivial.add(event);
                }
            }
            return trivial;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryDreamProcessor.getTrivialForFading failed: {}", e.getMessage());
            return List.of();
        }
    }

    public boolean shouldProcess(long currentGameTime) {
        return currentGameTime - lastProcessTime >= 12000L;
    }

    public long getLastProcessTime() {
        return lastProcessTime;
    }

    public record DreamResult(
        List<MemoryEvent> strengthened,
        List<MemoryEvent> faded,
        List<MemoryEvent> consolidated
    ) {}
}
