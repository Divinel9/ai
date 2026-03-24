package dev.aicompanion.mod.client;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.status.CompanionStatusData;
import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;

public final class ClientProfileState {
    private static final double CLIENT_FOCUS_RANGE = 48.0D;

    private ClientProfileState() {
    }

    public static String title() {
        return focusedHudData()
            .map(data -> "Profile: " + nonBlank(data.name(), "companion"))
            .or(() -> nearestCompanion().map(companion -> "Profile: " + nonBlank(companion.getDisplayName().getString(), "companion")))
            .orElse("Profile: waiting");
    }

    public static String[] statusLines() {
        Optional<HudData> focused = focusedHudData();
        if (focused.isEmpty()) {
            return nearestCompanion()
                .map(ClientProfileState::fallbackStatusLines)
                .orElseGet(() -> new String[] {
                    "No live companion status packet",
                    "Move closer to a companion or wait for sync"
                });
        }
        HudData data = focused.get();
        List<String> lines = new ArrayList<>();
        lines.add("Companion: " + nonBlank(data.name(), "companion"));
        lines.add("Health: " + (int) Math.round(data.healthPercent() * 100.0D) + "%");
        lines.add("Emotion: " + displayLabel(data.emotion()));
        lines.add("Task: " + displayLabel(data.task()));
        lines.add("Style: " + displayLabel(data.socialStyle()));
        lines.add("Talk: " + displayLabel(data.talkativeness()));
        lines.add("Aggression: " + displayLabel(data.aggression()));
        lines.add("Autonomy: " + displayLabel(data.autonomy()));
        lines.add("Runtime: " + compactRuntime(data.runtimeSummary()));
        return lines.toArray(String[]::new);
    }

    public static String[] inventoryLines() {
        Optional<HudData> focused = focusedHudData();
        if (focused.isEmpty()) {
            return nearestCompanion()
                .map(companion -> new String[] {
                    "Inventory sync pending",
                    "Items: client fallback",
                    "Empty slots: unknown",
                    "Food: unknown",
                    "Durability: unknown"
                })
                .orElseGet(() -> new String[] {
                    "Inventory sync pending",
                    "Items: empty",
                    "Empty slots: 36",
                    "Food: 0",
                    "Durability: 0"
                });
        }
        Map<String, String> tokens = parseStatusTokens(focused.get().inventorySummary());
        List<String> lines = new ArrayList<>();
        lines.add("Inventory report");
        lines.add("Items: " + compactItems(tokens.get("items")));
        lines.add("Empty slots: " + tokens.getOrDefault("empty", "0"));
        lines.add("Food: " + tokens.getOrDefault("food", "0"));
        lines.add("Durability: " + tokens.getOrDefault("durability", "0"));
        return lines.toArray(String[]::new);
    }

    public static String compactInventory(String inventorySummary) {
        Map<String, String> tokens = parseStatusTokens(inventorySummary);
        return "items=" + compactItems(tokens.get("items"))
            + " free=" + tokens.getOrDefault("empty", "0")
            + " food=" + tokens.getOrDefault("food", "0");
    }

    public static String compactRuntime(String runtimeSummary) {
        if (runtimeSummary == null || runtimeSummary.isBlank()) {
            return "idle";
        }
        String[] tokens = runtimeSummary.split(":");
        if (tokens.length <= 3) {
            return runtimeSummary;
        }
        return tokens[0] + ":" + tokens[1] + ":" + tokens[2];
    }

    public static Optional<HudData> focusedHudData() {
        Map<UUID, HudData> snapshot = CompanionStatusData.snapshotHudData();
        Optional<UUID> nearestCompanionId = nearestCompanion().map(CompanionEntity::getUuid);
        if (nearestCompanionId.isPresent()) {
            HudData focused = snapshot.get(nearestCompanionId.get());
            if (focused != null) {
                return Optional.of(focused);
            }
        }
        return snapshot.values().stream()
            .sorted(Comparator.comparingLong(HudData::updatedAtTick).reversed())
            .findFirst();
    }

    private static Optional<CompanionEntity> nearestCompanion() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.world == null) {
            return Optional.empty();
        }
        return client.world.getEntitiesByClass(
                CompanionEntity.class,
                client.player.getBoundingBox().expand(CLIENT_FOCUS_RANGE),
                entity -> entity != null && entity.isAlive())
            .stream()
            .min(Comparator.comparingDouble(client.player::squaredDistanceTo));
    }

    private static String[] fallbackStatusLines(CompanionEntity companion) {
        double maxHealth = Math.max(1.0D, companion.getMaxHealth());
        double healthPercent = Math.max(0.0D, Math.min(1.0D, companion.getHealth() / maxHealth));
        return new String[] {
            "Companion: " + nonBlank(companion.getDisplayName().getString(), "companion"),
            "Health: " + (int) Math.round(healthPercent * 100.0D) + "%",
            "Emotion: client fallback",
            "Task: " + fallbackTask(companion),
            "Style: client fallback",
            "Talk: client fallback",
            "Aggression: client fallback",
            "Autonomy: client fallback",
            "Runtime: packet pending"
        };
    }

    private static String fallbackTask(CompanionEntity companion) {
        String name = companion.getDisplayName().getString().toLowerCase(Locale.ROOT);
        if (name.contains("[combat]")) {
            return "combat";
        }
        if (name.contains("[mine]")) {
            return "mining";
        }
        if (name.contains("[build]")) {
            return "building";
        }
        if (name.contains("[farm]")) {
            return "farming";
        }
        if (name.contains("[trade]")) {
            return "trading";
        }
        if (name.contains("[explore]")) {
            return "exploring";
        }
        if (name.contains("[recover]")) {
            return "recovering";
        }
        return "idle";
    }

    private static String displayLabel(String raw) {
        if (raw == null || raw.isBlank()) {
            return "unknown";
        }
        return raw.replace('_', ' ');
    }

    private static String compactItems(String rawItems) {
        if (rawItems == null || rawItems.isBlank() || "empty".equals(rawItems)) {
            return "empty";
        }
        String[] items = rawItems.split(",");
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(items.length, 3);
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                builder.append(" | ");
            }
            builder.append(items[i].replace('_', ' '));
        }
        if (items.length > limit) {
            builder.append(" | +").append(items.length - limit);
        }
        return builder.toString();
    }

    private static Map<String, String> parseStatusTokens(String statusCode) {
        LinkedHashMap<String, String> tokens = new LinkedHashMap<>();
        if (statusCode == null || statusCode.isBlank()) {
            return tokens;
        }
        String[] parts = statusCode.split(":");
        for (String part : parts) {
            int separator = part.indexOf('=');
            if (separator <= 0 || separator >= part.length() - 1) {
                continue;
            }
            String key = part.substring(0, separator).trim().toLowerCase(Locale.ROOT);
            String value = part.substring(separator + 1).trim();
            if (!key.isBlank() && !value.isBlank()) {
                tokens.put(key, value);
            }
        }
        return tokens;
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
