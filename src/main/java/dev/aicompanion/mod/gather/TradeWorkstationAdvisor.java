package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class TradeWorkstationAdvisor {
    static final double WORKSTATION_RANGE = 48.0D;
    static final long PROFESSION_CHANGE_TIMEOUT = 6000L;
    static final int WORKSTATION_TYPES = 13;
    static final int WORKSTATION_LINK_RADIUS = 48;

    record WorkstationPlacementAdvice(String profession, BlockPos workstationPos, int radius) {}

    WorkstationPlacementAdvice adviseWorkstationPlacement(String profession, BlockPos villagerPos) {
        BlockPos anchor = villagerPos == null ? BlockPos.ORIGIN : villagerPos;
        return new WorkstationPlacementAdvice(normalize(profession), anchor.add(1, 0, 0), WORKSTATION_LINK_RADIUS);
    }

    String workstationForProfession(String profession) {
        String normalized = normalize(profession);
        return switch (normalized) {
            case "farmer" -> "composter";
            case "librarian" -> "lectern";
            case "toolsmith" -> "smithing_table";
            case "weaponsmith" -> "grindstone";
            case "armorer" -> "blast_furnace";
            case "cleric" -> "brewing_stand";
            case "butcher" -> "smoker";
            case "leatherworker" -> "cauldron";
            case "shepherd" -> "loom";
            case "fletcher" -> "fletching_table";
            default -> "workstation";
        };
    }

    String emitCode(WorkstationPlacementAdvice advice) {
        WorkstationPlacementAdvice safeAdvice = advice == null
            ? new WorkstationPlacementAdvice("villager", BlockPos.ORIGIN, WORKSTATION_LINK_RADIUS)
            : advice;
        BlockPos pos = safeAdvice.workstationPos();
        return "trade:workstation:profession="
            + safeAdvice.profession()
            + ":pos="
            + pos.getX()
            + ","
            + pos.getY()
            + ","
            + pos.getZ()
            + ":radius="
            + safeAdvice.radius();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "villager" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
