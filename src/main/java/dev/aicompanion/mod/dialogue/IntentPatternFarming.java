package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternFarming {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("plant wheat", "farming:plant_wheat", 0.92D),
            new IntentPatternEntry("harvest crops", "farming:harvest", 0.91D),
            new IntentPatternEntry("water the farm", "farming:water", 0.82D),
            new IntentPatternEntry("breed animals", "farming:breed", 0.88D),
            new IntentPatternEntry("feed the animals", "farming:feed", 0.87D),
            new IntentPatternEntry("collect eggs", "farming:eggs", 0.80D),
            new IntentPatternEntry("shear sheep", "farming:shear", 0.90D),
            new IntentPatternEntry("replant carrots", "farming:replant_carrot", 0.86D),
            new IntentPatternEntry("replant potatoes", "farming:replant_potato", 0.86D),
            new IntentPatternEntry("gather sugar cane", "farming:sugar_cane", 0.85D),
            new IntentPatternEntry("pick pumpkins", "farming:pumpkin", 0.81D),
            new IntentPatternEntry("farm melons", "farming:melon", 0.81D),
            new IntentPatternEntry("check the wheat field", "farming:inspect_wheat", 0.79D),
            new IntentPatternEntry("expand the farm", "farming:expand", 0.84D),
            new IntentPatternEntry("fill compost", "farming:compost", 0.76D),
            new IntentPatternEntry("milk the cows", "farming:milk", 0.83D),
            new IntentPatternEntry("harvest nether wart", "farming:wart", 0.89D),
            new IntentPatternEntry("collect honey", "farming:honey", 0.88D),
            new IntentPatternEntry("sort the barn", "farming:barn_sort", 0.71D),
            new IntentPatternEntry("grow trees", "farming:tree", 0.78D)
        );
    }
}
