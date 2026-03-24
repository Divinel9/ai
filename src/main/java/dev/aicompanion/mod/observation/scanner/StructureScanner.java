package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.List;

public record StructureScanner(int detected, int uniqueTypes, String primaryStructure) {
    public static StructureScanner scan(List<String> blockIds, List<String> entityIds) {
        List<String> markers = new ArrayList<>();
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        if (ScannerSurfaceSupport.count(safeBlocks, "spawner", "mossy_cobblestone") > 0) {
            markers.add("dungeon");
        }
        if (ScannerSurfaceSupport.count(safeBlocks, "bed", "bell", "composter") > 1) {
            markers.add("village");
        }
        if (ScannerSurfaceSupport.count(safeBlocks, "nether_portal", "obsidian") > 0) {
            markers.add("portal");
        }
        List<String> safeEntities = entityIds == null ? List.of() : List.copyOf(entityIds);
        if (ScannerSurfaceSupport.count(safeEntities, "villager") > 1) {
            markers.add("settlement");
        }
        return new StructureScanner(markers.size(), ScannerSurfaceSupport.unique(markers), ScannerSurfaceSupport.dominant(markers));
    }

    public String statusCode() {
        return "observation:scanner:structure:detected=" + this.detected + ":unique=" + this.uniqueTypes + ":primary=" + this.primaryStructure;
    }

    public String summary() {
        return "detected=" + this.detected + ",primary=" + this.primaryStructure;
    }
}
