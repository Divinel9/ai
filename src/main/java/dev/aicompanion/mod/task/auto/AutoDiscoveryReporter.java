package dev.aicompanion.mod.task.auto;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class AutoDiscoveryReporter {
    public static final int REPORT_COOLDOWN_TICKS = 200;
    private static final long GREETING_DELAY_TICKS = 40L;
    private static final int SUMMARY_MAX_EVENTS = 5;
    private static final int OFFLINE_EVENT_BUFFER_SIZE = 20;
    private static final String REPORT_PREFIX = "discovery";
    private final Map<DiscoveryType, Long> lastReportTickByType = new EnumMap<>(DiscoveryType.class);
    private final ArrayDeque<String> offlineEvents = new ArrayDeque<>();
    private long lastGreetingTick = Long.MIN_VALUE / 4L;

    public Optional<String> generateReport(DiscoveryType type, BlockPos location) {
        return generateReport(type, location, 0L);
    }

    Optional<String> generateReport(DiscoveryType type, BlockPos location, long gameTick) {
        if (type == null || location == null || isCoolingDown(type, gameTick)) {
            return Optional.empty();
        }
        lastReportTickByType.put(type, gameTick);
        rememberOfflineEvent(type.id() + "@"
            + location.getX() + ","
            + location.getY() + ","
            + location.getZ());
        return Optional.of(
            REPORT_PREFIX
                + ":"
                + type.id()
                + ":x="
                + location.getX()
                + ":y="
                + location.getY()
                + ":z="
                + location.getZ()
        );
    }

    private boolean isCoolingDown(DiscoveryType type, long gameTick) {
        long lastTick = lastReportTickByType.getOrDefault(type, Long.MIN_VALUE / 4L);
        return gameTick - lastTick < REPORT_COOLDOWN_TICKS;
    }

    public void rememberOfflineEvent(String event) {
        if (event == null || event.isBlank()) {
            return;
        }
        this.offlineEvents.addFirst(event);
        while (this.offlineEvents.size() > OFFLINE_EVENT_BUFFER_SIZE) {
            this.offlineEvents.removeLast();
        }
    }

    public Optional<String> generateLoginGreeting(String ownerName, long currentTick) {
        if (currentTick - this.lastGreetingTick < GREETING_DELAY_TICKS) {
            return Optional.empty();
        }
        this.lastGreetingTick = currentTick;
        return Optional.of("discovery:greeting:owner=" + (ownerName == null || ownerName.isBlank() ? "owner" : ownerName)
            + ":events=" + offlineSummary().size());
    }

    public List<String> offlineSummary() {
        return this.offlineEvents.stream().limit(SUMMARY_MAX_EVENTS).toList();
    }

    public enum DiscoveryType {
        VILLAGE("village"),
        STRUCTURE("structure"),
        ORE("ore"),
        DUNGEON("dungeon"),
        BIOME("biome");

        private final String id;

        DiscoveryType(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }
    }
}
