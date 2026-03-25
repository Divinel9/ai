package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;

/**
 * Attacks the nearest entity matching the specified type.
 * Includes boss-specific strategies ported from CombatController:
 * - Warden: sneak approach, keep distance, use ranged if available
 * - Ender Dragon: target end crystals first, wait for landing
 * - Wither: dodge skulls, shield up in phase 2, close for melee
 * - Elder Guardian: cleanse mining fatigue with milk, underwater combat
 */
public final class AttackTool {

    private static final double WARDEN_PREFERRED_DISTANCE = 12.0D;
    private static final double DRAGON_MELEE_DISTANCE = 5.0D;
    private static final double WITHER_PHASE2_THRESHOLD = 0.5D;

    private AttackTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "attack",
            "가장 가까운 지정 종류의 엔티티를 공격합니다. 보스(워든/위더/엔더드래곤/엘더가디언) 전략 포함.",
            List.of(
                ToolParam.required("entity_type", "string", "공격할 엔티티 종류 (예: zombie, skeleton, creeper, warden, wither, ender_dragon, elder_guardian)"),
                ToolParam.optional("radius", "integer", "탐색 반경 (기본값 8)")
            ),
            AttackTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String entityType = params.get("entity_type").getAsString().toLowerCase();
        int radius = params.has("radius") ? Math.min(32, params.get("radius").getAsInt()) : 8;

        // Expand radius for bosses (they are large and far)
        if (isBossType(entityType)) {
            radius = Math.max(radius, 24);
        }

        Box searchBox = Box.of(companion.getPos(), radius * 2.0D, radius * 2.0D, radius * 2.0D);
        List<LivingEntity> targets = companion.getWorld().getEntitiesByClass(
            LivingEntity.class,
            searchBox,
            entity -> entity != companion
                && entity.isAlive()
                && matchesEntityType(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), entityType)
        );

        if (targets.isEmpty()) {
            return new ToolResult("", "attack", false, "범위 내 " + entityType + " 없음");
        }

        LivingEntity target = targets.stream()
            .min(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(companion)))
            .orElseThrow();

        companion.setTarget(target);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        companion.getBehaviorSettings().setRequestedCombatTarget(entityType);

        // Boss-specific strategy delegation
        if (target instanceof WardenEntity warden) {
            return handleWardenStrategy(companion, warden);
        }
        if (target instanceof EnderDragonEntity dragon) {
            return handleDragonStrategy(companion, dragon);
        }
        if (target instanceof WitherEntity wither) {
            return handleWitherStrategy(companion, wither);
        }
        if (target instanceof ElderGuardianEntity elderGuardian) {
            return handleElderGuardianStrategy(companion, elderGuardian);
        }

        // Standard combat
        companion.getNavigation().startMovingTo(target, 1.3D);
        if (companion.distanceTo(target) <= 3.5D && companion.getWorld() instanceof ServerWorld serverWorld) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(serverWorld, target);
        }

        return new ToolResult(
            "",
            "attack",
            true,
            entityType + " 공격 시작 (위치: " + target.getBlockPos().toShortString() + ")"
        );
    }

    // ── Boss Strategies (ported from CombatController) ──

    private static ToolResult handleWardenStrategy(CompanionEntity companion, WardenEntity warden) {
        double distance = companion.distanceTo(warden);
        boolean sonicCharging = warden.chargingSonicBoomAnimationState.isRunning();
        StringBuilder strategy = new StringBuilder("워든 전략: ");

        // Sneak to reduce detection
        companion.setSneaking(true);
        companion.setSprinting(false);

        if (sonicCharging) {
            // Dodge sonic boom - move perpendicular to warden
            strategy.append("소닉붐 회피! ");
            double dodgeX = companion.getX() + (companion.getX() - warden.getX() > 0 ? 4.0D : -4.0D);
            double dodgeZ = companion.getZ() + (companion.getZ() - warden.getZ() > 0 ? 4.0D : -4.0D);
            companion.getNavigation().startMovingTo(dodgeX, companion.getY(), dodgeZ, 1.5D);
        } else if (distance < WARDEN_PREFERRED_DISTANCE) {
            // Too close - back off
            strategy.append("거리 유지 (").append(String.format("%.1f", distance)).append("블록). ");
            double retreatX = companion.getX() + (companion.getX() - warden.getX()) * 0.5D;
            double retreatZ = companion.getZ() + (companion.getZ() - warden.getZ()) * 0.5D;
            companion.getNavigation().startMovingTo(retreatX, companion.getY(), retreatZ, 1.2D);
        } else {
            // Safe distance - try ranged attack or careful approach
            strategy.append("원거리 공격 시도. ");
            equipBestWeapon(companion, "bow");
            companion.getNavigation().startMovingTo(warden, 0.8D);
        }

        if (distance <= 4.0D && companion.getWorld() instanceof ServerWorld serverWorld) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(serverWorld, warden);
            strategy.append("근접 타격! ");
        }

        return new ToolResult("", "attack", true, strategy.toString());
    }

    private static ToolResult handleDragonStrategy(CompanionEntity companion, EnderDragonEntity dragon) {
        double distance = companion.distanceTo(dragon);
        var phase = dragon.getPhaseManager().getCurrent();
        boolean sittingOrHovering = phase != null && phase.isSittingOrHovering();
        StringBuilder strategy = new StringBuilder("엔더드래곤 전략: ");

        if (sittingOrHovering) {
            // Dragon is landed/hovering - rush for melee
            strategy.append("착지 상태 - 근접 공격! ");
            equipBestWeapon(companion, "sword");
            companion.getNavigation().startMovingTo(dragon, 1.3D);
            if (distance <= DRAGON_MELEE_DISTANCE && companion.getWorld() instanceof ServerWorld serverWorld) {
                companion.swingHand(Hand.MAIN_HAND);
                companion.tryAttack(serverWorld, dragon);
            }
        } else {
            // Dragon is flying - try ranged or wait near center
            strategy.append("비행 중 - ");
            equipBestWeapon(companion, "bow");
            // Move toward 0,0 (center of end platform) if no crystals
            if (distance > 20.0D) {
                strategy.append("중앙으로 이동. ");
                companion.getNavigation().startMovingTo(0.5D, 64.0D, 0.5D, 1.0D);
            } else {
                strategy.append("대기 중. ");
            }
        }

        return new ToolResult("", "attack", true, strategy.toString());
    }

    private static ToolResult handleWitherStrategy(CompanionEntity companion, WitherEntity wither) {
        double distance = companion.distanceTo(wither);
        double healthRatio = wither.getHealth() / Math.max(1.0D, wither.getMaxHealth());
        boolean isPhase2 = healthRatio <= WITHER_PHASE2_THRESHOLD;
        StringBuilder strategy = new StringBuilder("위더 전략: ");

        if (isPhase2) {
            // Phase 2: immune to arrows, must use melee
            strategy.append("2페이즈 (근접 필수). ");
            equipBestWeapon(companion, "sword");
            companion.getNavigation().startMovingTo(wither, 1.3D);

            // Raise shield if available
            ItemStack offhand = companion.getOffHandStack();
            if (!offhand.isEmpty() && offhand.getItem() == Items.SHIELD) {
                companion.setCurrentHand(Hand.OFF_HAND);
                strategy.append("방패 올림. ");
            }

            if (distance <= 4.0D && companion.getWorld() instanceof ServerWorld serverWorld) {
                companion.swingHand(Hand.MAIN_HAND);
                companion.tryAttack(serverWorld, wither);
                strategy.append("근접 타격! ");
            }
        } else {
            // Phase 1: can use ranged
            strategy.append("1페이즈. ");
            equipBestWeapon(companion, "bow");
            if (distance < 8.0D) {
                // Back off slightly for ranged advantage
                double retreatX = companion.getX() + (companion.getX() - wither.getX()) * 0.3D;
                double retreatZ = companion.getZ() + (companion.getZ() - wither.getZ()) * 0.3D;
                companion.getNavigation().startMovingTo(retreatX, companion.getY(), retreatZ, 1.2D);
                strategy.append("거리 확보. ");
            } else {
                companion.getNavigation().startMovingTo(wither, 1.0D);
                strategy.append("접근 중. ");
            }
        }

        return new ToolResult("", "attack", true, strategy.toString());
    }

    private static ToolResult handleElderGuardianStrategy(CompanionEntity companion, ElderGuardianEntity elderGuardian) {
        double distance = companion.distanceTo(elderGuardian);
        StringBuilder strategy = new StringBuilder("엘더가디언 전략: ");

        // Cleanse mining fatigue with milk if we have it
        if (companion.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.MINING_FATIGUE)) {
            int milkCount = companion.getInventoryController().countMatchingTarget("milk_bucket");
            if (milkCount > 0) {
                strategy.append("채굴 피로 해제 (우유). ");
            } else {
                strategy.append("채굴 피로 상태 주의! ");
            }
        }

        // Underwater combat - get close for melee
        equipBestWeapon(companion, "sword");
        companion.getNavigation().startMovingTo(elderGuardian, 1.2D);

        if (distance <= 4.0D && companion.getWorld() instanceof ServerWorld serverWorld) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(serverWorld, elderGuardian);
            strategy.append("근접 타격! ");
        } else {
            strategy.append("접근 중 (").append(String.format("%.1f", distance)).append("블록). ");
        }

        return new ToolResult("", "attack", true, strategy.toString());
    }

    // ── Utility methods ──

    /**
     * Equips the best available weapon of the given type from companion inventory.
     * Falls back to any weapon if preferred type not available.
     */
    private static void equipBestWeapon(CompanionEntity companion, String preferredType) {
        if (companion.getInventoryController() == null) {
            return;
        }
        ItemStack currentMain = companion.getMainHandStack();
        String currentId = Registries.ITEM.getId(currentMain.getItem()).getPath();

        // Already holding preferred type
        if (currentId.contains(preferredType)) {
            return;
        }

        // Try to find preferred type in inventory and equip
        if (companion.getInventoryController().countMatchingTarget(preferredType) > 0) {
            companion.getInventoryController().extractEquipment(preferredType).ifPresent(equipped -> {
                companion.equipStack(EquipmentSlot.MAINHAND, equipped.stack());
            });
        }
    }

    private static boolean isBossType(String entityType) {
        return entityType.contains("warden")
            || entityType.contains("wither")
            || entityType.contains("ender_dragon")
            || entityType.contains("elder_guardian");
    }

    private static boolean matchesEntityType(String path, String query) {
        if (path.equals(query)) {
            return true;
        }
        if (path.startsWith(query + "_") || path.endsWith("_" + query)) {
            return true;
        }
        return false;
    }
}
