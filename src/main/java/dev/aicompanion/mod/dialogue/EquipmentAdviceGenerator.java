package dev.aicompanion.mod.dialogue;

public final class EquipmentAdviceGenerator {
    public AdviceLine advise(boolean armorWeak, boolean weaponWeak, boolean toolMissing) {
        String focus = armorWeak ? "armor_upgrade" : weaponWeak ? "weapon_upgrade" : toolMissing ? "utility_pick" : "ready";
        String message = "dialogue:equipment_advice:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
