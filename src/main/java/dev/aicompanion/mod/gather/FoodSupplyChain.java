package dev.aicompanion.mod.gather;

final class FoodSupplyChain {
    record SupplyChainReport(int seeds, int crops, int rawFood, int cookedFood, String bottleneck) {}

    SupplyChainReport getChainStatus(int seeds, int growingCrops, int rawFood, int cookedFood) {
        String bottleneck = identifyBottleneck(seeds, growingCrops, rawFood, cookedFood);
        return new SupplyChainReport(
            Math.max(0, seeds),
            Math.max(0, growingCrops),
            Math.max(0, rawFood),
            Math.max(0, cookedFood),
            bottleneck
        );
    }

    String identifyBottleneck(SupplyChainReport report) {
        if (report == null) {
            return "none";
        }
        return identifyBottleneck(report.seeds(), report.crops(), report.rawFood(), report.cookedFood());
    }

    String emitCode(SupplyChainReport report) {
        return "food:supply_chain:bottleneck=" + identifyBottleneck(report);
    }

    private String identifyBottleneck(int seeds, int growingCrops, int rawFood, int cookedFood) {
        if (seeds <= 0) {
            return "seeds";
        }
        if (growingCrops <= 0) {
            return "crops";
        }
        if (rawFood > 0 && cookedFood <= 0) {
            return "cooking";
        }
        return "none";
    }
}
