package dev.aicompanion.mod.memory;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class SkillExperienceSystem {
    public static final int MAX_LEVEL = 100;
    public static final int BASE_XP_PER_LEVEL = 100;
    public static final float LEVEL_SCALING = 1.15F;

    private static final String XP_KEY = "SkillXp";
    private static final String LEVEL_KEY = "SkillLevels";

    private final EnumMap<SkillType, Integer> xp = new EnumMap<>(SkillType.class);
    private final EnumMap<SkillType, Integer> levels = new EnumMap<>(SkillType.class);
    private String lastStatus = "skill.xp:idle";
    private String lastLevelUpSkill = "";

    public enum SkillType {
        COMBAT("combat"),
        MINING("mining"),
        BUILDING("building"),
        FARMING("farming"),
        TRADING("trading"),
        EXPLORATION("exploration"),
        CRAFTING("crafting");

        private final String code;

        SkillType(String code) {
            this.code = code;
        }

        public String code() {
            return this.code;
        }
    }

    public SkillExperienceSystem() {
        for (SkillType type : SkillType.values()) {
            this.xp.put(type, 0);
            this.levels.put(type, 1);
        }
    }

    public boolean addXp(SkillType type, int amount) {
        try {
            if (type == null || amount <= 0) {
                return false;
            }
            int currentLevel = this.levels.getOrDefault(type, 1);
            if (currentLevel >= MAX_LEVEL) {
                this.lastStatus = "skill.xp:max_level=" + type.code;
                return false;
            }
            int currentXp = this.xp.getOrDefault(type, 0) + amount;
            int required = xpForNextLevel(currentLevel);
            boolean leveledUp = false;
            while (currentXp >= required && currentLevel < MAX_LEVEL) {
                currentXp -= required;
                currentLevel++;
                leveledUp = true;
                required = xpForNextLevel(currentLevel);
            }
            this.xp.put(type, currentXp);
            this.levels.put(type, currentLevel);
            if (leveledUp) {
                this.lastLevelUpSkill = type.code;
                this.lastStatus = "skill.xp:level_up=" + type.code + ":level=" + currentLevel;
            } else {
                this.lastStatus = "skill.xp:gained=" + type.code + ":amount=" + amount;
            }
            return leveledUp;
        } catch (Exception e) {
            this.lastStatus = "skill.xp:error=" + e.getMessage();
            return false;
        }
    }

    public void addCombatXpFromKill(String mobType) {
        try {
            int xpAmount = switch (mobType == null ? "" : mobType.toLowerCase(java.util.Locale.ROOT)) {
                case "zombie", "skeleton", "spider" -> 10;
                case "creeper" -> 15;
                case "enderman" -> 25;
                case "wither_skeleton" -> 30;
                case "blaze" -> 20;
                case "wither", "ender_dragon" -> 200;
                default -> 5;
            };
            addXp(SkillType.COMBAT, xpAmount);
        } catch (Exception e) {
            this.lastStatus = "skill.xp:combat_error=" + e.getMessage();
        }
    }

    public void addMiningXpFromOre(String oreType) {
        try {
            int xpAmount = switch (oreType == null ? "" : oreType.toLowerCase(java.util.Locale.ROOT)) {
                case "coal_ore", "deepslate_coal_ore" -> 5;
                case "iron_ore", "deepslate_iron_ore" -> 8;
                case "gold_ore", "deepslate_gold_ore" -> 12;
                case "diamond_ore", "deepslate_diamond_ore" -> 25;
                case "emerald_ore", "deepslate_emerald_ore" -> 30;
                case "ancient_debris" -> 50;
                case "lapis_ore", "deepslate_lapis_ore" -> 10;
                case "redstone_ore", "deepslate_redstone_ore" -> 8;
                default -> 3;
            };
            addXp(SkillType.MINING, xpAmount);
        } catch (Exception e) {
            this.lastStatus = "skill.xp:mining_error=" + e.getMessage();
        }
    }

    public void addBuildingXpFromBlock(int blocksPlaced) {
        try {
            addXp(SkillType.BUILDING, Math.max(1, blocksPlaced));
        } catch (Exception e) {
            this.lastStatus = "skill.xp:building_error=" + e.getMessage();
        }
    }

    public void addFarmingXpFromHarvest(int cropsHarvested) {
        try {
            addXp(SkillType.FARMING, Math.max(1, cropsHarvested * 3));
        } catch (Exception e) {
            this.lastStatus = "skill.xp:farming_error=" + e.getMessage();
        }
    }

    public int getLevel(SkillType type) {
        return this.levels.getOrDefault(type, 1);
    }

    public int getXp(SkillType type) {
        return this.xp.getOrDefault(type, 0);
    }

    public int xpForNextLevel(int currentLevel) {
        return (int) (BASE_XP_PER_LEVEL * Math.pow(LEVEL_SCALING, currentLevel - 1));
    }

    public float progressToNextLevel(SkillType type) {
        int currentXp = this.xp.getOrDefault(type, 0);
        int required = xpForNextLevel(this.levels.getOrDefault(type, 1));
        return required > 0 ? (float) currentXp / required : 0.0F;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public String lastLevelUpSkill() {
        return this.lastLevelUpSkill;
    }

    public void clearLevelUpNotification() {
        this.lastLevelUpSkill = "";
    }

    public Map<SkillType, Integer> allLevels() {
        return new EnumMap<>(this.levels);
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound xpNbt = new NbtCompound();
        NbtCompound levelNbt = new NbtCompound();
        for (SkillType type : SkillType.values()) {
            xpNbt.putInt(type.code(), this.xp.getOrDefault(type, 0));
            levelNbt.putInt(type.code(), this.levels.getOrDefault(type, 1));
        }
        nbt.put(XP_KEY, xpNbt);
        nbt.put(LEVEL_KEY, levelNbt);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            if (nbt.contains(XP_KEY)) {
                NbtCompound xpNbt = nbt.getCompound(XP_KEY);
                for (SkillType type : SkillType.values()) {
                    if (xpNbt.contains(type.code())) {
                        this.xp.put(type, xpNbt.getInt(type.code()));
                    }
                }
            }
            if (nbt.contains(LEVEL_KEY)) {
                NbtCompound levelNbt = nbt.getCompound(LEVEL_KEY);
                for (SkillType type : SkillType.values()) {
                    if (levelNbt.contains(type.code())) {
                        this.levels.put(type, levelNbt.getInt(type.code()));
                    }
                }
            }
        } catch (Exception e) {
            this.lastStatus = "skill.xp:load_error=" + e.getMessage();
        }
    }
}
