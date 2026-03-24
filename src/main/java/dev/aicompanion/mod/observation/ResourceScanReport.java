package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record ResourceScanReport(
    int totalBlocks,
    int oreCount,
    int woodCount,
    int cropCount,
    int fluidCount,
    int utilityCount,
    String dominantResource,
    String dominantCategory
) {
    public ResourceScanReport {
        totalBlocks = Math.max(0, totalBlocks);
        oreCount = Math.max(0, oreCount);
        woodCount = Math.max(0, woodCount);
        cropCount = Math.max(0, cropCount);
        fluidCount = Math.max(0, fluidCount);
        utilityCount = Math.max(0, utilityCount);
        dominantResource = normalizeToken(dominantResource);
        dominantCategory = normalizeToken(dominantCategory);
    }

    public static ResourceScanReport scan(List<String> blockIds) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int ore = 0;
        int wood = 0;
        int crop = 0;
        int fluid = 0;
        int utility = 0;
        int total = 0;
        if (blockIds != null) {
            for (String blockId : blockIds) {
                String normalized = normalizeToken(blockId);
                if (normalized.equals("none")) {
                    continue;
                }
                total++;
                counts.merge(normalized, 1, Integer::sum);
                switch (categoryOf(normalized)) {
                    case "ore" -> ore++;
                    case "wood" -> wood++;
                    case "crop" -> crop++;
                    case "fluid" -> fluid++;
                    case "utility" -> utility++;
                    default -> {
                    }
                }
            }
        }
        String dominant = counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
        return new ResourceScanReport(total, ore, wood, crop, fluid, utility, dominant, categoryOf(dominant));
    }

    public String summary() {
        return "total=" + this.totalBlocks
            + ",top=" + this.dominantResource
            + ",top_group=" + this.dominantCategory
            + ",ore=" + this.oreCount
            + ",wood=" + this.woodCount
            + ",crop=" + this.cropCount;
    }

    public String statusCode() {
        return "observation:resource_scan:total=" + this.totalBlocks
            + ":ore=" + this.oreCount
            + ":wood=" + this.woodCount
            + ":crop=" + this.cropCount
            + ":fluid=" + this.fluidCount
            + ":utility=" + this.utilityCount
            + ":dominant_resource=" + this.dominantResource
            + ":dominant_category=" + this.dominantCategory;
    }

    private static String categoryOf(String blockId) {
        String normalized = normalizeToken(blockId);
        if (normalized.endsWith("_ore") || normalized.equals("ancient_debris")) {
            return "ore";
        }
        if (normalized.contains("log") || normalized.contains("wood") || normalized.contains("stem") || normalized.contains("planks") || normalized.equals("bamboo")) {
            return "wood";
        }
        if (normalized.contains("wheat") || normalized.contains("carrot") || normalized.contains("potato") || normalized.contains("beetroot")
            || normalized.contains("melon") || normalized.contains("pumpkin") || normalized.contains("cactus") || normalized.contains("sugar_cane")
            || normalized.contains("sweet_berry") || normalized.contains("cocoa") || normalized.contains("nether_wart") || normalized.contains("kelp")) {
            return "crop";
        }
        if (normalized.equals("water") || normalized.equals("lava")) {
            return "fluid";
        }
        if (normalized.contains("chest") || normalized.contains("barrel") || normalized.contains("furnace") || normalized.contains("crafting_table")
            || normalized.contains("anvil") || normalized.contains("smithing") || normalized.contains("grindstone") || normalized.contains("composter")) {
            return "utility";
        }
        return "terrain";
    }

    private static String normalizeToken(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains(":")) {
            normalized = normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalized.replace(' ', '_');
    }
}
