package dev.aicompanion.mod.gather;

final class FarmingWartBlockFarm {
    String emitCode(int wartBlocks, int composters, int stems) {
        return "farm:wart_block:blocks=" + Math.max(0, wartBlocks)
            + ":composters=" + Math.max(0, composters)
            + ":stems=" + Math.max(0, stems);
    }
}
