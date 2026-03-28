package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.skill.impl.*;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Single source of truth for all skill metadata, factory creation,
 * prompt catalog generation, and fast-path route definitions.
 * <p>
 * Every skill in the mod is registered here. No other class should
 * maintain a parallel list of skill names.
 */
public final class DefaultSkillRegistry implements SkillRegistry {

    @FunctionalInterface
    private interface SkillFactory {
        Skill create(JsonObject args);
    }

    private static final class Entry {
        final SkillDescriptor descriptor;
        final SkillFactory factory;

        Entry(SkillDescriptor descriptor, SkillFactory factory) {
            this.descriptor = descriptor;
            this.factory = factory;
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final List<RouteDescriptor> routes = new ArrayList<>();

    public DefaultSkillRegistry() {
        registerAll();
    }

    // ── SkillRegistry interface ─────────────────────────────────────────────

    @Override
    public Skill create(String skillName, JsonObject args) {
        String resolved = resolveAlias(skillName);
        Entry entry = entries.get(resolved);
        if (entry == null) {
            return null;
        }
        JsonObject safeArgs = args != null ? args : new JsonObject();
        return entry.factory.create(safeArgs);
    }

    @Override
    public SkillDescriptor descriptor(String skillName) {
        String resolved = resolveAlias(skillName);
        Entry entry = entries.get(resolved);
        return entry != null ? entry.descriptor : null;
    }

    @Override
    public List<PromptSkillDescriptor> promptCatalog() {
        return entries.values().stream()
            .filter(e -> e.descriptor.promptVisible())
            .map(e -> new PromptSkillDescriptor(
                e.descriptor.name(),
                e.descriptor.exampleArgs(),
                e.descriptor.explicitRequestOnly()))
            .collect(Collectors.toUnmodifiableList());
    }

    @Override
    public List<String> promptVisibleSkillNames() {
        return entries.values().stream()
            .filter(e -> e.descriptor.promptVisible())
            .map(e -> e.descriptor.name())
            .collect(Collectors.toUnmodifiableList());
    }

    @Override
    public List<RouteDescriptor> fastPathRoutes() {
        return Collections.unmodifiableList(routes);
    }

    @Override
    public List<String> allSkillNames() {
        return List.copyOf(entries.keySet());
    }

    // ── Alias resolution ────────────────────────────────────────────────────

    private String resolveAlias(String name) {
        if (entries.containsKey(name)) {
            return name;
        }
        for (Entry entry : entries.values()) {
            if (entry.descriptor.aliases().contains(name)) {
                return entry.descriptor.name();
            }
        }
        return name;
    }

    // ── Registration ────────────────────────────────────────────────────────

    private void register(SkillDescriptor desc, SkillFactory factory) {
        entries.put(desc.name(), new Entry(desc, factory));
    }

    private void registerRoute(String skillName, List<String> phrases, boolean needsArgs) {
        routes.add(new RouteDescriptor(skillName, phrases, needsArgs));
    }

    // ── All skill registrations ─────────────────────────────────────────────

    private void registerAll() {
        // -- Movement & Navigation --

        register(
            new SkillDescriptor("goto", true, true, false,
                List.of("go", "move", "walk"),
                List.of("{\"x\":100,\"y\":64,\"z\":-200}", "{\"target\":\"home\"}")),
            args -> new GotoSkill(
                getInt(args, "x", 0),
                getInt(args, "y", 64),
                getInt(args, "z", 0))
        );
        registerRoute("goto", List.of("go to", "move to", "walk to"), true);

        register(
            new SkillDescriptor("follow", true, true, false,
                List.of("come", "follow me"),
                List.of()),
            args -> new FollowSkill()
        );
        registerRoute("follow", List.of("follow", "follow me", "come here", "come"), false);

        register(
            new SkillDescriptor("stay", true, true, false,
                List.of("wait", "stop"),
                List.of()),
            args -> new StaySkill()
        );
        registerRoute("stay", List.of("stay", "wait", "stop", "stay here"), false);

        register(
            new SkillDescriptor("explore", true, true, false,
                List.of("wander"),
                List.of("{\"direction\":\"north\"}")),
            args -> new ExploreSkill(getStr(args, "direction", ""))
        );
        registerRoute("explore", List.of("explore", "go explore"), false);

        register(
            new SkillDescriptor("retreat", true, true, false,
                List.of("run away", "back off"),
                List.of()),
            args -> new GotoSkill(
                getInt(args, "x", 0),
                getInt(args, "y", 64),
                getInt(args, "z", 0))
        );

        register(
            new SkillDescriptor("flee", true, true, false,
                List.of("escape"),
                List.of()),
            args -> new FleeSkill()
        );
        registerRoute("flee", List.of("flee", "run away", "escape"), false);

        register(
            new SkillDescriptor("patrol", true, true, false,
                List.of(),
                List.of("{\"radius\":16}")),
            args -> new PatrolSkill(BlockPos.ORIGIN, getInt(args, "radius", 16))
        );

        register(
            new SkillDescriptor("guard_area", true, true, false,
                List.of("guard"),
                List.of("{\"radius\":8}")),
            args -> new GuardAreaSkill(BlockPos.ORIGIN, getInt(args, "radius", 8))
        );
        registerRoute("guard_area", List.of("guard", "guard here"), false);

        register(
            new SkillDescriptor("ride", true, false, false,
                List.of("mount"),
                List.of("{\"dismount\":false}")),
            args -> new RideSkill(getBool(args, "dismount", false))
        );

        register(
            new SkillDescriptor("use_portal", true, false, false,
                List.of("portal"),
                List.of("{\"dimension\":\"nether\"}")),
            args -> new UsePortalSkill(getStr(args, "dimension", ""))
        );

        register(
            new SkillDescriptor("build_bridge", true, false, false,
                List.of("bridge"),
                List.of()),
            args -> new BuildBridgeSkill()
        );

        // -- Mining & Building --

        register(
            new SkillDescriptor("mine_block", true, true, false,
                List.of("mine", "dig"),
                List.of("{\"block\":\"oak_log\",\"count\":8}")),
            args -> new MineBlockSkill(
                getStr(args, "block", "oak_log"),
                getInt(args, "count", 8))
        );
        registerRoute("mine_block", List.of("mine", "dig"), true);

        register(
            new SkillDescriptor("place_block", true, true, false,
                List.of("place", "put"),
                List.of("{\"block\":\"cobblestone\",\"x\":0,\"y\":64,\"z\":0}")),
            args -> new PlaceBlockSkill(
                getStr(args, "block", "cobblestone"),
                getInt(args, "x", 0),
                getInt(args, "y", 64),
                getInt(args, "z", 0))
        );

        register(
            new SkillDescriptor("build_structure", true, false, false,
                List.of("build"),
                List.of("{\"type\":\"shelter\"}", "{\"type\":\"house\",\"x\":120,\"y\":64,\"z\":-32}")),
            args -> new BuildStructureSkill(
                getStr(args, "type", "shelter"),
                new BlockPos(getInt(args, "x", 0), getInt(args, "y", 64), getInt(args, "z", 0)))
        );
        registerRoute("build_structure", List.of("build"), true);

        register(
            new SkillDescriptor("dig_area", true, false, false,
                List.of("excavate", "tunnel"),
                List.of("{\"length\":8,\"width\":1,\"height\":2,\"direction\":\"forward\"}")),
            args -> new DigAreaSkill()
        );

        register(
            new SkillDescriptor("light_area", true, true, false,
                List.of("light"),
                List.of()),
            args -> new LightAreaSkill()
        );
        registerRoute("light_area", List.of("light up", "place torches"), false);

        // -- Combat --

        register(
            new SkillDescriptor("attack", true, true, false,
                List.of("fight", "kill"),
                List.of("{\"target\":\"hostile\"}")),
            args -> new AttackSkill(getStr(args, "target", "hostile"))
        );
        registerRoute("attack", List.of("attack", "fight", "kill"), true);

        register(
            new SkillDescriptor("defend", true, true, false,
                List.of("protect"),
                List.of()),
            args -> new DefendSkill()
        );
        registerRoute("defend", List.of("defend", "protect me"), false);

        register(
            new SkillDescriptor("equip_best_weapon", true, true, false,
                List.of("equip weapon"),
                List.of()),
            args -> new EquipBestWeaponSkill()
        );

        register(
            new SkillDescriptor("equip_item", true, true, false,
                List.of("equip", "wear", "hold"),
                List.of("{\"item\":\"diamond_sword\"}", "{\"item\":\"iron_helmet\"}")),
            args -> new EquipItemSkill(getStr(args, "item", ""))
        );
        registerRoute("equip_item", List.of("equip", "wear", "hold"), true);

        register(
            new SkillDescriptor("use_item", true, true, false,
                List.of("use", "drink", "throw"),
                List.of("{\"item\":\"healing_potion\"}", "{\"item\":\"ender_pearl\"}")),
            args -> new UseItemSkill(getStr(args, "item", ""))
        );
        registerRoute("use_item", List.of("use", "drink", "throw"), true);

        // -- Farming & Gathering --

        register(
            new SkillDescriptor("harvest_crops", true, true, false,
                List.of("harvest"),
                List.of()),
            args -> new HarvestCropsSkill()
        );
        registerRoute("harvest_crops", List.of("harvest", "harvest crops"), false);

        register(
            new SkillDescriptor("till_soil", true, false, false,
                List.of("till"),
                List.of()),
            args -> new TillSoilSkill()
        );

        register(
            new SkillDescriptor("plant_seed", true, false, false,
                List.of("plant"),
                List.of()),
            args -> new PlantSeedSkill()
        );

        register(
            new SkillDescriptor("fish", true, false, false,
                List.of("fishing"),
                List.of()),
            args -> new FishSkill()
        );
        registerRoute("fish", List.of("fish", "go fishing"), false);

        register(
            new SkillDescriptor("collect_eggs", true, false, false,
                List.of("eggs"),
                List.of()),
            args -> new CollectEggsSkill()
        );

        register(
            new SkillDescriptor("harvest_honey", true, false, false,
                List.of("honey"),
                List.of()),
            args -> new HarvestHoneySkill()
        );

        register(
            new SkillDescriptor("pickup_items", true, true, false,
                List.of("pickup", "pick up"),
                List.of()),
            args -> new PickupItemsSkill()
        );
        registerRoute("pickup_items", List.of("pick up items", "pickup"), false);

        // -- Animal Husbandry --

        register(
            new SkillDescriptor("feed", true, false, false,
                List.of(),
                List.of()),
            args -> new FeedSkill()
        );

        register(
            new SkillDescriptor("breed", true, false, false,
                List.of(),
                List.of()),
            args -> new BreedSkill()
        );

        register(
            new SkillDescriptor("shear", true, false, false,
                List.of(),
                List.of()),
            args -> new ShearSkill()
        );

        register(
            new SkillDescriptor("milk", true, false, false,
                List.of(),
                List.of()),
            args -> new MilkSkill()
        );

        register(
            new SkillDescriptor("tame", true, false, false,
                List.of(),
                List.of()),
            args -> new TameSkill()
        );

        // -- Crafting & Processing --

        register(
            new SkillDescriptor("craft", true, true, false,
                List.of("make"),
                List.of("{\"item\":\"wooden_pickaxe\",\"count\":1}")),
            args -> new CraftSkill(
                getStr(args, "item", ""),
                getInt(args, "count", 1))
        );
        registerRoute("craft", List.of("craft", "make"), true);

        register(
            new SkillDescriptor("smelt", true, true, false,
                List.of("furnace"),
                List.of("{\"item\":\"iron_ore\",\"count\":8}")),
            args -> new SmeltSkill(
                getStr(args, "item", ""),
                getInt(args, "count", 8))
        );
        registerRoute("smelt", List.of("smelt"), true);

        register(
            new SkillDescriptor("cook", true, true, false,
                List.of(),
                List.of("{\"food\":\"beef\"}")),
            args -> new CookSkill(getStr(args, "food", ""))
        );
        registerRoute("cook", List.of("cook"), true);

        register(
            new SkillDescriptor("brew", true, false, false,
                List.of(),
                List.of("{\"potion\":\"healing\"}")),
            args -> new BrewSkill(getStr(args, "potion", "healing"))
        );

        register(
            new SkillDescriptor("repair", true, false, false,
                List.of("fix"),
                List.of()),
            args -> new RepairSkill()
        );

        register(
            new SkillDescriptor("enchant", true, false, false,
                List.of(),
                List.of()),
            args -> new EnchantSkill()
        );

        // -- Inventory Management --

        register(
            new SkillDescriptor("store", true, true, false,
                List.of("put away"),
                List.of()),
            args -> new StoreSkill()
        );
        registerRoute("store", List.of("store", "put away"), false);

        register(
            new SkillDescriptor("take", true, true, false,
                List.of("get", "fetch"),
                List.of("{\"item\":\"iron_ingot\"}")),
            args -> new TakeSkill(getStr(args, "item", ""))
        );
        registerRoute("take", List.of("take", "get", "fetch"), true);

        register(
            new SkillDescriptor("sort_inventory", true, false, false,
                List.of("sort"),
                List.of()),
            args -> new SortInventorySkill()
        );
        registerRoute("sort_inventory", List.of("sort inventory", "sort"), false);

        register(
            new SkillDescriptor("give_item", true, true, false,
                List.of("give"),
                List.of("{\"item\":\"diamond\",\"count\":1}")),
            args -> new GiveItemSkill(
                getStr(args, "item", ""),
                getInt(args, "count", 1))
        );
        registerRoute("give_item", List.of("give me", "hand over"), true);

        register(
            new SkillDescriptor("return_item", true, true, false,
                List.of("return"),
                List.of("{\"item\":\"diamond\",\"count\":1}")),
            args -> new ReturnItemSkill(
                getStr(args, "item", ""),
                getInt(args, "count", 1))
        );

        register(
            new SkillDescriptor("drop_item", true, true, false,
                List.of("drop"),
                List.of("{\"item\":\"cobblestone\",\"count\":1}")),
            args -> new DropItemSkill(
                getStr(args, "item", ""),
                getInt(args, "count", 1))
        );
        registerRoute("drop_item", List.of("drop"), true);

        register(
            new SkillDescriptor("accept_item", true, true, false,
                List.of("accept", "take this"),
                List.of()),
            args -> new AcceptItemSkill()
        );

        // -- Survival --

        register(
            new SkillDescriptor("eat", true, true, false,
                List.of("food"),
                List.of()),
            args -> new EatSkill()
        );
        registerRoute("eat", List.of("eat"), false);

        register(
            new SkillDescriptor("sleep", true, false, false,
                List.of("bed"),
                List.of()),
            args -> new SleepSkill()
        );
        registerRoute("sleep", List.of("sleep", "go to bed"), false);

        // -- Villager Interaction --

        register(
            new SkillDescriptor("trade", true, false, false,
                List.of(),
                List.of("{\"item\":\"emerald\",\"count\":1}")),
            args -> new TradeSkill(
                getStr(args, "item", ""),
                getInt(args, "count", 1))
        );

        register(
            new SkillDescriptor("find_villager", true, false, false,
                List.of("find"),
                List.of("{\"profession\":\"librarian\"}")),
            args -> new FindVillagerSkill(getStr(args, "profession", ""))
        );

        // -- Information & Observation --

        register(
            new SkillDescriptor("scan_area", true, false, true,
                List.of("scan", "look around"),
                List.of("{\"radius\":16}")),
            args -> new ScanAreaSkill(getInt(args, "radius", 16))
        );
        registerRoute("scan_area", List.of("scan", "look around", "what's nearby"), false);

        // -- Emote --

        register(
            new SkillDescriptor("emote", true, false, false,
                List.of("wave", "dance", "nod"),
                List.of("{\"emote\":\"wave\"}")),
            args -> new EmoteSkill(getStr(args, "emote", "wave"))
        );
    }

    // ── JSON helpers ────────────────────────────────────────────────────────

    private static String getStr(JsonObject obj, String key, String defaultValue) {
        if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
            return obj.get(key).getAsString();
        }
        return defaultValue;
    }

    private static int getInt(JsonObject obj, String key, int defaultValue) {
        if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
            try {
                return obj.get(key).getAsInt();
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private static boolean getBool(JsonObject obj, String key, boolean defaultValue) {
        if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
            return obj.get(key).getAsBoolean();
        }
        return defaultValue;
    }
}
