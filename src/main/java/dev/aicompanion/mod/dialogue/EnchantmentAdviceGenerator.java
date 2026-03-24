package dev.aicompanion.mod.dialogue;

public final class EnchantmentAdviceGenerator {
    public AdviceLine advise(boolean weaponFocus, boolean armorFocus, boolean toolFocus) {
        String focus = weaponFocus ? "offense" : armorFocus ? "defense" : toolFocus ? "utility" : "balanced";
        String message = "dialogue:enchantment_advice:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
