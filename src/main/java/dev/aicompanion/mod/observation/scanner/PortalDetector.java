package dev.aicompanion.mod.observation.scanner;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class PortalDetector {
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 2;

    public Optional<String> detect(String portalType, BlockPos pos) {
        if (portalType == null || portalType.isBlank() || pos == null) {
            return Optional.empty();
        }
        String normalized = portalType.toLowerCase(Locale.ROOT);
        if (!normalized.equals("nether") && !normalized.equals("end")) {
            return Optional.empty();
        }
        BlockPos safePos = pos.toImmutable();
        return Optional.of("observation:portal_found:type=" + normalized
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ());
    }

    public String detectPortal(BlockPos pos, String portalType) {
        if (pos == null) {
            return "observation:portal:type=unknown:destination=unknown";
        }
        String safeType = portalType == null ? "unknown" : portalType.toLowerCase(Locale.ROOT);
        return "observation:portal:type=" + safeType + ":destination=" + getDestination(safeType)
            + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public boolean isActive(String portalType, boolean hasFrame, boolean hasEye) {
        String normalized = portalType == null ? "" : portalType.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "nether" -> hasFrame;
            case "end" -> hasFrame && hasEye;
            default -> false;
        };
    }

    public String getDestination(String portalType) {
        String normalized = portalType == null ? "" : portalType.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "nether" -> "nether";
            case "end" -> "end";
            default -> "unknown";
        };
    }

    public String getWarning(String portalType, boolean isFirstVisit) {
        String normalized = portalType == null ? "unknown" : portalType.toLowerCase(Locale.ROOT);
        return "observation:portal_warning:type=" + normalized + ":first_visit=" + isFirstVisit;
    }

    public String classifyRisk(String portalType, boolean isFirstVisit, boolean prepared) {
        String normalized = portalType == null ? "unknown" : portalType.toLowerCase(Locale.ROOT);
        if ("end".equals(normalized) && !prepared) {
            return "high";
        }
        if (isFirstVisit || !prepared) {
            return "medium";
        }
        return "low";
    }

    public String summarize(String portalType, boolean active, boolean isFirstVisit, boolean prepared) {
        String normalized = portalType == null || portalType.isBlank() ? "unknown" : portalType.toLowerCase(Locale.ROOT);
        return "observation:portal_summary:type=" + normalized
            + ":active=" + active
            + ":risk=" + classifyRisk(normalized, isFirstVisit, prepared);
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
