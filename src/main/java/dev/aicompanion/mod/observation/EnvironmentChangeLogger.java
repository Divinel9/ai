package dev.aicompanion.mod.observation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

public final class EnvironmentChangeLogger {
    private static final int MAX_LOG_SIZE = 100;
    private final Deque<String> changeLog = new ArrayDeque<>();
    private int treeGrowthCount;
    private int cropMatureCount;
    private int fireSpreadCount;
    private int waterFlowCount;

    public String observe(List<EnvironmentChange> changes) {
        try {
            if (changes == null || changes.isEmpty()) {
                return statusCode("idle", "none");
            }
            String lastChange = "none";
            for (EnvironmentChange change : changes) {
                if (change == null) {
                    continue;
                }
                String type = change.type().toLowerCase(Locale.ROOT);
                switch (type) {
                    case "tree_grown" -> this.treeGrowthCount++;
                    case "crop_matured" -> this.cropMatureCount++;
                    case "fire_spread" -> this.fireSpreadCount++;
                    case "water_flow" -> this.waterFlowCount++;
                    default -> { /* other changes tracked in log */ }
                }
                String entry = type + "@" + change.x() + "," + change.y() + "," + change.z();
                this.changeLog.addLast(entry);
                if (this.changeLog.size() > MAX_LOG_SIZE) {
                    this.changeLog.removeFirst();
                }
                lastChange = type;
            }
            return statusCode("logged", lastChange);
        } catch (Exception e) {
            return statusCode("error", "none");
        }
    }

    public int getLogSize() {
        return this.changeLog.size();
    }

    public int getTreeGrowthCount() {
        return this.treeGrowthCount;
    }

    public int getCropMatureCount() {
        return this.cropMatureCount;
    }

    public int getFireSpreadCount() {
        return this.fireSpreadCount;
    }

    public String statusCode(String state, String lastChange) {
        return "observation:env_change:state=" + state
            + ":last=" + lastChange
            + ":trees=" + this.treeGrowthCount
            + ":crops=" + this.cropMatureCount
            + ":fires=" + this.fireSpreadCount
            + ":log_size=" + this.changeLog.size();
    }

    public record EnvironmentChange(String type, int x, int y, int z) {
        public EnvironmentChange {
            type = type == null ? "unknown" : type;
        }
    }
}
