package dev.aicompanion.mod.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Builds small memorials at death locations, boss kill locations,
 * and first-meeting locations.
 */
public final class MemorialBuilder {
    private static final int MAX_MEMORIALS = 20;
    private static final int BUILD_COOLDOWN = 6000; // 5 minutes

    private final Deque<MemorialSite> memorials = new ArrayDeque<>();
    private int cooldown;

    public String requestDeathMemorial(double x, double y, double z, String dimensionId, String playerName) {
        try {
            if (cooldown > 0) return "memorial:cooldown:" + cooldown;
            return addMemorial("death", x, y, z, dimensionId, "In memory of " + playerName);
        } catch (Exception e) {
            return "memorial:error:" + e.getMessage();
        }
    }

    public String requestBossKillMemorial(double x, double y, double z, String dimensionId, String bossName) {
        try {
            if (cooldown > 0) return "memorial:cooldown:" + cooldown;
            return addMemorial("boss_kill", x, y, z, dimensionId, "Victory over " + bossName);
        } catch (Exception e) {
            return "memorial:error:" + e.getMessage();
        }
    }

    public String requestFirstMeetingMemorial(double x, double y, double z, String dimensionId) {
        try {
            if (cooldown > 0) return "memorial:cooldown:" + cooldown;
            boolean alreadyExists = memorials.stream()
                .anyMatch(m -> "first_meeting".equals(m.type()));
            if (alreadyExists) return "memorial:already:first_meeting";
            return addMemorial("first_meeting", x, y, z, dimensionId, "Where we first met");
        } catch (Exception e) {
            return "memorial:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemorialBuilder] Swallowed exception", ignored);
        }
    }

    public List<MemorialSite> allMemorials() {
        return List.copyOf(memorials);
    }

    public int memorialCount() {
        return memorials.size();
    }

    public String statusCode() {
        return "memorial:count=" + memorials.size() + ":cooldown=" + cooldown;
    }

    private String addMemorial(String type, double x, double y, double z, String dimensionId, String inscription) {
        MemorialSite site = new MemorialSite(type, x, y, z,
            dimensionId != null ? dimensionId : "overworld", inscription);
        memorials.addLast(site);
        while (memorials.size() > MAX_MEMORIALS) {
            memorials.removeFirst();
        }
        cooldown = BUILD_COOLDOWN;
        return "memorial:built:" + type + ":x=" + (int) x + ":y=" + (int) y + ":z=" + (int) z;
    }

    public record MemorialSite(String type, double x, double y, double z,
                                String dimensionId, String inscription) {}
}
