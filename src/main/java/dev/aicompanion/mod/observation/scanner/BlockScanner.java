package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public record BlockScanner(int scannedBlocks, int uniqueBlocks, String dominantBlock, int coverage) {
    public static BlockScanner scan(List<String> blockIds) {
        List<String> safe = blockIds == null ? List.of() : List.copyOf(blockIds);
        int scanned = safe.size();
        int unique = ScannerSurfaceSupport.unique(safe);
        return new BlockScanner(scanned, unique, ScannerSurfaceSupport.dominant(safe), Math.min(100, scanned * 4));
    }

    public String statusCode() {
        return "observation:scanner:block:scanned=" + this.scannedBlocks + ":unique=" + this.uniqueBlocks + ":dominant=" + this.dominantBlock + ":coverage=" + this.coverage;
    }

    public String summary() {
        return "blocks=" + this.scannedBlocks + ",dominant=" + this.dominantBlock + ",coverage=" + this.coverage;
    }
}
