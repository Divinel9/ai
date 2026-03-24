package dev.aicompanion.mod.observation.scanner;

public record DepthScanner(int surfaceY, int currentY, int depthBelowSurface) {
    public static DepthScanner scan(int surfaceY, int currentY) {
        int depth = Math.max(0, surfaceY - currentY);
        return new DepthScanner(surfaceY, currentY, depth);
    }

    public String statusCode() {
        return "observation:scanner:depth:surface=" + this.surfaceY + ":current=" + this.currentY + ":depth=" + this.depthBelowSurface;
    }

    public String summary() {
        return "surface=" + this.surfaceY + ",current=" + this.currentY + ",depth=" + this.depthBelowSurface;
    }
}
