package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public record AltitudeScanner(int averageY, int minY, int maxY) {
    public static AltitudeScanner scan(List<Integer> heights) {
        List<Integer> safe = heights == null ? List.of() : List.copyOf(heights);
        return new AltitudeScanner(ScannerSurfaceSupport.average(safe), ScannerSurfaceSupport.min(safe), ScannerSurfaceSupport.max(safe));
    }

    public String statusCode() {
        return "observation:scanner:altitude:avg=" + this.averageY + ":min=" + this.minY + ":max=" + this.maxY;
    }

    public String summary() {
        return "avg=" + this.averageY + ",min=" + this.minY + ",max=" + this.maxY;
    }
}
