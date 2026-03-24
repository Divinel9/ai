package dev.aicompanion.mod.dialogue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class ProactiveReportTrigger {
    public static final long REPORT_COOLDOWN_TICKS = 600L;
    public static final long URGENT_REPORT_COOLDOWN_TICKS = 100L;
    public static final long HIGH_REPORT_COOLDOWN_TICKS = 300L;
    public static final long MEDIUM_REPORT_COOLDOWN_TICKS = 450L;
    public static final long INFORMATIONAL_COOLDOWN_TICKS = 1200L;
    public static final String CRITICAL_EVENTS = "combat_danger,player_low_health";
    private static final String LAST_REPORT_BY_TYPE_KEY = "LastReportByType";
    private static final String CONTEXT_MARKER = "{context}";
    private final Map<String, Long> lastReportByType = new LinkedHashMap<>();

    public boolean shouldReport(String eventType, long lastReportTick, long currentTick) {
        long cooldown = cooldownFor(eventType);
        return currentTick - lastReportTick >= cooldown;
    }

    public boolean shouldReport(String eventType, long currentTick) {
        String normalized = normalize(eventType);
        long lastReportTick = this.lastReportByType.getOrDefault(normalized, Long.MIN_VALUE / 4);
        if (!shouldReport(normalized, lastReportTick, currentTick)) {
            return false;
        }
        this.lastReportByType.put(normalized, currentTick);
        return true;
    }

    public ReportPriority getReportPriority(String eventType) {
        String normalized = normalize(eventType);
        if (List.of("combat_danger", "player_low_health").contains(normalized)) {
            return ReportPriority.CRITICAL;
        }
        if (List.of("rare_item", "biome_change", "structure_found").contains(normalized)) {
            return ReportPriority.INFORMATIONAL;
        }
        if (RegistryLexicon.matchesProactiveReportHigh(normalized)) {
            return ReportPriority.HIGH;
        }
        if (normalized.contains("task") || normalized.contains("status")) {
            return ReportPriority.MEDIUM;
        }
        return ReportPriority.LOW;
    }

    public String formatReport(String eventType, String contextCode) {
        String normalized = normalize(eventType);
        String fallback = "dialogue:report:type=" + normalized + ":context=" + sanitize(contextCode);
        String template = ResponseTemplateLoader.get("report." + normalized, fallback);
        return template.contains(CONTEXT_MARKER)
            ? template.replace(CONTEXT_MARKER, contextCode == null ? "" : contextCode)
            : template;
    }

    public boolean shouldSuppress(boolean inCombat, boolean sleeping) {
        return sleeping || inCombat;
    }

    public boolean shouldSuppress(String eventType, boolean inCombat, boolean sleeping) {
        if (sleeping) {
            return true;
        }
        return inCombat && getReportPriority(eventType) != ReportPriority.CRITICAL;
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound perType = new NbtCompound();
        this.lastReportByType.forEach(perType::putLong);
        nbt.put(LAST_REPORT_BY_TYPE_KEY, perType);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastReportByType.clear();
        if (!nbt.contains(LAST_REPORT_BY_TYPE_KEY)) {
            return;
        }
        NbtCompound perType = nbt.getCompound(LAST_REPORT_BY_TYPE_KEY);
        for (String key : perType.getKeys()) {
            this.lastReportByType.put(key, perType.getLong(key));
        }
    }

    private long cooldownFor(String eventType) {
        return switch (getReportPriority(eventType)) {
            case CRITICAL -> URGENT_REPORT_COOLDOWN_TICKS;
            case HIGH -> HIGH_REPORT_COOLDOWN_TICKS;
            case MEDIUM -> MEDIUM_REPORT_COOLDOWN_TICKS;
            case INFORMATIONAL -> INFORMATIONAL_COOLDOWN_TICKS;
            case LOW -> REPORT_COOLDOWN_TICKS;
        };
    }

    private static String normalize(String eventType) {
        return eventType == null ? "" : eventType.trim().toLowerCase(Locale.ROOT);
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public enum ReportPriority {
        CRITICAL,
        HIGH,
        MEDIUM,
        INFORMATIONAL,
        LOW
    }
}
