package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityBrewingControllerTest {
    @Test
    void testLookupRecipe() {
        UtilityBrewingController controller = new UtilityBrewingController();

        assertEquals(
            "utility:brewing_recipe:potion=healing:ingredient=glistering_melon_slice:fuel=1",
            controller.emitRecipeCode(controller.lookupRecipe("healing"))
        );
        assertEquals(List.of("healing", "strength"), controller.getAvailableRecipes(List.of("glistering_melon_slice", "blaze_powder")));
    }
}
