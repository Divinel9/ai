package dev.aicompanion.mod.combat;

public final class CombatArmorEfficiencyCalc {
    public ArmorEfficiency calculate(double armorPoints, double toughness, double durabilityRatio, double enchantBonus) {
        double effectiveReduction = Math.min(0.9D, armorPoints * 0.03D + toughness * 0.01D + enchantBonus * 0.02D);
        double efficiency = effectiveReduction * Math.max(0.1D, durabilityRatio);
        return new ArmorEfficiency(efficiency, effectiveReduction, durabilityRatio);
    }

    public record ArmorEfficiency(double efficiency, double reduction, double durabilityRatio) {
    }
}
