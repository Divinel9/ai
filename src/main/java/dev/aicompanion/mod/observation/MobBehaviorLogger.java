package dev.aicompanion.mod.observation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

public final class MobBehaviorLogger {
    private static final int MAX_LOG_SIZE = 50;
    private final Deque<String> behaviorLog = new ArrayDeque<>();

    public String observe(List<MobEvent> events) {
        try {
            if (events == null || events.isEmpty()) {
                return statusCode("idle", "none");
            }
            String lastBehavior = "none";
            for (MobEvent event : events) {
                if (event == null) {
                    continue;
                }
                String entry = event.mobType().toLowerCase(Locale.ROOT) + ":" + event.behavior().toLowerCase(Locale.ROOT);
                this.behaviorLog.addLast(entry);
                if (this.behaviorLog.size() > MAX_LOG_SIZE) {
                    this.behaviorLog.removeFirst();
                }
                lastBehavior = entry;
            }
            return statusCode("logged", lastBehavior);
        } catch (Exception e) {
            return statusCode("error", "none");
        }
    }

    public int getLogSize() {
        return this.behaviorLog.size();
    }

    public List<String> getRecentLogs(int count) {
        return this.behaviorLog.stream()
            .skip(Math.max(0, this.behaviorLog.size() - count))
            .toList();
    }

    public String statusCode(String state, String lastBehavior) {
        return "observation:mob_behavior:state=" + state
            + ":last=" + lastBehavior
            + ":log_size=" + this.behaviorLog.size();
    }

    public record MobEvent(String mobType, String behavior) {
        public MobEvent {
            mobType = mobType == null ? "unknown" : mobType;
            behavior = behavior == null ? "unknown" : behavior;
        }
    }
}
