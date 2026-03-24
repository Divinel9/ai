package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.util.math.BlockPos;

public final class FullScanController {
    public static final int DEFAULT_SCAN_RADIUS = 16;
    public static final int SCAN_COOLDOWN = 20;
    public static final int SECTOR_COUNT = 8;
    private static final int MAX_SCANNER_ERRORS = 3;
    private static final long SCANNER_DISABLE_DURATION = 600L;
    private static final long ERROR_REPORT_INTERVAL = 1200L;
    private static final boolean ISOLATION_ENABLED = true;
    private static final long RECOVERY_ATTEMPT_INTERVAL = 600L;
    private static final int MAX_RECOVERY_ATTEMPTS = 3;

    private BlockPos lastCenter;
    private int lastRadius = -1;
    private ScanResult lastResult = new ScanResult(List.of(), List.of(), 0L);
    private final Map<String, FailureState> scannerFailures = new java.util.LinkedHashMap<>();

    public ScanResult scan(BlockPos center, int radius) {
        return scan(center, radius, Map.of(), List.of(), this.lastResult.scanTick() + 1L);
    }

    public ScanResult scan(BlockPos center, int radius, Map<BlockPos, String> blocks, List<String> entities, long scanTick) {
        if (center == null) {
            return new ScanResult(List.of(), List.of(), Math.max(0L, scanTick));
        }
        if (isScannerDisabled("full_scan", scanTick)) {
            return this.lastResult;
        }
        int effectiveRadius = Math.max(1, radius);
        if (center.equals(this.lastCenter) && effectiveRadius == this.lastRadius) {
            return this.lastResult;
        }
        try {
            List<String> blockIds = blocks.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getKey().isWithinDistance(center, effectiveRadius))
                .map(Map.Entry::getValue)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
            List<String> entityIds = new ArrayList<>(entities == null ? List.of() : entities);
            ScanResult result = new ScanResult(blockIds, List.copyOf(entityIds), Math.max(0L, scanTick));
            this.lastCenter = center.toImmutable();
            this.lastRadius = effectiveRadius;
            this.lastResult = result;
            this.scannerFailures.remove("full_scan");
            return result;
        } catch (RuntimeException exception) {
            recordFailure("full_scan", scanTick);
            return this.lastResult;
        }
    }

    public boolean canScan(long currentTick, long lastScanTick) {
        return currentTick - lastScanTick >= SCAN_COOLDOWN;
    }

    public SectorScanResult scanSectors(BlockPos center, Map<BlockPos, String> blocks, Map<BlockPos, String> entities, long scanTick) {
        if (center == null) {
            return new SectorScanResult(List.of(), 0, Math.max(0L, scanTick));
        }
        if (isScannerDisabled("sector_scan", scanTick)) {
            return new SectorScanResult(List.of(), 0, Math.max(0L, scanTick));
        }
        List<SectorResult> sectors = new ArrayList<>();
        try {
            for (DirectionSector sector : DirectionSector.values()) {
                int blockCount = countInSector(center, sector, blocks == null ? Map.of() : blocks);
                int entityCount = countInSector(center, sector, entities == null ? Map.of() : entities);
                sectors.add(new SectorResult(sector.id, blockCount, entityCount));
            }
            int threats = (int) (entities == null ? 0 : entities.values().stream().filter(Objects::nonNull).count());
            this.scannerFailures.remove("sector_scan");
            return new SectorScanResult(List.copyOf(sectors), threats, Math.max(0L, scanTick));
        } catch (RuntimeException exception) {
            recordFailure("sector_scan", scanTick);
            return new SectorScanResult(List.of(), 0, Math.max(0L, scanTick));
        }
    }

    public String emitSectorScanCode(SectorScanResult result) {
        if (result == null) {
            return "observation:scan_complete:sectors=0:threats=0";
        }
        return "observation:scan_complete:sectors=" + result.sectors().size() + ":threats=" + result.threats();
    }

    private int countInSector(BlockPos center, DirectionSector sector, Map<BlockPos, String> positions) {
        return (int) positions.keySet().stream()
            .filter(Objects::nonNull)
            .filter(pos -> sector.matches(center, pos))
            .count();
    }

    public boolean isScannerDisabled(String scannerId, long currentTick) {
        FailureState state = scannerId == null ? null : this.scannerFailures.get(scannerId);
        return state != null
            && ISOLATION_ENABLED
            && state.failures() >= MAX_SCANNER_ERRORS
            && currentTick - state.lastFailureTick() < SCANNER_DISABLE_DURATION;
    }

    public boolean shouldAttemptRecovery(String scannerId, long currentTick) {
        FailureState state = scannerId == null ? null : this.scannerFailures.get(scannerId);
        return state != null
            && state.attempts() < MAX_RECOVERY_ATTEMPTS
            && currentTick - state.lastFailureTick() >= RECOVERY_ATTEMPT_INTERVAL;
    }

    public boolean shouldReportFailure(String scannerId, long currentTick) {
        FailureState state = scannerId == null ? null : this.scannerFailures.get(scannerId);
        return state != null && currentTick - state.lastFailureTick() >= ERROR_REPORT_INTERVAL;
    }

    private void recordFailure(String scannerId, long scanTick) {
        FailureState state = this.scannerFailures.get(scannerId);
        if (state == null) {
            this.scannerFailures.put(scannerId, new FailureState(1, Math.max(0L, scanTick), 0));
            return;
        }
        this.scannerFailures.put(scannerId, new FailureState(state.failures() + 1, Math.max(0L, scanTick), state.attempts() + 1));
    }

    public record ScanResult(List<String> blocks, List<String> entities, long scanTick) {
        public ScanResult {
            blocks = List.copyOf(blocks == null ? List.of() : blocks);
            entities = List.copyOf(entities == null ? List.of() : entities);
            scanTick = Math.max(0L, scanTick);
        }
    }

    public record SectorResult(String sectorId, int blockCount, int entityCount) {
    }

    public record SectorScanResult(List<SectorResult> sectors, int threats, long scanTick) {
        public SectorScanResult {
            sectors = List.copyOf(sectors == null ? List.of() : sectors);
            threats = Math.max(0, threats);
            scanTick = Math.max(0L, scanTick);
        }
    }

    private enum DirectionSector {
        N("N"),
        NE("NE"),
        E("E"),
        SE("SE"),
        S("S"),
        SW("SW"),
        W("W"),
        NW("NW");

        private final String id;

        DirectionSector(String id) {
            this.id = id;
        }

        private boolean matches(BlockPos center, BlockPos pos) {
            int dx = pos.getX() - center.getX();
            int dz = pos.getZ() - center.getZ();
            if (dx == 0 && dz == 0) {
                return this == N;
            }
            double angle = Math.toDegrees(Math.atan2(dx, -dz));
            if (angle < 0.0D) {
                angle += 360.0D;
            }
            return switch (this) {
                case N -> angle >= 337.5D || angle < 22.5D;
                case NE -> angle >= 22.5D && angle < 67.5D;
                case E -> angle >= 67.5D && angle < 112.5D;
                case SE -> angle >= 112.5D && angle < 157.5D;
                case S -> angle >= 157.5D && angle < 202.5D;
                case SW -> angle >= 202.5D && angle < 247.5D;
                case W -> angle >= 247.5D && angle < 292.5D;
                case NW -> angle >= 292.5D && angle < 337.5D;
            };
        }
    }

    private record FailureState(int failures, long lastFailureTick, int attempts) {
        private FailureState {
            failures = Math.max(0, failures);
            lastFailureTick = Math.max(0L, lastFailureTick);
            attempts = Math.max(0, attempts);
        }
    }
}
