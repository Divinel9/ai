package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public final class StructureClassifier {
    public StructureType classify(List<String> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return StructureType.UNKNOWN;
        }
        if (blocks.stream().anyMatch("bookshelf"::equals) && blocks.stream().anyMatch("end_portal_frame"::equals)) {
            return StructureType.STRONGHOLD;
        }
        if (blocks.stream().anyMatch("mossy_cobblestone"::equals) && blocks.stream().anyMatch("chest"::equals)) {
            return StructureType.DUNGEON;
        }
        if (blocks.stream().anyMatch(block -> block.contains("rail")) && blocks.stream().anyMatch(block -> block.contains("oak_planks"))) {
            return StructureType.MINESHAFT;
        }
        if (blocks.stream().anyMatch(block -> block.contains("sandstone"))) {
            return StructureType.TEMPLE;
        }
        if (blocks.stream().anyMatch(block -> block.contains("farmland")) || blocks.stream().anyMatch(block -> block.contains("bell"))) {
            return StructureType.VILLAGE;
        }
        return StructureType.UNKNOWN;
    }

    public enum StructureType {
        VILLAGE,
        DUNGEON,
        TEMPLE,
        STRONGHOLD,
        MINESHAFT,
        UNKNOWN
    }
}
