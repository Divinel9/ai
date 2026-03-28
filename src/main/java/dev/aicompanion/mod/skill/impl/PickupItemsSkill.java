package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import java.util.Comparator;
import java.util.List;

public final class PickupItemsSkill implements Skill {
    private static final double SCAN_RANGE = 16.0D;
    private static final double PICKUP_RANGE = 2.5D;
    private static final double PICKUP_RANGE_SQ = PICKUP_RANGE * PICKUP_RANGE;
    private int staleTicks; // ticks spent moving toward the same target without picking it up

    private int pickedUp;
    private ItemEntity currentTarget;
    private String filterItem; // optional: only pick up specific item type from ctx.args()

    /**
     * Compute an item's priority score for pickup ordering.
     * Higher value = more valuable (diamonds first, dirt last).
     * Ported from ItemEntityCollector.
     */
    private static int itemPriority(ItemStack stack) {
        String name = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(java.util.Locale.ROOT);
        if (name.contains("diamond") || name.contains("netherite")) return 10;
        if (name.contains("gold") || name.contains("emerald")) return 8;
        if (name.contains("iron")) return 6;
        if (name.contains("cooked")) return 5;
        if (name.contains("coal") || name.contains("redstone")) return 3;
        return 1;
    }

    @Override
    public String name() { return "pickup_items"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("pickup_items")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.INVENTORY_FULL, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (ctx != null && ctx.args() != null && ctx.args().has("item")) {
            this.filterItem = ctx.args().get("item").getAsString();
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // 인벤토리 풀 체크
        InventoryController inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }
        if (inv.estimatedFreeCapacity() <= 0) {
            return this.pickedUp > 0
                ? SkillResult.success("picked up " + this.pickedUp + " items (inventory full)")
                : SkillResult.failed(FailureCode.INVENTORY_FULL, "inventory_full", true);
        }

        // 현재 타겟이 사라졌으면 카운트
        if (this.currentTarget != null && (this.currentTarget.isRemoved() || !this.currentTarget.isAlive())) {
            this.pickedUp++;
            this.currentTarget = null;
            this.staleTicks = 0;
        }

        // Stale target check: if we've been chasing the same item too long, skip it
        if (this.currentTarget != null) {
            this.staleTicks++;
            if (this.staleTicks > 100) { // ~5 seconds stuck
                this.currentTarget = null;
                this.staleTicks = 0;
            }
        }

        // 새 타겟 찾기 (getEntitiesByClass + 거리순 정렬)
        if (this.currentTarget == null) {
            Box box = companion.getBoundingBox().expand(SCAN_RANGE);
            List<ItemEntity> items = serverWorld.getEntitiesByClass(
                ItemEntity.class,
                box,
                item -> item.isAlive() && !item.getStack().isEmpty()
                    && matchesFilter(item)
            );

            if (items.isEmpty()) {
                return this.pickedUp > 0
                    ? SkillResult.success("picked up " + this.pickedUp + " items")
                    : SkillResult.failed(FailureCode.NO_ITEM, "no_items_nearby", true);
            }

            // Sort by priority (valuable first), then by distance (closer first)
            this.currentTarget = items.stream()
                .min(Comparator
                    .<ItemEntity>comparingInt(item -> -itemPriority(item.getStack()))
                    .thenComparingDouble(item ->
                        companion.squaredDistanceTo(item.getX(), item.getY(), item.getZ())))
                .orElse(null);
        }

        if (this.currentTarget == null) {
            return SkillResult.success("picked up " + this.pickedUp + " items");
        }

        // Validate target is still alive before approaching
        if (this.currentTarget.isRemoved() || !this.currentTarget.isAlive() || this.currentTarget.getStack().isEmpty()) {
            this.currentTarget = null;
            this.staleTicks = 0;
            return SkillResult.running("target gone, finding next", Math.max(0.01f, Math.min(0.99f, (float) this.pickedUp * 0.15f)));
        }

        // 이동
        double distSq = companion.squaredDistanceTo(
            this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ());
        if (distSq > PICKUP_RANGE_SQ) {
            companion.getNavigation().startMovingTo(this.currentTarget, 1.2);
            companion.getLookControl().lookAt(this.currentTarget, 30.0F, 30.0F);
            return SkillResult.running("approaching item", Math.max(0.01f, Math.min(0.99f, (float) this.pickedUp * 0.15f)));
        }

        // 줍기 — InventoryController로 추가 후 엔티티 제거
        ItemStack worldStack = this.currentTarget.getStack();
        if (worldStack.isEmpty()) {
            this.currentTarget = null;
            this.staleTicks = 0;
            return SkillResult.running("item vanished, finding next", Math.max(0.01f, Math.min(0.99f, (float) this.pickedUp * 0.15f)));
        }

        String itemName = Registries.ITEM.getId(worldStack.getItem()).getPath();
        int count = worldStack.getCount();

        inv.add(worldStack.copy());
        this.currentTarget.discard();
        this.pickedUp++;
        this.currentTarget = null;
        this.staleTicks = 0;

        return SkillResult.running("picked up " + count + "x " + itemName + " (total " + this.pickedUp + ")", Math.max(0.01f, Math.min(0.99f, (float) this.pickedUp * 0.15f)));
    }

    @Override
    public void cancel() {
        this.pickedUp = 0;
        this.currentTarget = null;
        this.staleTicks = 0;
    }

    private boolean matchesFilter(ItemEntity item) {
        if (this.filterItem == null || this.filterItem.isEmpty()) return true;
        String id = Registries.ITEM.getId(item.getStack().getItem()).getPath();
        return id.contains(this.filterItem) || this.filterItem.contains(id);
    }
}
