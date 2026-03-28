package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 음식을 먹는 스킬.
 * - 음식 우선순위 랭킹 (golden_carrot > cooked_beef > ...)
 * - 32틱 먹기 애니메이션 (EAT_DURATION_TICKS)
 * - 체력/허기 기반으로 최적 음식 선택
 * - 인벤토리에서 최고 우선순위 음식 탐색
 */
public final class EatSkill implements Skill {
    private static final int EAT_DURATION_TICKS = 32;
    private static final int HUNGER_EAT_THRESHOLD = 14;

    /** 음식 우선순위 — 높을수록 좋음 */
    private static final Map<Item, Integer> FOOD_PRIORITY = Map.ofEntries(
        Map.entry(Items.GOLDEN_CARROT, 100),
        Map.entry(Items.GOLDEN_APPLE, 95),
        Map.entry(Items.COOKED_BEEF, 90),
        Map.entry(Items.COOKED_PORKCHOP, 85),
        Map.entry(Items.COOKED_MUTTON, 80),
        Map.entry(Items.COOKED_CHICKEN, 75),
        Map.entry(Items.COOKED_SALMON, 70),
        Map.entry(Items.COOKED_COD, 65),
        Map.entry(Items.BREAD, 60),
        Map.entry(Items.BAKED_POTATO, 55),
        Map.entry(Items.CARROT, 50),
        Map.entry(Items.APPLE, 45),
        Map.entry(Items.MELON_SLICE, 30),
        Map.entry(Items.SWEET_BERRIES, 25),
        Map.entry(Items.COOKIE, 20),
        Map.entry(Items.DRIED_KELP, 15),
        Map.entry(Items.POTATO, 10),
        // 날것 고기 — 낮은 우선순위
        Map.entry(Items.BEEF, 5),
        Map.entry(Items.PORKCHOP, 5),
        Map.entry(Items.CHICKEN, 3),
        Map.entry(Items.MUTTON, 5)
    );

    private Hand eatingHand;
    private int eatingTicks;
    private String foodName = "";
    private float healthBefore;
    private int hungerBefore;

    @Override
    public String name() { return "eat"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("eat")
            .controls(ControlLane.HAND)
            .timeoutTicks(100)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: check if ctx specifies a particular food item
        String requestedFood = null;
        if (ctx != null) {
            String ctxItem = ctx.itemId();
            if (ctxItem == null || ctxItem.isBlank()) {
                if (ctx.args().has("item")) ctxItem = ctx.args().get("item").getAsString();
                else if (ctx.args().has("food")) ctxItem = ctx.args().get("food").getAsString();
            }
            if (ctxItem != null && !ctxItem.isBlank()) {
                requestedFood = ctxItem.toLowerCase(Locale.ROOT).trim().replace("minecraft:", "");
            }
        }
        return tickInternal(companion, requestedFood);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tickInternal(companion, null);
    }

    private SkillResult tickInternal(CompanionEntity companion, String requestedFood) {
        // 이미 먹는 중이면 계속 진행
        if (this.eatingHand != null) {
            this.eatingTicks++;
            if (this.eatingTicks >= EAT_DURATION_TICKS) {
                // 먹기 완료 — 허기/체력 적용 후 변화량 검증
                ItemStack stack = companion.getStackInHand(this.eatingHand);
                int nutrition = CompanionEntity.getFoodNutrition(this.foodName);
                double saturation = CompanionEntity.getFoodSaturation(this.foodName);
                float healAmount = getHealAmount(stack);
                companion.addFood(nutrition, saturation);
                companion.heal(healAmount);
                stack.decrement(1);

                // 먹기 전/후 비교
                float healthAfter = companion.getHealth();
                int hungerAfter = companion.getFoodLevel();
                int hungerGain = hungerAfter - this.hungerBefore;
                float healthGain = healthAfter - this.healthBefore;

                this.eatingHand = null;
                this.eatingTicks = 0;

                String msg = this.foodName + " 먹어서 허기 +" + hungerGain + " 회복"
                    + " (체력 " + String.format("%.1f", this.healthBefore)
                    + "→" + String.format("%.1f", healthAfter)
                    + ", 허기 " + this.hungerBefore + "→" + hungerAfter + ")";
                return SkillResult.success(msg);
            }
            // 먹기 애니메이션 진행 중
            return SkillResult.running("eating " + this.foodName + " " + this.eatingTicks + "/" + EAT_DURATION_TICKS, (float) this.eatingTicks / EAT_DURATION_TICKS);
        }

        // If a specific food was requested, try to find it first
        if (requestedFood != null && companion.getInventoryController() != null) {
            ItemStack requestedStack = findSpecificFoodInInventory(companion, requestedFood);
            if (requestedStack != null && !requestedStack.isEmpty()) {
                companion.setStackInHand(Hand.MAIN_HAND, requestedStack);
                this.foodName = Registries.ITEM.getId(requestedStack.getItem()).getPath();
                this.eatingHand = Hand.MAIN_HAND;
                this.eatingTicks = 0;
                snapshotBefore(companion);
                companion.setCurrentHand(Hand.MAIN_HAND);
                return SkillResult.running("eating " + this.foodName + " 0/" + EAT_DURATION_TICKS, (float) this.eatingTicks / EAT_DURATION_TICKS);
            }
            // Also check hands for the requested food
            for (Hand hand : Hand.values()) {
                ItemStack handStack = companion.getStackInHand(hand);
                if (isFood(handStack)) {
                    String handItemId = Registries.ITEM.getId(handStack.getItem()).getPath();
                    if (handItemId.contains(requestedFood) || requestedFood.contains(handItemId)) {
                        this.foodName = handItemId;
                        this.eatingHand = hand;
                        this.eatingTicks = 0;
                        snapshotBefore(companion);
                        companion.setCurrentHand(hand);
                        return SkillResult.running("eating " + this.foodName + " 0/" + EAT_DURATION_TICKS, (float) this.eatingTicks / EAT_DURATION_TICKS);
                    }
                }
            }
            // Requested food not found — fall through to priority-based selection
        }

        // 최적 음식 찾기 — 메인핸드 > 오프핸드 > 인벤토리
        Hand bestHand = null;
        int bestPriority = -1;

        // 메인핸드 확인
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (isFood(mainHand)) {
            bestHand = Hand.MAIN_HAND;
            bestPriority = getFoodPriority(mainHand);
        }

        // 오프핸드 확인
        ItemStack offHand = companion.getStackInHand(Hand.OFF_HAND);
        if (isFood(offHand)) {
            int offPriority = getFoodPriority(offHand);
            if (offPriority > bestPriority) {
                bestHand = Hand.OFF_HAND;
                bestPriority = offPriority;
            }
        }

        // 인벤토리에서 더 좋은 음식 찾아서 메인핸드에 장비
        if (companion.getInventoryController() != null) {
            ItemStack bestInv = findBestFoodInInventory(companion);
            if (bestInv != null && !bestInv.isEmpty()) {
                int invPriority = getFoodPriority(bestInv);
                if (invPriority > bestPriority) {
                    // 인벤토리 음식이 더 좋으면 메인핸드에 설정
                    companion.setStackInHand(Hand.MAIN_HAND, bestInv);
                    bestHand = Hand.MAIN_HAND;
                    bestPriority = invPriority;
                }
            }
        }

        if (bestHand == null) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "인벤토리와 손에 먹을 수 있는 음식이 없음", true);
        }

        // 먹기 시작
        ItemStack foodStack = companion.getStackInHand(bestHand);
        this.foodName = Registries.ITEM.getId(foodStack.getItem()).getPath();
        this.eatingHand = bestHand;
        this.eatingTicks = 0;
        snapshotBefore(companion);
        companion.setCurrentHand(bestHand);

        return SkillResult.running("eating " + this.foodName + " 0/" + EAT_DURATION_TICKS, (float) this.eatingTicks / EAT_DURATION_TICKS);
    }

    @Override
    public void cancel() {
        this.eatingHand = null;
        this.eatingTicks = 0;
    }

    /** 먹기 시작 전 체력/허기 스냅샷 저장 */
    private void snapshotBefore(CompanionEntity companion) {
        this.healthBefore = companion.getHealth();
        this.hungerBefore = companion.getFoodLevel();
    }

    private boolean isFood(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.contains(DataComponentTypes.FOOD);
    }

    private int getFoodPriority(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return -1;
        Integer priority = FOOD_PRIORITY.get(stack.getItem());
        if (priority != null) return priority;
        // 알 수 없는 음식이지만 FOOD 컴포넌트가 있으면 기본 점수
        if (stack.contains(DataComponentTypes.FOOD)) return 1;
        return -1;
    }

    private float getHealAmount(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 1.0F;
        FoodComponent food = stack.get(DataComponentTypes.FOOD);
        if (food != null) {
            // FoodComponent에서 nutrition 값 추출 시도
            try {
                java.lang.reflect.Method method = food.getClass().getMethod("nutrition");
                Object result = method.invoke(food);
                if (result instanceof Number n) {
                    return Math.max(1.0F, n.floatValue() * 0.5F);
                }
            } catch (ReflectiveOperationException ignored) {}
        }
        return 2.0F;
    }

    /**
     * 인벤토리에서 특정 음식을 이름으로 찾아 추출.
     * item ID에 requestedFood가 포함되어 있으면 매치.
     */
    private ItemStack findSpecificFoodInInventory(CompanionEntity companion, String requestedFood) {
        var inv = companion.getInventoryController();
        if (inv == null || requestedFood == null) return null;

        // Try exact match first via extractMatchingStacks
        List<ItemStack> extracted = inv.extractMatchingStacks(requestedFood, 1);
        if (!extracted.isEmpty()) {
            for (ItemStack stack : extracted) {
                if (!stack.isEmpty() && isFood(stack)) return stack;
                // If extracted but not food, return it back
                if (!stack.isEmpty()) inv.returnStack(stack);
            }
        }
        return null;
    }

    /**
     * 인벤토리에서 최고 우선순위 음식을 찾아 추출.
     * FOOD_PRIORITY 리스트의 아이템을 순서대로 시도.
     */
    private ItemStack findBestFoodInInventory(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return null;

        // 우선순위 높은 음식부터 인벤토리에서 추출 시도
        for (Map.Entry<Item, Integer> entry : FOOD_PRIORITY.entrySet().stream()
                .sorted(Map.Entry.<Item, Integer>comparingByValue().reversed())
                .toList()) {
            String itemId = Registries.ITEM.getId(entry.getKey()).getPath();
            List<ItemStack> extracted = inv.extractMatchingStacks(itemId, 1);
            if (!extracted.isEmpty()) {
                // 첫 번째 비어있지 않은 스택 반환
                for (ItemStack stack : extracted) {
                    if (!stack.isEmpty()) return stack;
                }
            }
        }
        return null;
    }
}
