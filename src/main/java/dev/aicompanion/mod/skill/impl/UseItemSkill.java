package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;

import java.util.List;
import java.util.Locale;

/**
 * 아이템 사용 스킬 (포션, 엔더 진주, 방패 등).
 * 인벤토리에서 지정 아이템을 찾아 메인핸드에 장착 후 사용 동작을 수행합니다.
 *
 * Receipt: 사용 전 아이템명과 수량, 사용 후 결과를 기록합니다.
 */
public final class UseItemSkill implements Skill {

    private static final int USE_DURATION_TICKS = 20;

    private final String requestedItem;
    private Hand usingHand;
    private int useTicks;
    private String itemName = "";
    private int countBefore;

    public UseItemSkill(String requestedItem) {
        this.requestedItem = requestedItem != null ? requestedItem : "";
    }

    @Override
    public String name() {
        return "use_item";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("use_item")
            .controls(ControlLane.HAND)
            .timeoutTicks(80)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        String target = this.requestedItem;
        if ((target == null || target.isBlank()) && ctx != null) {
            String ctxItem = ctx.itemId();
            if (ctxItem == null || ctxItem.isBlank()) {
                JsonObject args = ctx.args();
                if (args != null && args.has("item")) {
                    ctxItem = args.get("item").getAsString();
                } else if (args != null && args.has("item_id")) {
                    ctxItem = args.get("item_id").getAsString();
                }
            }
            if (ctxItem != null && !ctxItem.isBlank()) {
                target = ctxItem.toLowerCase(Locale.ROOT).trim().replace("minecraft:", "");
            }
        }
        return tickInternal(companion, target);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tickInternal(companion, this.requestedItem);
    }

    private SkillResult tickInternal(CompanionEntity companion, String target) {
        // 사용 애니메이션 진행 중
        if (this.usingHand != null) {
            this.useTicks++;
            if (this.useTicks >= USE_DURATION_TICKS) {
                ItemStack stack = companion.getStackInHand(this.usingHand);
                if (stack == null) stack = ItemStack.EMPTY;
                int countAfter = stack.isEmpty() ? 0 : stack.getCount();

                // Apply vanilla item effects BEFORE consuming
                if (!stack.isEmpty()) {
                    applyItemEffects(companion, stack);
                    stack.decrement(1);
                }
                this.usingHand = null;
                this.useTicks = 0;

                String msg = this.itemName + " 사용 완료"
                    + " (수량 " + this.countBefore + " -> " + Math.max(0, countAfter - 1) + ")";
                return SkillResult.success(msg);
            }
            return SkillResult.running("using " + this.itemName + " " + this.useTicks + "/" + USE_DURATION_TICKS, (float) this.useTicks / USE_DURATION_TICKS);
        }

        if (target == null || target.isBlank()) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "사용할 아이템이 지정되지 않음", true);
        }

        // 메인핸드/오프핸드에서 먼저 확인
        for (Hand hand : Hand.values()) {
            ItemStack handStack = companion.getStackInHand(hand);
            if (!handStack.isEmpty()) {
                String handItemId = Registries.ITEM.getId(handStack.getItem()).getPath();
                if (handItemId.contains(target) || target.contains(handItemId)) {
                    return startUsing(companion, hand, handStack);
                }
            }
        }

        // 인벤토리에서 찾기
        if (companion.getInventoryController() != null) {
            List<ItemStack> extracted = companion.getInventoryController()
                .extractMatchingStacks(target, 1);
            if (!extracted.isEmpty()) {
                for (ItemStack stack : extracted) {
                    if (!stack.isEmpty()) {
                        companion.setStackInHand(Hand.MAIN_HAND, stack);
                        return startUsing(companion, Hand.MAIN_HAND, stack);
                    }
                }
            }
        }

        return SkillResult.failed(FailureCode.NO_ITEM,
            "인벤토리에 해당 아이템 없음: " + target, true);
    }

    private SkillResult startUsing(CompanionEntity companion, Hand hand, ItemStack stack) {
        this.itemName = Registries.ITEM.getId(stack.getItem()).getPath();
        this.countBefore = stack.getCount();
        this.usingHand = hand;
        this.useTicks = 0;
        companion.setCurrentHand(hand);
        return SkillResult.running("using " + this.itemName + " 0/" + USE_DURATION_TICKS, 0.0f);
    }

    /**
     * Apply vanilla item effects: potion status effects, food healing/hunger.
     */
    private void applyItemEffects(CompanionEntity companion, ItemStack stack) {
        // Potion effects via PotionContentsComponent (MC 1.21.4)
        try {
            PotionContentsComponent potionContents = stack.get(DataComponentTypes.POTION_CONTENTS);
            if (potionContents != null) {
                potionContents.forEachEffect(effect -> {
                    companion.addStatusEffect(new StatusEffectInstance(effect));
                });
                return; // Potion handled — skip food logic
            }
        } catch (Exception e) {
            // PotionContentsComponent API may differ; log and continue
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[UseItemSkill] Potion effect application failed: {}", e.getMessage());
        }

        // Food effects: restore hunger and heal
        if (stack.contains(DataComponentTypes.FOOD)) {
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            int nutrition = CompanionEntity.getFoodNutrition(itemId);
            double saturation = CompanionEntity.getFoodSaturation(itemId);
            companion.addFood(nutrition, saturation);
            companion.heal(nutrition); // food also heals
        }
    }

    @Override
    public void cancel() {
        this.usingHand = null;
        this.useTicks = 0;
    }
}
