package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class EnvironmentLearningEngine {
    public static final int MAX_RESOURCE_LOCATIONS = 256;
    public static final int MAX_DANGER_ZONES = 128;
    public static final int MAX_BIOME_KNOWLEDGE = 64;
    public static final double MERGE_RADIUS = 16.0D;

    private static final String RESOURCES_KEY = "ResourceLocations";
    private static final String DANGERS_KEY = "DangerZones";
    private static final String BIOME_KNOWLEDGE_KEY = "BiomeKnowledge";
    private static final String TYPE_KEY = "Type";
    private static final String POS_KEY = "Pos";
    private static final String COUNT_KEY = "Count";
    private static final String LAST_SEEN_KEY = "LastSeen";
    private static final String DANGER_LEVEL_KEY = "DangerLevel";
    private static final String BIOME_KEY = "Biome";
    private static final String NOTES_KEY = "Notes";

    private final Map<String, ResourceLocation> resourceLocations = new LinkedHashMap<>();
    private final Map<String, DangerZone> dangerZones = new LinkedHashMap<>();
    private final Map<String, BiomeKnowledge> biomeKnowledge = new LinkedHashMap<>();
    private String lastStatus = "env.learning:idle";

    public void recordResourceLocation(String resourceType, BlockPos pos, long gameTick) {
        try {
            if (resourceType == null || resourceType.isBlank() || pos == null) {
                return;
            }
            String normalized = resourceType.trim().toLowerCase(Locale.ROOT);
            String key = normalized + ":" + (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
            ResourceLocation existing = this.resourceLocations.get(key);
            if (existing != null) {
                this.resourceLocations.put(key, new ResourceLocation(normalized, pos, existing.count + 1, gameTick));
            } else {
                this.resourceLocations.put(key, new ResourceLocation(normalized, pos, 1, gameTick));
            }
            while (this.resourceLocations.size() > MAX_RESOURCE_LOCATIONS) {
                String oldest = this.resourceLocations.keySet().iterator().next();
                this.resourceLocations.remove(oldest);
            }
            this.lastStatus = "env.learning:resource=" + normalized + ":pos=" + pos.toShortString();
        } catch (Exception e) {
            this.lastStatus = "env.learning:resource_error=" + e.getMessage();
        }
    }

    public void recordDangerZone(BlockPos pos, String dangerType, float dangerLevel, long gameTick) {
        try {
            if (pos == null || dangerType == null) {
                return;
            }
            String key = dangerType.toLowerCase(Locale.ROOT) + ":" + (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
            this.dangerZones.put(key, new DangerZone(pos, dangerType, dangerLevel, gameTick));
            while (this.dangerZones.size() > MAX_DANGER_ZONES) {
                String oldest = this.dangerZones.keySet().iterator().next();
                this.dangerZones.remove(oldest);
            }
            this.lastStatus = "env.learning:danger=" + dangerType + ":level=" + dangerLevel;
        } catch (Exception e) {
            this.lastStatus = "env.learning:danger_error=" + e.getMessage();
        }
    }

    public void recordBiomeKnowledge(String biome, String note) {
        try {
            if (biome == null || biome.isBlank()) {
                return;
            }
            String normalized = biome.trim().toLowerCase(Locale.ROOT);
            BiomeKnowledge existing = this.biomeKnowledge.get(normalized);
            List<String> notes = existing != null ? new ArrayList<>(existing.notes) : new ArrayList<>();
            if (note != null && !note.isBlank() && !notes.contains(note)) {
                notes.add(note);
                if (notes.size() > 10) {
                    notes.remove(0);
                }
            }
            this.biomeKnowledge.put(normalized, new BiomeKnowledge(normalized, notes));
            while (this.biomeKnowledge.size() > MAX_BIOME_KNOWLEDGE) {
                String oldest = this.biomeKnowledge.keySet().iterator().next();
                this.biomeKnowledge.remove(oldest);
            }
            this.lastStatus = "env.learning:biome=" + normalized;
        } catch (Exception e) {
            this.lastStatus = "env.learning:biome_error=" + e.getMessage();
        }
    }

    public List<BlockPos> findResourceLocations(String resourceType) {
        List<BlockPos> result = new ArrayList<>();
        try {
            String normalized = resourceType == null ? "" : resourceType.trim().toLowerCase(Locale.ROOT);
            for (ResourceLocation loc : this.resourceLocations.values()) {
                if (loc.type.equals(normalized)) {
                    result.add(loc.pos);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EnvironmentLearningEngine] Swallowed exception", e); // return empty
        }
        return result;
    }

    public boolean isDangerousArea(BlockPos pos, double radius) {
        try {
            if (pos == null) {
                return false;
            }
            for (DangerZone zone : this.dangerZones.values()) {
                if (zone.pos.isWithinDistance(pos, radius) && zone.dangerLevel > 0.5F) {
                    return true;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EnvironmentLearningEngine] Swallowed exception", e); // return false
        }
        return false;
    }

    public Optional<List<String>> getBiomeNotes(String biome) {
        try {
            if (biome == null) {
                return Optional.empty();
            }
            BiomeKnowledge knowledge = this.biomeKnowledge.get(biome.trim().toLowerCase(Locale.ROOT));
            if (knowledge != null && !knowledge.notes.isEmpty()) {
                return Optional.of(new ArrayList<>(knowledge.notes));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EnvironmentLearningEngine] Swallowed exception", e); // return empty
        }
        return Optional.empty();
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public int totalResourceLocations() {
        return this.resourceLocations.size();
    }

    public int totalDangerZones() {
        return this.dangerZones.size();
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList resourceList = new NbtList();
        for (ResourceLocation loc : this.resourceLocations.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString(TYPE_KEY, loc.type);
            entry.putLong(POS_KEY, loc.pos.asLong());
            entry.putInt(COUNT_KEY, loc.count);
            entry.putLong(LAST_SEEN_KEY, loc.lastSeen);
            resourceList.add(entry);
        }
        nbt.put(RESOURCES_KEY, resourceList);

        NbtList dangerList = new NbtList();
        for (DangerZone zone : this.dangerZones.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putLong(POS_KEY, zone.pos.asLong());
            entry.putString(TYPE_KEY, zone.type);
            entry.putFloat(DANGER_LEVEL_KEY, zone.dangerLevel);
            entry.putLong(LAST_SEEN_KEY, zone.lastSeen);
            dangerList.add(entry);
        }
        nbt.put(DANGERS_KEY, dangerList);

        NbtList biomeList = new NbtList();
        for (BiomeKnowledge bk : this.biomeKnowledge.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString(BIOME_KEY, bk.biome);
            NbtList notesList = new NbtList();
            for (String note : bk.notes) {
                NbtCompound noteEntry = new NbtCompound();
                noteEntry.putString("N", note);
                notesList.add(noteEntry);
            }
            entry.put(NOTES_KEY, notesList);
            biomeList.add(entry);
        }
        nbt.put(BIOME_KNOWLEDGE_KEY, biomeList);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.resourceLocations.clear();
            this.dangerZones.clear();
            this.biomeKnowledge.clear();

            if (nbt.contains(RESOURCES_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(RESOURCES_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_RESOURCE_LOCATIONS; i++) {
                    NbtCompound entry = list.getCompound(i);
                    String type = entry.getString(TYPE_KEY);
                    BlockPos pos = BlockPos.fromLong(entry.getLong(POS_KEY));
                    String key = type + ":" + (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
                    this.resourceLocations.put(key, new ResourceLocation(type, pos, entry.getInt(COUNT_KEY), entry.getLong(LAST_SEEN_KEY)));
                }
            }
            if (nbt.contains(DANGERS_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(DANGERS_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_DANGER_ZONES; i++) {
                    NbtCompound entry = list.getCompound(i);
                    BlockPos pos = BlockPos.fromLong(entry.getLong(POS_KEY));
                    String type = entry.getString(TYPE_KEY);
                    String key = type + ":" + (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
                    this.dangerZones.put(key, new DangerZone(pos, type, entry.getFloat(DANGER_LEVEL_KEY), entry.getLong(LAST_SEEN_KEY)));
                }
            }
            if (nbt.contains(BIOME_KNOWLEDGE_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(BIOME_KNOWLEDGE_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_BIOME_KNOWLEDGE; i++) {
                    NbtCompound entry = list.getCompound(i);
                    String biome = entry.getString(BIOME_KEY);
                    List<String> notes = new ArrayList<>();
                    if (entry.contains(NOTES_KEY, NbtElement.LIST_TYPE)) {
                        NbtList notesList = entry.getList(NOTES_KEY, NbtElement.COMPOUND_TYPE);
                        for (int j = 0; j < notesList.size(); j++) {
                            notes.add(notesList.getCompound(j).getString("N"));
                        }
                    }
                    this.biomeKnowledge.put(biome, new BiomeKnowledge(biome, notes));
                }
            }
        } catch (Exception e) {
            this.lastStatus = "env.learning:load_error=" + e.getMessage();
        }
    }

    private record ResourceLocation(String type, BlockPos pos, int count, long lastSeen) {}
    private record DangerZone(BlockPos pos, String type, float dangerLevel, long lastSeen) {}
    private record BiomeKnowledge(String biome, List<String> notes) {}
}
