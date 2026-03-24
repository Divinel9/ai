package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.combat.strategy.WeaponSelector;

public final class CombatWeaponSwapController {
    private final WeaponSelector weaponSelector = new WeaponSelector();

    public WeaponSwapPlan plan(
        String preferredWeapon,
        String currentWeapon,
        String hostileType,
        double distance,
        boolean canSeeTarget,
        boolean hasBow,
        boolean hasCrossbow,
        boolean hasSword,
        boolean hasAxe,
        boolean hasTrident,
        boolean hasArrows,
        long lastSwapTick,
        long currentTick
    ) {
        String resolvedWeapon = resolvePreferredWeapon(
            preferredWeapon,
            hostileType,
            distance,
            canSeeTarget,
            hasBow,
            hasCrossbow,
            hasSword,
            hasAxe,
            hasTrident,
            hasArrows
        );
        if (resolvedWeapon.isBlank()) {
            return WeaponSwapPlan.none(currentWeapon);
        }
        boolean canSwitch = this.weaponSelector.canSwitchWeapon(lastSwapTick, currentTick);
        boolean shouldSwap = canSwitch && !resolvedWeapon.equals(currentWeapon);
        String summaryCode = "combat:weapon_swap:" + (shouldSwap ? "to=" + resolvedWeapon : "hold=" + resolvedWeapon);
        return new WeaponSwapPlan(shouldSwap, resolvedWeapon, summaryCode);
    }

    private String resolvePreferredWeapon(
        String preferredWeapon,
        String hostileType,
        double distance,
        boolean canSeeTarget,
        boolean hasBow,
        boolean hasCrossbow,
        boolean hasSword,
        boolean hasAxe,
        boolean hasTrident,
        boolean hasArrows
    ) {
        String normalizedTarget = hostileType == null ? "" : hostileType.toLowerCase();
        String normalizedPreferred = preferredWeapon == null ? "" : preferredWeapon.toLowerCase();
        boolean rangedWindow = canSeeTarget && distance > 4.0D && hasArrows;
        if (("bow".equals(normalizedPreferred) || normalizedTarget.contains("creeper") || normalizedTarget.contains("ghast") || normalizedTarget.contains("phantom"))
            && rangedWindow && hasBow) {
            return "bow";
        }
        if ("crossbow".equals(normalizedPreferred) && rangedWindow && hasCrossbow) {
            return "crossbow";
        }
        if ("trident".equals(normalizedPreferred) && hasTrident && distance >= 4.0D) {
            return "trident";
        }
        if ("axe".equals(normalizedPreferred) && hasAxe) {
            return "axe";
        }
        if ((distance <= 4.0D || !canSeeTarget || normalizedTarget.contains("dragon")) && hasSword) {
            return "sword";
        }
        if (hasAxe) {
            return "axe";
        }
        if (rangedWindow && hasCrossbow) {
            return "crossbow";
        }
        if (rangedWindow && hasBow) {
            return "bow";
        }
        if (hasTrident) {
            return "trident";
        }
        return hasSword ? "sword" : "";
    }

    public record WeaponSwapPlan(boolean shouldSwap, String desiredWeapon, String summaryCode) {
        public static WeaponSwapPlan none(String currentWeapon) {
            String resolvedCurrent = currentWeapon == null || currentWeapon.isBlank() ? "none" : currentWeapon;
            return new WeaponSwapPlan(false, resolvedCurrent, "combat:weapon_swap:hold=" + resolvedCurrent);
        }
    }
}
