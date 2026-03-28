package dev.aicompanion.mod.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Places flowers at significant locations: death sites, base entrance,
 * victory memorials.
 */
public final class FlowerPlacement {
    private static final int MAX_MARKED_LOCATIONS = 30;
    private static final int PLACEMENT_COOLDOWN = 1200;

    private final Deque<FlowerLocation> locations = new ArrayDeque<>();
    private int cooldown;

    public String markDeathSite(double x, double y, double z, String dimensionId) {
        try {
            return addLocation("death_site", x, y, z, dimensionId);
        } catch (Exception e) {
            return "flower:error:" + e.getMessage();
        }
    }

    public String markBaseEntrance(double x, double y, double z, String dimensionId) {
        try {
            return addLocation("base_entrance", x, y, z, dimensionId);
        } catch (Exception e) {
            return "flower:error:" + e.getMessage();
        }
    }

    public String markVictoryMemorial(double x, double y, double z, String dimensionId, String bossName) {
        try {
            return addLocation("victory:" + bossName, x, y, z, dimensionId);
        } catch (Exception e) {
            return "flower:error:" + e.getMessage();
        }
    }

    public String requestPlacement(double x, double y, double z, String dimensionId) {
        try {
            if (cooldown > 0) return "flower:cooldown:" + cooldown;
            cooldown = PLACEMENT_COOLDOWN;
            return "flower:place:x=" + (int) x + ":y=" + (int) y + ":z=" + (int) z + ":dim=" + dimensionId;
        } catch (Exception e) {
            return "flower:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[FlowerPlacement] Swallowed exception", ignored);
        }
    }

    public List<FlowerLocation> allLocations() {
        return List.copyOf(locations);
    }

    public String statusCode() {
        return "flower:locations=" + locations.size() + ":cooldown=" + cooldown;
    }

    private String addLocation(String type, double x, double y, double z, String dimensionId) {
        locations.addLast(new FlowerLocation(type, x, y, z, dimensionId != null ? dimensionId : "overworld"));
        while (locations.size() > MAX_MARKED_LOCATIONS) {
            locations.removeFirst();
        }
        return "flower:marked:" + type + ":x=" + (int) x + ":y=" + (int) y + ":z=" + (int) z;
    }

    public record FlowerLocation(String type, double x, double y, double z, String dimensionId) {}
}
