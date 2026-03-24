package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgeMobDB {
    private static final Map<String, MobInfo> MOBS = new HashMap<>();

    static {
        add("zombie", new MobInfo("zombie", 20, 3, List.of("rotten_flesh"), "hostile", "Spawns in darkness, burns in sunlight", "Fire, smite enchantment"));
        add("skeleton", new MobInfo("skeleton", 20, 4, List.of("bone", "arrow"), "hostile", "Spawns in darkness, uses bow", "Shield blocking, close combat"));
        add("creeper", new MobInfo("creeper", 20, 0, List.of("gunpowder"), "hostile", "Silent approach, explodes near player", "Keep distance, sprint attack"));
        add("spider", new MobInfo("spider", 16, 2, List.of("string", "spider_eye"), "neutral_night", "Hostile at night, climbs walls", "Bane of arthropods"));
        add("enderman", new MobInfo("enderman", 40, 7, List.of("ender_pearl"), "neutral", "Teleports, hostile when looked at", "Avoid eye contact, water"));
        add("witch", new MobInfo("witch", 26, 0, List.of("glass_bottle", "glowstone_dust", "redstone", "sugar", "stick"), "hostile", "Throws harmful potions", "Rush attack, fire resistance"));
        add("blaze", new MobInfo("blaze", 20, 5, List.of("blaze_rod"), "hostile", "Flies, shoots fireballs, in Nether fortress", "Snowballs, fire resistance"));
        add("ghast", new MobInfo("ghast", 10, 6, List.of("ghast_tear", "gunpowder"), "hostile", "Flies in Nether, shoots explosive fireballs", "Deflect fireballs, bow"));
        add("wither_skeleton", new MobInfo("wither_skeleton", 20, 8, List.of("coal", "bone", "wither_skeleton_skull"), "hostile", "Nether fortress, inflicts wither", "Shield, smite enchantment"));
        add("phantom", new MobInfo("phantom", 20, 6, List.of("phantom_membrane"), "hostile", "Spawns when player hasn't slept 3+ days", "Sleep regularly, bow"));
        add("drowned", new MobInfo("drowned", 20, 3, List.of("rotten_flesh", "copper_ingot", "trident"), "hostile", "Underwater zombie, may throw tridents", "Shield, ranged attacks"));
        add("iron_golem", new MobInfo("iron_golem", 100, 21, List.of("iron_ingot", "poppy"), "neutral", "Village protector, very strong", "Do not attack villages"));
        add("warden", new MobInfo("warden", 500, 30, List.of(), "hostile", "Deep dark, blind, uses sound/smell", "Sneak, avoid completely, do not fight"));
        add("ender_dragon", new MobInfo("ender_dragon", 200, 10, List.of("dragon_egg"), "boss", "End boss, destroy end crystals first", "Destroy crystals, bow, beds"));
        add("wither", new MobInfo("wither", 300, 12, List.of("nether_star"), "boss", "Summoned with soul sand + skulls, flies", "Smite, strength potions, bedrock trap"));
        add("piglin", new MobInfo("piglin", 16, 5, List.of("gold_ingot"), "neutral", "Nether, hostile without gold armor, barters", "Wear gold armor, barter gold"));
        add("villager", new MobInfo("villager", 20, 0, List.of(), "passive", "Trades, different professions", "Protect, trade with"));
        add("cow", new MobInfo("cow", 10, 0, List.of("leather", "raw_beef"), "passive", "Breedable with wheat, milkable", "Breed for food"));
        add("sheep", new MobInfo("sheep", 8, 0, List.of("wool", "raw_mutton"), "passive", "Breedable with wheat, shearable", "Shear for wool"));
        add("chicken", new MobInfo("chicken", 4, 0, List.of("feather", "raw_chicken", "egg"), "passive", "Breedable with seeds, lays eggs", "Breed for food and feathers"));
    }

    public Optional<MobInfo> lookup(String mobName) {
        try {
            return Optional.ofNullable(MOBS.get(mobName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeMobDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<MobInfo> getByBehavior(String behavior) {
        try {
            String lower = behavior.toLowerCase(Locale.ROOT);
            List<MobInfo> results = new ArrayList<>();
            for (MobInfo mob : MOBS.values()) {
                if (mob.behavior().contains(lower)) {
                    results.add(mob);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeMobDB.getByBehavior failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<MobInfo> getByDrop(String drop) {
        try {
            String lower = drop.toLowerCase(Locale.ROOT);
            List<MobInfo> results = new ArrayList<>();
            for (MobInfo mob : MOBS.values()) {
                for (String d : mob.drops()) {
                    if (d.contains(lower)) {
                        results.add(mob);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeMobDB.getByDrop failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (MobInfo mob : MOBS.values()) {
                if (mob.name().contains(lower) || mob.spawnConditions().toLowerCase(Locale.ROOT).contains(lower)
                        || mob.weaknesses().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add("Mob: " + mob.name() + " (HP:" + mob.health() + " ATK:" + mob.damage()
                        + " " + mob.behavior() + ") - " + mob.spawnConditions() + " | Weakness: " + mob.weaknesses());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeMobDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int mobCount() {
        return MOBS.size();
    }

    private static void add(String key, MobInfo info) {
        MOBS.put(key, info);
    }

    public record MobInfo(String name, int health, int damage, List<String> drops, String behavior, String spawnConditions, String weaknesses) {}
}
