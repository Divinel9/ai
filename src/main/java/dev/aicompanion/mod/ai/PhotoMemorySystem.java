package dev.aicompanion.mod.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Marks locations for "photos": beautiful scenery detection,
 * sunset/sunrise viewing spots, epic build appreciation.
 * Status code: "photo:location:beautiful_sunset"
 */
public final class PhotoMemorySystem {
    private static final int MAX_PHOTOS = 50;
    private static final int PHOTO_COOLDOWN = 2400;
    private static final long SUNSET_START = 12000L;
    private static final long SUNSET_END = 13500L;
    private static final long SUNRISE_START = 23000L;
    private static final long SUNRISE_END = 24000L;

    private final Deque<PhotoMemory> photos = new ArrayDeque<>();
    private int cooldown;

    public String detectBeautifulScenery(double x, double y, double z, String biomeId, long timeOfDay) {
        try {
            if (cooldown > 0) return "photo:cooldown:" + cooldown;
            String sceneryType = classifyScenery(biomeId, timeOfDay, y);
            if (sceneryType == null) return "photo:nothing_special";
            return takePhoto(sceneryType, x, y, z, biomeId);
        } catch (Exception e) {
            return "photo:error:" + e.getMessage();
        }
    }

    public String markEpicBuild(double x, double y, double z, String description) {
        try {
            if (cooldown > 0) return "photo:cooldown:" + cooldown;
            return takePhoto("epic_build:" + description, x, y, z, "build");
        } catch (Exception e) {
            return "photo:error:" + e.getMessage();
        }
    }

    public String markCustomSpot(double x, double y, double z, String tag) {
        try {
            if (cooldown > 0) return "photo:cooldown:" + cooldown;
            return takePhoto(tag, x, y, z, "custom");
        } catch (Exception e) {
            return "photo:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[PhotoMemorySystem] Swallowed exception", ignored);
        }
    }

    public List<PhotoMemory> allPhotos() {
        return List.copyOf(photos);
    }

    public int photoCount() {
        return photos.size();
    }

    public String statusCode() {
        return "photo:count=" + photos.size() + ":cooldown=" + cooldown;
    }

    private String takePhoto(String sceneryType, double x, double y, double z, String context) {
        PhotoMemory photo = new PhotoMemory(sceneryType, x, y, z, context, System.currentTimeMillis());
        photos.addLast(photo);
        while (photos.size() > MAX_PHOTOS) {
            photos.removeFirst();
        }
        cooldown = PHOTO_COOLDOWN;
        return "photo:location:" + sceneryType;
    }

    private String classifyScenery(String biomeId, long timeOfDay, double y) {
        long time = timeOfDay % 24000L;
        if (time >= SUNSET_START && time <= SUNSET_END) return "beautiful_sunset";
        if (time >= SUNRISE_START || time <= 500L) return "beautiful_sunrise";
        if (y > 200) return "mountain_view";
        if (biomeId != null && biomeId.contains("flower")) return "flower_field";
        if (biomeId != null && biomeId.contains("cherry")) return "cherry_blossom";
        return null;
    }

    public record PhotoMemory(String sceneryType, double x, double y, double z,
                               String context, long timestamp) {}
}
