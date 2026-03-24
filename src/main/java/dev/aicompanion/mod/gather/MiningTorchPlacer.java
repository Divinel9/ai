package dev.aicompanion.mod.gather;

public final class MiningTorchPlacer {
    public TorchPlan plan(int corridorLength, int torchCount, boolean deepMining) {
        int safeLength = Math.max(0, corridorLength);
        int interval = deepMining ? 8 : 10;
        int required = safeLength <= 0 ? 0 : Math.max(1, (safeLength + interval - 1) / interval);
        int shortage = Math.max(0, required - Math.max(0, torchCount));
        String statusCode = "gather:mining:torch:interval=" + interval
            + ":required=" + required
            + ":stock=" + Math.max(0, torchCount)
            + ":shortage=" + shortage;
        return new TorchPlan(interval, required, shortage, statusCode);
    }

    public record TorchPlan(int interval, int required, int shortage, String statusCode) {
        public TorchPlan {
            interval = Math.max(1, interval);
            required = Math.max(0, required);
            shortage = Math.max(0, shortage);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:torch:interval=10:required=0:stock=0:shortage=0"
                : statusCode;
        }
    }
}
