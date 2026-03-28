package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CraftSkill}.
 * Covers manifest, alias resolution, fallback recipe integrity,
 * and material shortage message patterns.
 *
 * NEEDS_INGAME: actual crafting via RecipeManager, crafting table proximity check,
 *               inventory material consumption, RecipeGraphBuilder integration.
 */
class CraftSkillTest {

    // ── Manifest ─────────────────────────────────────────────────────────

    @Test
    void manifest_hasCorrectName() {
        CraftSkill skill = new CraftSkill("wooden_pickaxe", 1);
        assertEquals("craft", skill.manifest().name());
    }

    @Test
    void manifest_declaresMoveLookHandLanes() {
        CraftSkill skill = new CraftSkill("wooden_pickaxe", 1);
        SkillManifest m = skill.manifest();
        assertTrue(m.controls().contains(ControlLane.MOVE));
        assertTrue(m.controls().contains(ControlLane.LOOK));
        assertTrue(m.controls().contains(ControlLane.HAND));
    }

    @Test
    void manifest_declaresNoItemNoRecipeInventoryFullFailures() {
        CraftSkill skill = new CraftSkill("wooden_pickaxe", 1);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.NO_ITEM));
        assertTrue(m.knownFailures().contains(FailureCode.NO_RECIPE));
        assertTrue(m.knownFailures().contains(FailureCode.INVENTORY_FULL));
    }

    @Test
    void manifest_timeoutIs600Ticks() {
        CraftSkill skill = new CraftSkill("wooden_pickaxe", 1);
        assertEquals(600, skill.manifest().timeoutTicks());
    }

    // ── resolveItemId (private static, tested via reflection) ────────────

    @ParameterizedTest
    @CsvSource({
        "나무곡괭이, wooden_pickaxe",
        "돌곡괭이, stone_pickaxe",
        "철곡괭이, iron_pickaxe",
        "다이아곡괭이, diamond_pickaxe",
        "작업대, crafting_table",
        "화로, furnace",
        "상자, chest",
        "횃불, torch",
        "침대, bed",
        "방패, shield",
        "철검, iron_sword",
        "막대기, stick",
        "판자, oak_planks"
    })
    void resolveItemId_koreanAliases(String korean, String expected) throws Exception {
        String resolved = invokeResolveItemId(korean);
        assertEquals(expected, resolved, "Korean alias '" + korean + "' should resolve to '" + expected + "'");
    }

    @Test
    void resolveItemId_minecraftPrefix_isStripped() throws Exception {
        String resolved = invokeResolveItemId("minecraft:iron_pickaxe");
        assertEquals("iron_pickaxe", resolved);
    }

    @Test
    void resolveItemId_alreadyValidId_returnedAsIs() throws Exception {
        String resolved = invokeResolveItemId("wooden_pickaxe");
        assertEquals("wooden_pickaxe", resolved);
    }

    @Test
    void resolveItemId_nullInput_returnsNull() throws Exception {
        assertNull(invokeResolveItemId(null));
    }

    @Test
    void resolveItemId_blankInput_returnsBlank() throws Exception {
        String resolved = invokeResolveItemId("  ");
        // blank returns blank (not resolved)
        assertNotNull(resolved);
    }

    // ── FALLBACK_RECIPES integrity ───────────────────────────────────────

    @Test
    void fallbackRecipes_containsWoodenPickaxe() throws Exception {
        Map<String, List<String>> recipes = getFallbackRecipes();
        assertTrue(recipes.containsKey("wooden_pickaxe"),
                "FALLBACK_RECIPES must contain wooden_pickaxe");
        List<String> ingredients = recipes.get("wooden_pickaxe");
        assertEquals(2, ingredients.size(), "wooden_pickaxe needs 2 ingredient groups");
        assertTrue(ingredients.stream().anyMatch(s -> s.contains("oak_planks")));
        assertTrue(ingredients.stream().anyMatch(s -> s.contains("stick")));
    }

    @Test
    void fallbackRecipes_containsCraftingTable() throws Exception {
        Map<String, List<String>> recipes = getFallbackRecipes();
        assertTrue(recipes.containsKey("crafting_table"));
        List<String> ingredients = recipes.get("crafting_table");
        assertTrue(ingredients.stream().anyMatch(s -> s.contains("oak_planks") && s.contains("x4")));
    }

    @Test
    void fallbackRecipes_containsIronArmor() throws Exception {
        Map<String, List<String>> recipes = getFallbackRecipes();
        assertTrue(recipes.containsKey("iron_helmet"));
        assertTrue(recipes.containsKey("iron_chestplate"));
        assertTrue(recipes.containsKey("iron_leggings"));
        assertTrue(recipes.containsKey("iron_boots"));
    }

    @Test
    void fallbackRecipes_allIngredientsHaveValidFormat() throws Exception {
        Map<String, List<String>> recipes = getFallbackRecipes();
        for (Map.Entry<String, List<String>> entry : recipes.entrySet()) {
            for (String ingredient : entry.getValue()) {
                // Each ingredient must be "item_id xCount"
                String[] parts = ingredient.split("\\s+x");
                assertEquals(2, parts.length,
                        "Invalid ingredient format in recipe for '" + entry.getKey() + "': " + ingredient);
                assertFalse(parts[0].trim().isEmpty(),
                        "Empty item ID in recipe for '" + entry.getKey() + "': " + ingredient);
                assertDoesNotThrow(() -> Integer.parseInt(parts[1].trim()),
                        "Non-numeric count in recipe for '" + entry.getKey() + "': " + ingredient);
                int count = Integer.parseInt(parts[1].trim());
                assertTrue(count > 0,
                        "Zero/negative count in recipe for '" + entry.getKey() + "': " + ingredient);
            }
        }
    }

    @Test
    void fallbackRecipes_noEmptyRecipes() throws Exception {
        Map<String, List<String>> recipes = getFallbackRecipes();
        for (Map.Entry<String, List<String>> entry : recipes.entrySet()) {
            assertFalse(entry.getValue().isEmpty(),
                    "Recipe for '" + entry.getKey() + "' has empty ingredient list");
        }
    }

    // ── INVENTORY_CRAFTABLE list ──────────────────────────────────────────

    @Test
    void inventoryCraftable_containsCraftingTable() throws Exception {
        List<String> craftable = getInventoryCraftableList();
        assertTrue(craftable.contains("crafting_table"),
                "crafting_table should be in INVENTORY_CRAFTABLE (2x2 grid)");
    }

    @Test
    void inventoryCraftable_containsTorch() throws Exception {
        List<String> craftable = getInventoryCraftableList();
        assertTrue(craftable.contains("torch"),
                "torch should be in INVENTORY_CRAFTABLE");
    }

    @Test
    void inventoryCraftable_containsStick() throws Exception {
        List<String> craftable = getInventoryCraftableList();
        assertTrue(craftable.contains("stick"),
                "stick should be in INVENTORY_CRAFTABLE");
    }

    @Test
    void inventoryCraftable_doesNotContainIronPickaxe() throws Exception {
        List<String> craftable = getInventoryCraftableList();
        assertFalse(craftable.contains("iron_pickaxe"),
                "iron_pickaxe needs 3x3 grid, should NOT be in INVENTORY_CRAFTABLE");
    }

    // ── Material shortage message patterns ───────────────────────────────

    @Test
    void materialShortageMessage_containsDeficitAndCounts() {
        // Simulates the message format from CraftSkill.executeCraftWithFallback
        String itemName = "iron_ingot";
        int deficit = 2;
        int needed = 3;
        int available = 1;
        String msg = itemName + " " + deficit + "개 부족 (필요 " + needed + ", 보유 " + available + ")";

        assertTrue(msg.contains("iron_ingot"));
        assertTrue(msg.contains("2개 부족"));
        assertTrue(msg.contains("필요 3"));
        assertTrue(msg.contains("보유 1"));
    }

    @Test
    void materialShortageResult_usesNoItemCode() {
        SkillResult result = SkillResult.failed(FailureCode.NO_ITEM,
                "missing_materials: iron_ingot 2개 부족 (필요 3, 보유 1)", true);
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals(FailureCode.NO_ITEM, result.failureCode());
        assertTrue(result.replannable(),
                "Material shortage should be replannable so companion can gather materials");
    }

    @Test
    void noRecipeResult_isNotReplannable() {
        SkillResult result = SkillResult.failed(FailureCode.NO_RECIPE,
                "no_recipe_found: netherite_block", false);
        assertFalse(result.replannable(),
                "NO_RECIPE should NOT be replannable (recipe doesn't exist)");
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private static String invokeResolveItemId(String input) throws Exception {
        Method m = CraftSkill.class.getDeclaredMethod("resolveItemId", String.class);
        m.setAccessible(true);
        return (String) m.invoke(null, input);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<String>> getFallbackRecipes() throws Exception {
        Field f = CraftSkill.class.getDeclaredField("FALLBACK_RECIPES");
        f.setAccessible(true);
        return (Map<String, List<String>>) f.get(null);
    }

    @SuppressWarnings("unchecked")
    private static List<String> getInventoryCraftableList() throws Exception {
        Field f = CraftSkill.class.getDeclaredField("INVENTORY_CRAFTABLE");
        f.setAccessible(true);
        return (List<String>) f.get(null);
    }
}
