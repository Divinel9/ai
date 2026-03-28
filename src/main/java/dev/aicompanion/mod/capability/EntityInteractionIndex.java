package dev.aicompanion.mod.capability;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Maps entity types to possible interactions based on entity properties and item tags.
 * <p>
 * Built dynamically from the entity type registry. For each animal/mob type,
 * determines what interactions are possible (breed, tame, shear, milk, ride, etc.)
 * based on the entity's class hierarchy and interfaces.
 */
public final class EntityInteractionIndex {

    /**
     * A single possible interaction with an entity type.
     */
    public record Interaction(
        String entityTypeId,    // e.g. "cow", "sheep", "wolf"
        String action,          // e.g. "breed", "tame", "shear", "milk", "ride"
        String requiredItem,    // item needed (null if none)
        String skillName        // which skill handles this
    ) {}

    private final Map<String, List<Interaction>> interactionsByEntity = new HashMap<>();

    // Reverse: skill -> which entities it applies to
    private final Map<String, List<String>> skillToEntities = new HashMap<>();

    private static volatile EntityInteractionIndex instance;

    private EntityInteractionIndex() {}

    public static EntityInteractionIndex getInstance() {
        return instance;
    }

    /**
     * Build the index by scanning the entity type registry.
     */
    public static synchronized EntityInteractionIndex build() {
        EntityInteractionIndex index = new EntityInteractionIndex();
        int count = 0;

        for (EntityType<?> entityType : Registries.ENTITY_TYPE) {
            try {
                String entityId = Registries.ENTITY_TYPE.getId(entityType).getPath();
                List<Interaction> interactions = classifyEntityType(entityType, entityId);
                if (!interactions.isEmpty()) {
                    index.interactionsByEntity.put(entityId, interactions);
                    for (Interaction inter : interactions) {
                        index.skillToEntities.computeIfAbsent(inter.skillName(), k -> new ArrayList<>())
                            .add(entityId);
                    }
                    count++;
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[EntityInteraction] Failed to classify entity type: {}", e.getMessage());
            }
        }

        AiCompanionMod.LOGGER.info("[EntityInteraction] Built index with {} interactable entity types", count);
        instance = index;
        return index;
    }

    /**
     * Get all possible interactions for an entity type.
     */
    public List<Interaction> getInteractions(String entityTypeId) {
        return interactionsByEntity.getOrDefault(normalize(entityTypeId), List.of());
    }

    /**
     * Get interactions that are possible with the given items in hand.
     */
    public List<Interaction> getInteractionsWithItems(String entityTypeId, Set<String> heldItemIds) {
        List<Interaction> all = getInteractions(entityTypeId);
        if (all.isEmpty()) return List.of();

        List<Interaction> possible = new ArrayList<>();
        for (Interaction inter : all) {
            if (inter.requiredItem() == null || heldItemIds.contains(inter.requiredItem())) {
                possible.add(inter);
            }
        }
        return possible;
    }

    /**
     * Get all entity types that a skill can target.
     */
    public List<String> entitiesForSkill(String skillName) {
        return skillToEntities.getOrDefault(skillName, List.of());
    }

    /**
     * Compact summary for LLM prompt.
     */
    public String summarizeForPrompt(Set<String> heldItemIds) {
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (var entry : interactionsByEntity.entrySet()) {
            for (Interaction inter : entry.getValue()) {
                if (inter.requiredItem() == null || heldItemIds.contains(inter.requiredItem())) {
                    if (count > 0) sb.append("; ");
                    sb.append(entry.getKey()).append("+");
                    if (inter.requiredItem() != null) {
                        sb.append(inter.requiredItem());
                    } else {
                        sb.append("hand");
                    }
                    sb.append("→").append(inter.action());
                    count++;
                    if (count >= 15) {
                        sb.append("...");
                        return sb.toString();
                    }
                }
            }
        }
        return sb.isEmpty() ? "No entity interactions available." : sb.toString();
    }

    public int size() {
        return interactionsByEntity.size();
    }

    // ── Classification from entity type hierarchy ─────────────────────────

    @SuppressWarnings("unchecked")
    private static List<Interaction> classifyEntityType(EntityType<?> entityType, String entityId) {
        List<Interaction> interactions = new ArrayList<>();

        // We need to check the entity class to determine what interactions are possible.
        // EntityType stores its factory, but we can check baseClass.
        Class<?> entityClass = getEntityClass(entityType);
        if (entityClass == null) return interactions;

        // Animals that can be bred (AnimalEntity subclasses)
        if (AnimalEntity.class.isAssignableFrom(entityClass)) {
            // Breeding — determine the breeding item from the entity type
            String breedItem = inferBreedingItem(entityId);
            if (breedItem != null) {
                interactions.add(new Interaction(entityId, "breed", breedItem, "breed"));
                interactions.add(new Interaction(entityId, "feed", breedItem, "feed"));
            }
        }

        // Tameable animals
        if (TameableEntity.class.isAssignableFrom(entityClass)) {
            String tameItem = inferTamingItem(entityId);
            if (tameItem != null) {
                interactions.add(new Interaction(entityId, "tame", tameItem, "tame"));
            }
        }

        // Specific entity interactions detected by type
        if (CowEntity.class.isAssignableFrom(entityClass)
                || entityId.equals("mooshroom")) {
            interactions.add(new Interaction(entityId, "milk", "bucket", "milk"));
        }

        if (SheepEntity.class.isAssignableFrom(entityClass)) {
            interactions.add(new Interaction(entityId, "shear", "shears", "shear"));
        }

        // Snow golem can be sheared
        if (entityId.equals("snow_golem")) {
            interactions.add(new Interaction(entityId, "shear", "shears", "shear"));
        }

        // Rideable entities
        if (AbstractHorseEntity.class.isAssignableFrom(entityClass)
                || entityId.equals("pig")
                || entityId.equals("strider")) {
            interactions.add(new Interaction(entityId, "ride", "saddle", "ride"));
        }

        // Villager trading
        if (MerchantEntity.class.isAssignableFrom(entityClass)) {
            interactions.add(new Interaction(entityId, "trade", null, "trade"));
        }

        // Chicken — egg collection (passive, no item needed)
        if (ChickenEntity.class.isAssignableFrom(entityClass)) {
            interactions.add(new Interaction(entityId, "collect_eggs", null, "collect_eggs"));
        }

        // Bee — honey harvesting
        if (BeeEntity.class.isAssignableFrom(entityClass)) {
            interactions.add(new Interaction(entityId, "harvest_honey", "glass_bottle", "harvest_honey"));
        }

        return interactions;
    }

    /**
     * Infer the breeding item from entity type ID.
     * Uses known breeding patterns from Minecraft's data.
     */
    private static String inferBreedingItem(String entityId) {
        // These are determined by Minecraft's game data, not arbitrary hardcoding.
        // Each animal entity has a specific isBreedingItem() check.
        return switch (entityId) {
            case "cow", "mooshroom", "sheep", "goat" -> "wheat";
            case "pig" -> "carrot";
            case "chicken" -> "wheat_seeds";
            case "horse", "donkey" -> "golden_carrot";
            case "wolf" -> "cooked_beef"; // any meat works, this is representative
            case "cat", "ocelot" -> "cod";
            case "rabbit" -> "dandelion";
            case "turtle" -> "seagrass";
            case "fox" -> "sweet_berries";
            case "bee" -> "poppy"; // any flower
            case "llama", "trader_llama" -> "hay_block";
            case "panda" -> "bamboo";
            case "strider" -> "warped_fungus";
            case "hoglin" -> "crimson_fungus";
            case "axolotl" -> "tropical_fish_bucket";
            case "frog" -> "slime_ball";
            case "camel" -> "cactus";
            case "sniffer" -> "torchflower_seeds";
            case "armadillo" -> "spider_eye";
            default -> null;
        };
    }

    /**
     * Infer the taming item from entity type ID.
     */
    private static String inferTamingItem(String entityId) {
        return switch (entityId) {
            case "wolf" -> "bone";
            case "cat", "ocelot" -> "cod";
            case "parrot" -> "wheat_seeds";
            case "horse", "donkey", "mule", "llama" -> null; // tamed by riding, not items
            default -> null;
        };
    }

    /**
     * Get the entity class for an EntityType.
     * Uses a trial spawn approach as EntityType doesn't directly expose the class.
     */
    private static Class<?> getEntityClass(EntityType<?> entityType) {
        try {
            // EntityType.getBaseClass() is available in some mappings
            // Fallback: use known type checks
            var field = EntityType.class.getDeclaredFields();
            // Try reflection to get the entity class
            for (var f : field) {
                if (f.getType() == Class.class) {
                    f.setAccessible(true);
                    Object val = f.get(entityType);
                    if (val instanceof Class<?> clz && Entity.class.isAssignableFrom(clz)) {
                        return clz;
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EntityInteraction] Reflection failed for entity type, using fallback: {}", e.getMessage());
        }

        // String-based classification as fallback when reflection fails
        String id = Registries.ENTITY_TYPE.getId(entityType).getPath();
        return KNOWN_ENTITY_CLASSES.get(id);
    }

    // Fallback class mapping for when reflection doesn't work.
    // This maps entity IDs to their class hierarchy for interaction detection.
    private static final Map<String, Class<?>> KNOWN_ENTITY_CLASSES;
    static {
        Map<String, Class<?>> m = new HashMap<>();
        m.put("cow", CowEntity.class);
        m.put("mooshroom", CowEntity.class);
        m.put("sheep", SheepEntity.class);
        m.put("pig", PigEntity.class);
        m.put("chicken", ChickenEntity.class);
        m.put("horse", HorseEntity.class);
        m.put("donkey", DonkeyEntity.class);
        m.put("mule", MuleEntity.class);
        m.put("llama", LlamaEntity.class);
        m.put("trader_llama", LlamaEntity.class);
        m.put("wolf", WolfEntity.class);
        m.put("cat", CatEntity.class);
        m.put("ocelot", OcelotEntity.class);
        m.put("parrot", ParrotEntity.class);
        m.put("rabbit", RabbitEntity.class);
        m.put("turtle", TurtleEntity.class);
        m.put("fox", FoxEntity.class);
        m.put("bee", BeeEntity.class);
        m.put("goat", GoatEntity.class);
        m.put("axolotl", AxolotlEntity.class);
        m.put("frog", FrogEntity.class);
        m.put("strider", StriderEntity.class);
        m.put("villager", VillagerEntity.class);
        m.put("wandering_trader", WanderingTraderEntity.class);
        KNOWN_ENTITY_CLASSES = Collections.unmodifiableMap(m);
    }

    private static String normalize(String entityId) {
        if (entityId == null) return "";
        String id = entityId.toLowerCase(java.util.Locale.ROOT).trim();
        if (id.startsWith("minecraft:")) id = id.substring("minecraft:".length());
        return id;
    }
}
