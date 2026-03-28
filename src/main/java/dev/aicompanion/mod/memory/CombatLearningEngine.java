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

public final class CombatLearningEngine {
    public static final int MAX_MOB_STRATEGIES = 64;
    public static final int MAX_SPAWN_LOCATIONS = 128;
    public static final int MIN_ENCOUNTERS = 3;
    public static final float DODGE_TIMING_LEARNING_RATE = 0.1F;

    private static final String STRATEGIES_KEY = "CombatStrategies";
    private static final String SPAWN_LOCATIONS_KEY = "SpawnLocations";
    private static final String MOB_KEY = "Mob";
    private static final String BEST_STRATEGY_KEY = "BestStrategy";
    private static final String ENCOUNTERS_KEY = "Encounters";
    private static final String WINS_KEY = "Wins";
    private static final String DODGE_TIMING_KEY = "DodgeTiming";
    private static final String ATTACK_PATTERN_KEY = "AttackPattern";
    private static final String POS_KEY = "Pos";
    private static final String LAST_SEEN_KEY = "LastSeen";
    private static final String SPAWN_COUNT_KEY = "SpawnCount";

    private final Map<String, MobCombatProfile> mobProfiles = new LinkedHashMap<>();
    private final Map<String, SpawnLocation> spawnLocations = new LinkedHashMap<>();
    private String lastStatus = "combat.learning:idle";

    public void recordEncounter(String mobType, String strategyUsed, boolean won, float dodgeTiming) {
        try {
            if (mobType == null || mobType.isBlank()) {
                return;
            }
            String normalized = mobType.trim().toLowerCase(Locale.ROOT);
            MobCombatProfile existing = this.mobProfiles.getOrDefault(normalized,
                new MobCombatProfile(normalized, "", 0, 0, 0.5F, "unknown"));
            int newEncounters = existing.encounters + 1;
            int newWins = won ? existing.wins + 1 : existing.wins;
            float newDodge = existing.dodgeTiming + DODGE_TIMING_LEARNING_RATE * (dodgeTiming - existing.dodgeTiming);
            String bestStrategy = existing.bestStrategy;
            if (won && strategyUsed != null && !strategyUsed.isBlank()) {
                float winRate = (float) newWins / newEncounters;
                if (winRate > 0.5F || existing.bestStrategy.isBlank()) {
                    bestStrategy = strategyUsed;
                }
            }
            String attackPattern = deriveAttackPattern(normalized, newEncounters);
            this.mobProfiles.put(normalized, new MobCombatProfile(normalized, bestStrategy, newEncounters, newWins, newDodge, attackPattern));
            while (this.mobProfiles.size() > MAX_MOB_STRATEGIES) {
                String oldest = this.mobProfiles.keySet().iterator().next();
                this.mobProfiles.remove(oldest);
            }
            this.lastStatus = "combat.learning:encounter=" + normalized + ":won=" + won;
        } catch (Exception e) {
            this.lastStatus = "combat.learning:error=" + e.getMessage();
        }
    }

    public void recordSpawnLocation(String mobType, BlockPos pos, long gameTick) {
        try {
            if (mobType == null || pos == null) {
                return;
            }
            String key = mobType.toLowerCase(Locale.ROOT) + ":" + (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
            SpawnLocation existing = this.spawnLocations.get(key);
            int count = existing != null ? existing.spawnCount + 1 : 1;
            this.spawnLocations.put(key, new SpawnLocation(mobType.toLowerCase(Locale.ROOT), pos, gameTick, count));
            while (this.spawnLocations.size() > MAX_SPAWN_LOCATIONS) {
                String oldest = this.spawnLocations.keySet().iterator().next();
                this.spawnLocations.remove(oldest);
            }
        } catch (Exception e) {
            this.lastStatus = "combat.learning:spawn_error=" + e.getMessage();
        }
    }

    public Optional<String> getBestStrategy(String mobType) {
        try {
            if (mobType == null) {
                return Optional.empty();
            }
            MobCombatProfile profile = this.mobProfiles.get(mobType.trim().toLowerCase(Locale.ROOT));
            if (profile != null && !profile.bestStrategy.isBlank() && profile.encounters >= MIN_ENCOUNTERS) {
                return Optional.of(profile.bestStrategy);
            }
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public float getWinRate(String mobType) {
        try {
            if (mobType == null) {
                return 0.0F;
            }
            MobCombatProfile profile = this.mobProfiles.get(mobType.trim().toLowerCase(Locale.ROOT));
            if (profile != null && profile.encounters > 0) {
                return (float) profile.wins / profile.encounters;
            }
            return 0.0F;
        } catch (Exception e) {
            return 0.0F;
        }
    }

    public float getOptimalDodgeTiming(String mobType) {
        try {
            if (mobType == null) {
                return 0.5F;
            }
            MobCombatProfile profile = this.mobProfiles.get(mobType.trim().toLowerCase(Locale.ROOT));
            return profile != null ? profile.dodgeTiming : 0.5F;
        } catch (Exception e) {
            return 0.5F;
        }
    }

    public Optional<String> getAttackPattern(String mobType) {
        try {
            if (mobType == null) {
                return Optional.empty();
            }
            MobCombatProfile profile = this.mobProfiles.get(mobType.trim().toLowerCase(Locale.ROOT));
            if (profile != null && !"unknown".equals(profile.attackPattern)) {
                return Optional.of(profile.attackPattern);
            }
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<BlockPos> getSpawnLocationsFor(String mobType) {
        List<BlockPos> result = new ArrayList<>();
        try {
            String normalized = mobType == null ? "" : mobType.trim().toLowerCase(Locale.ROOT);
            for (SpawnLocation loc : this.spawnLocations.values()) {
                if (loc.mobType.equals(normalized)) {
                    result.add(loc.pos);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CombatLearningEngine] Swallowed exception", e); // return empty
        }
        return result;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList stratList = new NbtList();
        for (MobCombatProfile profile : this.mobProfiles.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString(MOB_KEY, profile.mobType);
            entry.putString(BEST_STRATEGY_KEY, profile.bestStrategy);
            entry.putInt(ENCOUNTERS_KEY, profile.encounters);
            entry.putInt(WINS_KEY, profile.wins);
            entry.putFloat(DODGE_TIMING_KEY, profile.dodgeTiming);
            entry.putString(ATTACK_PATTERN_KEY, profile.attackPattern);
            stratList.add(entry);
        }
        nbt.put(STRATEGIES_KEY, stratList);

        NbtList spawnList = new NbtList();
        for (SpawnLocation loc : this.spawnLocations.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString(MOB_KEY, loc.mobType);
            entry.putLong(POS_KEY, loc.pos.asLong());
            entry.putLong(LAST_SEEN_KEY, loc.lastSeen);
            entry.putInt(SPAWN_COUNT_KEY, loc.spawnCount);
            spawnList.add(entry);
        }
        nbt.put(SPAWN_LOCATIONS_KEY, spawnList);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.mobProfiles.clear();
            this.spawnLocations.clear();
            if (nbt.contains(STRATEGIES_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(STRATEGIES_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_MOB_STRATEGIES; i++) {
                    NbtCompound entry = list.getCompound(i);
                    String mob = entry.getString(MOB_KEY);
                    this.mobProfiles.put(mob, new MobCombatProfile(
                        mob,
                        entry.getString(BEST_STRATEGY_KEY),
                        entry.getInt(ENCOUNTERS_KEY),
                        entry.getInt(WINS_KEY),
                        entry.getFloat(DODGE_TIMING_KEY),
                        entry.getString(ATTACK_PATTERN_KEY)
                    ));
                }
            }
            if (nbt.contains(SPAWN_LOCATIONS_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(SPAWN_LOCATIONS_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_SPAWN_LOCATIONS; i++) {
                    NbtCompound entry = list.getCompound(i);
                    String mob = entry.getString(MOB_KEY);
                    BlockPos pos = BlockPos.fromLong(entry.getLong(POS_KEY));
                    String key = mob + ":" + (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
                    this.spawnLocations.put(key, new SpawnLocation(mob, pos, entry.getLong(LAST_SEEN_KEY), entry.getInt(SPAWN_COUNT_KEY)));
                }
            }
        } catch (Exception e) {
            this.lastStatus = "combat.learning:load_error=" + e.getMessage();
        }
    }

    private static String deriveAttackPattern(String mobType, int encounters) {
        if (encounters < MIN_ENCOUNTERS) {
            return "unknown";
        }
        return switch (mobType) {
            case "zombie" -> "melee_slow";
            case "skeleton" -> "ranged_interval";
            case "creeper" -> "approach_explode";
            case "spider" -> "leap_attack";
            case "enderman" -> "teleport_melee";
            case "blaze" -> "ranged_burst";
            case "witch" -> "potion_throw";
            case "warden" -> "sonic_boom_melee";
            default -> "standard_melee";
        };
    }

    private record MobCombatProfile(String mobType, String bestStrategy, int encounters, int wins, float dodgeTiming, String attackPattern) {}
    private record SpawnLocation(String mobType, BlockPos pos, long lastSeen, int spawnCount) {}
}
