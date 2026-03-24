package dev.aicompanion.mod.dialogue;

public final class FarmingAdviceGenerator {
    public AdviceLine advise(boolean drySoil, boolean cropsReady, boolean lowSeeds) {
        String focus = drySoil ? "hydrate" : cropsReady ? "harvest" : lowSeeds ? "reseed" : "grow";
        String message = "dialogue:farming_advice:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
