package dev.aicompanion.mod.dialogue;

public final class BuildingAdviceGenerator {
    public AdviceLine advise(boolean lowMaterials, boolean unstable, boolean decorativeGoal) {
        String focus = unstable ? "support" : lowMaterials ? "gather" : decorativeGoal ? "detail" : "progress";
        String message = "dialogue:building_advice:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
