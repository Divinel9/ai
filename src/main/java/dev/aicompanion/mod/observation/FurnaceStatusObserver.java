package dev.aicompanion.mod.observation;

public record FurnaceStatusObserver(String furnaceType, String inputType, boolean lit, int fuelLevel, int cookProgress, String mode) {
    public FurnaceStatusObserver {
        furnaceType = ObservationAdapterSupport.normalizeToken(furnaceType);
        inputType = ObservationAdapterSupport.normalizeToken(inputType);
        fuelLevel = Math.max(0, fuelLevel);
        cookProgress = Math.max(0, Math.min(100, cookProgress));
        mode = mode == null || mode.isBlank() ? "idle" : mode;
    }

    public static FurnaceStatusObserver observe(String furnaceType, String inputType, boolean lit, int fuelLevel, int cookTime, int totalCookTime) {
        int progress = totalCookTime <= 0 ? 0 : ObservationAdapterSupport.ratioPercent(cookTime, totalCookTime);
        String mode = lit ? "smelting" : (fuelLevel > 0 ? "loaded" : "idle");
        return new FurnaceStatusObserver(furnaceType, inputType, lit, fuelLevel, progress, mode);
    }

    public String summary() {
        return "type=" + this.furnaceType + ",input=" + this.inputType + ",lit=" + this.lit + ",progress=" + this.cookProgress;
    }

    public String statusCode() {
        return "observation:furnace_status:type=" + this.furnaceType
            + ":input=" + this.inputType
            + ":lit=" + this.lit
            + ":fuel=" + this.fuelLevel
            + ":progress=" + this.cookProgress
            + ":mode=" + this.mode;
    }
}
