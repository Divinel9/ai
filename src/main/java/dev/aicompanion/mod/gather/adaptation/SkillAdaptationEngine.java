package dev.aicompanion.mod.gather.adaptation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.codegen.GatherCodeGenerator;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;

public final class SkillAdaptationEngine {
    public static final int EFFICIENCY_WINDOW_SIZE = 20;
    public static final double EFFICIENCY_DROP_THRESHOLD = 0.2D;
    public static final int MAX_EVOLUTION_HISTORY = 300;
    public static final double HIGH_DANGER_THRESHOLD = 0.7D;
    public static final long TICK_INTERVAL = 100L;

    public record SkillEvolutionRecord(String skillName, String trigger, String changeCode, double before, double after, long tick) {
    }

    private final AdaptationNbtSerializer serializer = new AdaptationNbtSerializer();
    private final Map<String, List<Double>> efficiencyHistory = new LinkedHashMap<>();
    private final List<SkillEvolutionRecord> evolutionHistory = new ArrayList<>();
    private final Set<String> protectedSkills = new LinkedHashSet<>();
    private String lastBiome = "";
    private String lastDimension = "";
    private String lastWeather = "";
    private String lastStatus = "gather:adaptation:idle";
    private long lastTick = Long.MIN_VALUE;

    public boolean detectBiomeChange(RegistryEntry<Biome> previous, RegistryEntry<Biome> current) {
        String previousId = previous == null ? "" : previous.toString().toLowerCase(Locale.ROOT);
        String currentId = current == null ? "" : current.toString().toLowerCase(Locale.ROOT);
        return !previousId.equals(currentId);
    }

    public String adaptSkillsToBiome(RegistryEntry<Biome> biome) {
        String biomeId = biome == null ? "plains" : biome.toString().toLowerCase(Locale.ROOT);
        this.lastBiome = biomeId;
        if (biomeId.contains("desert")) {
            this.lastStatus = "gather:adaptation:biome:desert:cactus_priority";
        } else if (biomeId.contains("taiga")) {
            this.lastStatus = "gather:adaptation:biome:taiga:berry_priority";
        } else if (biomeId.contains("jungle")) {
            this.lastStatus = "gather:adaptation:biome:jungle:cocoa_priority";
        } else {
            this.lastStatus = "gather:adaptation:biome:default:farm_cycle";
        }
        return this.lastStatus;
    }

    public void onNewResourceDiscovered(Item resource, GatherCodeGenerator codeGenerator, SkillLibrary library) {
        String itemId = resource == null ? "none" : net.minecraft.registry.Registries.ITEM.getId(resource).getPath();
        if (itemId.isBlank() || library == null || codeGenerator == null) {
            return;
        }
        boolean exists = library.registry().allSkills().stream().anyMatch(skill -> skill.tags().contains(itemId) || skill.description().contains(itemId));
        if (!exists) {
            codeGenerator.queue("resource=" + itemId + "\nmode=new_resource_strategy");
            this.lastStatus = "gather:adaptation:new_resource:" + itemId;
        }
    }

    public String applyPlayerFeedback(String skillName, String feedback, SkillLibrary library) {
        String normalizedSkill = normalize(skillName);
        String normalizedFeedback = normalize(feedback);
        if (library == null || normalizedSkill.isBlank() || normalizedFeedback.isBlank()) {
            return this.lastStatus;
        }
        SkillRecord skill = library.retrieve(normalizedSkill);
        if (skill == null) {
            return this.lastStatus;
        }
        String nextCode = skill.code();
        if (normalizedFeedback.contains("bigger") || normalizedFeedback.contains("more")) {
            nextCode = nextCode + "\nincrement:scale=1";
        } else if (normalizedFeedback.contains("safe") || normalizedFeedback.contains("careful")) {
            nextCode = nextCode + "\nset:mode=cautious";
        }
        library.versionManager().update(skill.name(), nextCode);
        this.lastStatus = "gather:adaptation:feedback:" + normalizedSkill;
        return this.lastStatus;
    }

    public String trackEfficiencyOverTime(String skillName, double efficiency) {
        String normalizedSkill = normalize(skillName);
        if (normalizedSkill.isBlank()) {
            return this.lastStatus;
        }
        List<Double> history = this.efficiencyHistory.computeIfAbsent(normalizedSkill, ignored -> new ArrayList<>());
        history.add(Math.max(0.0D, efficiency));
        while (history.size() > EFFICIENCY_WINDOW_SIZE) {
            history.remove(0);
        }
        this.lastStatus = "gather:adaptation:efficiency:skill=" + normalizedSkill + ":current=" + (int) Math.round(efficiency * 100.0D);
        return this.lastStatus;
    }

    public String autoOptimize(String skillName, GatherCodeGenerator codeGenerator, SkillLibrary library) {
        String normalizedSkill = normalize(skillName);
        List<Double> history = this.efficiencyHistory.getOrDefault(normalizedSkill, List.of());
        if (history.size() < 4 || codeGenerator == null || library == null) {
            return this.lastStatus;
        }
        double first = history.get(0);
        double last = history.get(history.size() - 1);
        if (first - last >= EFFICIENCY_DROP_THRESHOLD) {
            SkillRecord skill = library.retrieve(normalizedSkill);
            if (skill != null) {
                codeGenerator.improveExistingSkill(skill);
                recordEvolution(skill.name(), "efficiency_drop", "codegen_improve", first, last, System.currentTimeMillis());
                this.lastStatus = "gather:adaptation:auto_optimize:" + normalizedSkill;
            }
        }
        return this.lastStatus;
    }

    public String selectBestSkill(String task, SkillLibrary library) {
        if (library == null) {
            return "none";
        }
        return library.search(task, 3).stream()
            .max(Comparator.comparingDouble(match -> match.similarity() * match.skill().successRate()))
            .map(match -> match.skill().name())
            .orElse("none");
    }

    public String onDimensionChange(String dimension) {
        this.lastDimension = normalize(dimension);
        this.lastStatus = "gather:adaptation:dimension:" + this.lastDimension;
        return this.lastStatus;
    }

    public List<String> learnEvolutionPatterns() {
        LinkedHashSet<String> patterns = new LinkedHashSet<>();
        for (SkillEvolutionRecord record : this.evolutionHistory) {
            if (record.after() >= record.before()) {
                patterns.add(record.trigger() + "->" + record.changeCode());
            }
        }
        return List.copyOf(patterns);
    }

    public List<String> recommendSkills(SkillLibrary library, String goal) {
        if (library == null) {
            return List.of();
        }
        return library.search(goal, 5).stream().map(match -> match.skill().name()).toList();
    }

    public void preventSkillDecay(List<String> coreSkills) {
        this.protectedSkills.clear();
        if (coreSkills != null) {
            for (String coreSkill : coreSkills) {
                String normalized = normalize(coreSkill);
                if (!normalized.isBlank()) {
                    this.protectedSkills.add(normalized);
                }
            }
        }
    }

    public String adaptToWeather(String weather) {
        this.lastWeather = normalize(weather);
        if (this.lastWeather.contains("thunder")) {
            this.lastStatus = "gather:adaptation:weather:storm_shelter";
        } else if (this.lastWeather.contains("rain")) {
            this.lastStatus = "gather:adaptation:weather:indoor_work";
        } else {
            this.lastStatus = "gather:adaptation:weather:outdoor_work";
        }
        return this.lastStatus;
    }

    public String adaptToTimeOfDay(long gameTime) {
        long dayTick = Math.floorMod(gameTime, 24000L);
        this.lastStatus = dayTick >= 13000L ? "gather:adaptation:time:indoor" : "gather:adaptation:time:outdoor";
        return this.lastStatus;
    }

    public String adaptToDangerLevel(double dangerScore) {
        this.lastStatus = dangerScore >= HIGH_DANGER_THRESHOLD ? "gather:adaptation:danger:combat_focus" : "gather:adaptation:danger:economy_focus";
        return this.lastStatus;
    }

    public String adaptToInventory(Map<String, Integer> inventory) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        int food = safeInventory.getOrDefault("bread", 0) + safeInventory.getOrDefault("cooked_beef", 0) + safeInventory.getOrDefault("carrot", 0);
        int emeralds = safeInventory.getOrDefault("emerald", 0);
        if (food < 8) {
            this.lastStatus = "gather:adaptation:inventory:food_priority";
        } else if (emeralds < 12) {
            this.lastStatus = "gather:adaptation:inventory:trade_priority";
        } else {
            this.lastStatus = "gather:adaptation:inventory:upgrade_priority";
        }
        return this.lastStatus;
    }

    public void tick(CompanionEntity companion, long currentTick, SkillLibrary library, GatherCodeGenerator codeGenerator, Map<String, Object> dashboard) {
        if (this.lastTick != Long.MIN_VALUE && currentTick - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = currentTick;
        if (companion != null && companion.getWorld() != null) {
            adaptSkillsToBiome(companion.getWorld().getBiome(companion.getBlockPos()));
            onDimensionChange(companion.getWorld().getRegistryKey().getValue().getPath());
            adaptToWeather(companion.getWorld().isThundering() ? "thunder" : companion.getWorld().isRaining() ? "rain" : "clear");
            adaptToTimeOfDay(companion.getWorld().getTime());
        }
        adaptToDangerLevel(extractDanger(dashboard));
        adaptToInventory(companion == null ? Map.of() : companion.getInventoryController().snapshotStoredItemCounts());
        if (library != null) {
            String best = selectBestSkill(this.lastStatus, library);
            if (!best.equals("none")) {
                trackEfficiencyOverTime(best, library.retrieve(best) == null ? 0.0D : library.retrieve(best).successRate());
                autoOptimize(best, codeGenerator, library);
            }
        }
    }

    public Map<String, String> snapshot() {
        return Map.of(
            "gather_adaptation_status", this.lastStatus,
            "gather_adaptation_biome", this.lastBiome.isBlank() ? "none" : this.lastBiome,
            "gather_adaptation_dimension", this.lastDimension.isBlank() ? "none" : this.lastDimension,
            "gather_adaptation_patterns", String.valueOf(learnEvolutionPatterns().size())
        );
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("LastBiome", this.lastBiome);
        nbt.putString("LastDimension", this.lastDimension);
        nbt.putString("LastWeather", this.lastWeather);
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putLong("LastTick", this.lastTick);
        nbt.putString("ProtectedSkills", String.join(",", this.protectedSkills));
        List<String> serializedHistory = new ArrayList<>();
        for (SkillEvolutionRecord record : this.evolutionHistory) {
            serializedHistory.add(record.skillName() + "|" + record.trigger() + "|" + record.changeCode() + "|" + record.before() + "|" + record.after() + "|" + record.tick());
        }
        nbt.putString("EvolutionHistory", String.join(",", serializedHistory));
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        this.lastBiome = nbt.getString("LastBiome");
        this.lastDimension = nbt.getString("LastDimension");
        this.lastWeather = nbt.getString("LastWeather");
        this.lastStatus = nbt.getString("LastStatus");
        this.lastTick = nbt.getLong("LastTick");
        this.protectedSkills.clear();
        for (String token : nbt.getString("ProtectedSkills").split(",")) {
            String normalized = normalize(token);
            if (!normalized.isBlank()) {
                this.protectedSkills.add(normalized);
            }
        }
        this.evolutionHistory.clear();
        for (String token : nbt.getString("EvolutionHistory").split(",")) {
            String[] parts = token.split("\\|");
            if (parts.length == 6) {
                try {
                    this.evolutionHistory.add(new SkillEvolutionRecord(parts[0], parts[1], parts[2], Double.parseDouble(parts[3]), Double.parseDouble(parts[4]), Long.parseLong(parts[5])));
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    public AdaptationNbtSerializer serializer() {
        return this.serializer;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private void recordEvolution(String skillName, String trigger, String changeCode, double before, double after, long tick) {
        this.evolutionHistory.add(new SkillEvolutionRecord(skillName, trigger, changeCode, before, after, tick));
        while (this.evolutionHistory.size() > MAX_EVOLUTION_HISTORY) {
            this.evolutionHistory.remove(0);
        }
    }

    private static double extractDanger(Map<String, Object> dashboard) {
        if (dashboard == null) {
            return 0.0D;
        }
        String status = String.valueOf(dashboard.getOrDefault("survival_health", ""));
        if (status.contains("degraded") || status.contains("unsafe")) {
            return 1.0D;
        }
        if (status.contains("watch") || status.contains("risk")) {
            return 0.7D;
        }
        return 0.2D;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
