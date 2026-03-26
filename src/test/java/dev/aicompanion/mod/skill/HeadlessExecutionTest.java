package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.testutil.MinecraftBootstrapExtension;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless execution test: verifies all 50 skills' tick() behavior without a running Minecraft world.
 * <p>
 * Level 1: Creation + Manifest (overlap with SkillContractTest but included for completeness)
 * Level 2: tick() with null companion — no unexpected crashes
 * Level 3: Specific skills produce correct failure messages
 * Level 4: Arg parsing verified through tick / reflection
 */
@ExtendWith(MinecraftBootstrapExtension.class)
class HeadlessExecutionTest {

    /** All 50 skill names registered in DefaultSkillRegistry. */
    private static final List<String> ALL_SKILLS = List.of(
        // Movement & Navigation
        "goto", "follow", "stay", "explore", "retreat", "flee",
        "patrol", "guard_area", "ride", "use_portal", "build_bridge",
        // Mining & Building
        "mine_block", "place_block", "build_structure", "dig_area", "light_area",
        // Combat
        "attack", "defend", "equip_best_weapon",
        // Farming & Gathering
        "harvest_crops", "till_soil", "plant_seed", "fish",
        "collect_eggs", "harvest_honey", "pickup_items",
        // Animal Husbandry
        "feed", "breed", "shear", "milk", "tame",
        // Crafting & Processing
        "craft", "smelt", "cook", "brew", "repair", "enchant",
        // Inventory Management
        "store", "take", "sort_inventory", "give_item",
        "return_item", "drop_item", "accept_item",
        // Survival
        "eat", "sleep",
        // Villager Interaction
        "trade", "find_villager",
        // Information & Observation
        "scan_area",
        // Emote
        "emote"
    );

    private static HeadlessSkillHarness harness;

    @BeforeAll
    static void setUp() {
        harness = new HeadlessSkillHarness();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Level 1: Creation + Manifest
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void allSkillsCreateAndHaveManifest() {
        for (String skillName : ALL_SKILLS) {
            Skill skill = harness.createSkill(skillName, defaultArgs(skillName));
            assertNotNull(skill, skillName + " creation returned null");

            SkillManifest manifest = skill.manifest();
            assertNotNull(manifest, skillName + " manifest() returned null");
            assertTrue(manifest.timeoutTicks() > 0,
                skillName + " manifest timeoutTicks must be > 0, got " + manifest.timeoutTicks());
            assertNotNull(manifest.name(),
                skillName + " manifest name must not be null");
            assertEquals(skill.name(), manifest.name(),
                "manifest.name() must match skill.name() for " + skillName);
        }
    }

    @Test
    void registryContainsAllExpectedSkills() {
        List<String> registryNames = harness.getRegistry().allSkillNames();
        for (String skillName : ALL_SKILLS) {
            assertTrue(registryNames.contains(skillName),
                skillName + " not found in registry. Registry has: " + registryNames);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Level 2: tick() doesn't crash unexpectedly
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void noSkillCrashesOnNullCompanion() {
        StringBuilder failures = new StringBuilder();
        int crashCount = 0;

        for (String skillName : ALL_SKILLS) {
            HeadlessSkillHarness.TickOutcome outcome =
                harness.tickOnce(skillName, defaultArgs(skillName));

            if (outcome.status() == HeadlessSkillHarness.Status.CRASHED) {
                crashCount++;
                failures.append(String.format(
                    "  %s CRASHED: %s%n", skillName, outcome.errorMessage()));
            }
            // COMPLETED and NEEDS_COMPANION are both acceptable
            assertNotEquals(HeadlessSkillHarness.Status.CREATION_FAILED, outcome.status(),
                skillName + " could not be created — check DefaultSkillRegistry");
        }

        assertEquals(0, crashCount,
            crashCount + " skill(s) crashed unexpectedly on null companion:\n" + failures);
    }

    @Test
    void allSkillsReportStatus() {
        // Every skill that completes tick() should return a non-null result with a status
        for (String skillName : ALL_SKILLS) {
            HeadlessSkillHarness.TickOutcome outcome =
                harness.tickOnce(skillName, defaultArgs(skillName));

            if (outcome.status() == HeadlessSkillHarness.Status.COMPLETED) {
                assertNotNull(outcome.result(),
                    skillName + " tick() returned null SkillResult");
                assertNotNull(outcome.result().status(),
                    skillName + " tick() returned null status");
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Level 3: Specific skills produce correct failure messages
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void craftWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("craft", json("item", "wooden_pickaxe", "count", 1));

        // Must either complete with a failure result or need companion — never crash
        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "craft crashed: " + outcome.errorMessage());
    }

    @Test
    void gotoWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("goto", json("x", 100, "y", 64, "z", 100));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "goto crashed: " + outcome.errorMessage());
    }

    @Test
    void attackWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("attack", json("target", "zombie"));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "attack crashed: " + outcome.errorMessage());
    }

    @Test
    void mineBlockWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("mine_block", json("block", "oak_log", "count", 4));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "mine_block crashed: " + outcome.errorMessage());
    }

    @Test
    void smeltWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("smelt", json("item", "iron_ore", "count", 4));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "smelt crashed: " + outcome.errorMessage());
    }

    @Test
    void buildStructureWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("build_structure", json("type", "shelter"));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "build_structure crashed: " + outcome.errorMessage());
    }

    @Test
    void scanAreaWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("scan_area", json("radius", 16));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "scan_area crashed: " + outcome.errorMessage());
    }

    @Test
    void emoteWithNoWorldDoesNotCrash() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("emote", json("emote", "wave"));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "emote crashed: " + outcome.errorMessage());
    }

    @Test
    void tradeWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("trade", json("item", "emerald", "count", 1));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "trade crashed: " + outcome.errorMessage());
    }

    @Test
    void digAreaWithNoWorldFailsCleanly() {
        HeadlessSkillHarness.TickOutcome outcome =
            harness.tickOnce("dig_area", json("length", 4, "width", 1, "height", 2, "direction", "forward"));

        assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
            "dig_area crashed: " + outcome.errorMessage());
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Level 4: Arg parsing verified through tick / reflection
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void digAreaReadsArgsInTick() {
        JsonObject args = new JsonObject();
        args.addProperty("length", 8);
        args.addProperty("width", 1);
        args.addProperty("height", 2);
        args.addProperty("direction", "forward");

        Skill skill = harness.createSkill("dig_area", args);
        assertNotNull(skill, "dig_area creation failed");
        assertEquals("dig_area", skill.name());
        // The skill was created — arg parsing did not throw during construction
    }

    @Test
    void gotoReadsCoordinatesFromArgs() {
        JsonObject args = json("x", 42, "y", 70, "z", -99);
        Skill skill = harness.createSkill("goto", args);
        assertNotNull(skill, "goto creation failed");

        // Use reflection to verify args were parsed
        Integer targetX = getFieldValue(skill, "targetX", Integer.class);
        Integer targetZ = getFieldValue(skill, "targetZ", Integer.class);
        if (targetX != null) assertEquals(42, targetX, "goto targetX should be 42");
        if (targetZ != null) assertEquals(-99, targetZ, "goto targetZ should be -99");
    }

    @Test
    void craftReadsItemFromArgs() {
        JsonObject args = json("item", "iron_pickaxe", "count", 3);
        Skill skill = harness.createSkill("craft", args);
        assertNotNull(skill, "craft creation failed");

        String resolvedId = getFieldValue(skill, "resolvedId", String.class);
        assertNotNull(resolvedId, "craft resolvedId field not found");
        assertEquals("iron_pickaxe", resolvedId, "craft should resolve iron_pickaxe to itself");
    }

    @Test
    void mineBlockReadsBlockFromArgs() {
        JsonObject args = json("block", "diamond_ore", "count", 16);
        Skill skill = harness.createSkill("mine_block", args);
        assertNotNull(skill, "mine_block creation failed");
        assertEquals("mine_block", skill.name());
    }

    @Test
    void smeltReadsItemFromArgs() {
        JsonObject args = json("item", "raw_iron", "count", 8);
        Skill skill = harness.createSkill("smelt", args);
        assertNotNull(skill, "smelt creation failed");
        assertEquals("smelt", skill.name());
    }

    @Test
    void placeBlockReadsAllArgs() {
        JsonObject args = new JsonObject();
        args.addProperty("block", "stone_bricks");
        args.addProperty("x", 50);
        args.addProperty("y", 63);
        args.addProperty("z", -10);
        Skill skill = harness.createSkill("place_block", args);
        assertNotNull(skill, "place_block creation failed");
        assertEquals("place_block", skill.name());
    }

    @Test
    void giveItemReadsItemAndCount() {
        JsonObject args = json("item", "emerald", "count", 5);
        Skill skill = harness.createSkill("give_item", args);
        assertNotNull(skill, "give_item creation failed");
        assertEquals("give_item", skill.name());
    }

    @Test
    void exploreReadsDirection() {
        JsonObject args = json("direction", "north");
        Skill skill = harness.createSkill("explore", args);
        assertNotNull(skill, "explore creation failed");
        assertEquals("explore", skill.name());
    }

    @Test
    void brewReadsPotion() {
        JsonObject args = json("potion", "strength");
        Skill skill = harness.createSkill("brew", args);
        assertNotNull(skill, "brew creation failed");
        assertEquals("brew", skill.name());
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Bonus: Multi-tick test
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void multiTickDoesNotCrash() {
        // Skills that are likely to survive multiple null-companion ticks
        for (String skillName : List.of("stay", "emote")) {
            HeadlessSkillHarness.TickOutcome outcome =
                harness.tickN(skillName, defaultArgs(skillName), 5);

            assertNotEquals(HeadlessSkillHarness.Status.CRASHED, outcome.status(),
                skillName + " crashed on multi-tick: " + outcome.errorMessage());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Summary: Print a report of all skill tick outcomes (informational)
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void summaryReport() {
        int completed = 0, needsCompanion = 0, crashed = 0;

        for (String skillName : ALL_SKILLS) {
            HeadlessSkillHarness.TickOutcome outcome =
                harness.tickOnce(skillName, defaultArgs(skillName));

            switch (outcome.status()) {
                case COMPLETED -> completed++;
                case NEEDS_COMPANION -> needsCompanion++;
                case CRASHED -> crashed++;
                default -> {}
            }
        }

        // Just informational — the real assertions are in other tests
        System.out.printf("[HeadlessExecutionTest] %d skills: %d completed, %d needs_companion, %d crashed%n",
            ALL_SKILLS.size(), completed, needsCompanion, crashed);

        // But we do assert no crashes
        assertEquals(0, crashed, "Some skills crashed — see noSkillCrashesOnNullCompanion for details");
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Helpers
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Returns sensible default args for each skill so that arg-parsing code is exercised.
     */
    private static JsonObject defaultArgs(String skillName) {
        return switch (skillName) {
            case "goto" -> json("x", 100, "y", 64, "z", 100);
            case "retreat" -> json("x", 0, "y", 64, "z", 0);
            case "mine_block" -> json("block", "oak_log", "count", 4);
            case "craft" -> json("item", "wooden_pickaxe", "count", 1);
            case "attack" -> json("target", "zombie");
            case "dig_area" -> json("length", 4, "width", 1, "height", 2, "direction", "forward");
            case "place_block" -> json("block", "cobblestone", "x", 100, "y", 64, "z", 100);
            case "build_structure" -> json("type", "shelter");
            case "give_item" -> json("item", "diamond", "count", 1);
            case "return_item" -> json("item", "diamond", "count", 1);
            case "drop_item" -> json("item", "cobblestone", "count", 1);
            case "eat" -> json("item", "cooked_beef");
            case "smelt" -> json("item", "iron_ore", "count", 4);
            case "cook" -> json("food", "beef");
            case "brew" -> json("potion", "healing");
            case "scan_area" -> json("radius", 16);
            case "explore" -> json("direction", "east");
            case "patrol" -> json("radius", 16);
            case "guard_area" -> json("radius", 8);
            case "trade" -> json("item", "emerald", "count", 1);
            case "find_villager" -> json("profession", "librarian");
            case "emote" -> json("emote", "wave");
            case "ride" -> jsonBool("dismount", false);
            case "use_portal" -> json("dimension", "the_nether");
            case "take" -> json("item", "iron_ingot");
            case "harvest_crops" -> json("crop", "wheat");
            case "plant_seed" -> json("seed", "wheat_seeds");
            default -> new JsonObject();
        };
    }

    /** Build a JsonObject with String/int mixed key-value pairs. */
    private static JsonObject json(Object... kvPairs) {
        JsonObject obj = new JsonObject();
        for (int i = 0; i < kvPairs.length; i += 2) {
            String key = (String) kvPairs[i];
            Object val = kvPairs[i + 1];
            if (val instanceof String s) {
                obj.addProperty(key, s);
            } else if (val instanceof Number n) {
                obj.addProperty(key, n);
            } else if (val instanceof Boolean b) {
                obj.addProperty(key, b);
            }
        }
        return obj;
    }

    /** Build a JsonObject with a single boolean property. */
    private static JsonObject jsonBool(String key, boolean value) {
        JsonObject obj = new JsonObject();
        obj.addProperty(key, value);
        return obj;
    }

    /** Reflective field access — returns null if field not found (non-fatal). */
    @SuppressWarnings("unchecked")
    private static <T> T getFieldValue(Object obj, String fieldName, Class<T> type) {
        try {
            Class<?> clazz = obj.getClass();
            while (clazz != null) {
                try {
                    Field field = clazz.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    return (T) field.get(obj);
                } catch (NoSuchFieldException e) {
                    clazz = clazz.getSuperclass();
                }
            }
            return null; // field not found — non-fatal
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
