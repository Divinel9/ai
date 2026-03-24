package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.combat.strategy.GroupFormationManager;
import dev.aicompanion.mod.combat.strategy.TeamCombatStrategy;
import net.minecraft.util.math.Vec3d;

public final class CombatFormationController {
    private final GroupFormationManager groupFormationManager = new GroupFormationManager();
    private final TeamCombatStrategy teamCombatStrategy = new TeamCombatStrategy();

    public boolean shouldApplyFormation(int hostileCount, boolean ownerFragile, String multiTargetPlan) {
        return hostileCount >= 2 || ownerFragile || "surround".equalsIgnoreCase(multiTargetPlan);
    }

    public FormationPlan planFormation(
        Vec3d companionPos,
        Vec3d ownerPos,
        Vec3d targetPos,
        GroupFormationManager.CombatRole role,
        boolean ownerFragile,
        int hostileCount,
        double healthRatio
    ) {
        Vec3d safeCompanion = companionPos == null ? Vec3d.ZERO : companionPos;
        Vec3d safeOwner = ownerPos == null ? safeCompanion : ownerPos;
        Vec3d safeTarget = targetPos == null ? safeCompanion : targetPos;
        GroupFormationManager.CombatRole resolvedRole = role == null ? GroupFormationManager.CombatRole.SUPPORT : role;
        boolean defensive = ownerFragile || this.groupFormationManager.shouldSwitchFormation(healthRatio, hostileCount);
        Vec3d anchor = defensive
            ? defensiveAnchor(safeOwner, safeTarget, resolvedRole)
            : switch (resolvedRole) {
                case TANK, RANGED -> this.groupFormationManager.calculateRolePosition(resolvedRole, safeTarget, safeOwner);
                case SUPPORT -> this.teamCombatStrategy.calculateFlankPosition(safeTarget, safeOwner);
            };
        String summaryCode = "combat:formation:"
            + (defensive ? "defensive" : "pressure")
            + ":role="
            + resolvedRole.name().toLowerCase();
        return new FormationPlan(anchor, resolvedRole, defensive, summaryCode);
    }

    private static Vec3d defensiveAnchor(Vec3d ownerPos, Vec3d targetPos, GroupFormationManager.CombatRole role) {
        Vec3d rawDirection = targetPos.subtract(ownerPos);
        Vec3d direction = new Vec3d(rawDirection.x, 0.0D, rawDirection.z);
        if (direction.lengthSquared() < 1.0E-6D) {
            direction = new Vec3d(1.0D, 0.0D, 0.0D);
        } else {
            direction = direction.normalize();
        }
        Vec3d lateral = new Vec3d(-direction.z, 0.0D, direction.x);
        return switch (role) {
            case TANK -> ownerPos.add(direction.multiply(1.5D));
            case SUPPORT -> ownerPos.add(lateral.multiply(2.0D));
            case RANGED -> ownerPos.subtract(direction.multiply(4.0D));
        };
    }

    public record FormationPlan(
        Vec3d anchor,
        GroupFormationManager.CombatRole role,
        boolean defensive,
        String summaryCode
    ) {
    }
}
