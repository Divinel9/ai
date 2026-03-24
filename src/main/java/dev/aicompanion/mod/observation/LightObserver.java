package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.LightType;

public final class LightObserver {
    public boolean tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (!isIdle(companion)) {
            return false;
        }
        if (companion.getWorld().getLightLevel(LightType.BLOCK, companion.getBlockPos()) >= 4) {
            return false;
        }
        if (companion.getCompanionBrain() == null || companion.getCompanionBrain().getInventoryController().countMatchingTarget("torch") <= 0) {
            return false;
        }
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setRequestedUtilityAction("place_torch");
            companion.getBehaviorSettings().setRequestedUtilityTarget("");
        }
        return true;
    }

    private boolean isIdle(CompanionEntity companion) {
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.UTILITY_ASSIST || directive == CompanionDirective.COMBAT_SUPPORT) {
            return false;
        }
        return companion.getTarget() == null && companion.getNavigation().isIdle();
    }
}
