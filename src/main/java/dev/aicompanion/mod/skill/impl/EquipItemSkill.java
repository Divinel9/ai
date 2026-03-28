package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;

import java.util.Locale;
import java.util.Optional;

/**
 * 특정 아이템을 이름으로 지정하여 장착하는 스킬.
 * EquipBestWeaponSkill과 달리, 사용자가 정확한 아이템을 지정할 때 사용합니다.
 *
 * Receipt: 장착 전 손에 들고 있던 아이템명, 장착 후 아이템명을 기록합니다.
 */
public final class EquipItemSkill implements Skill {

    private final String requestedItem;

    public EquipItemSkill(String requestedItem) {
        this.requestedItem = requestedItem != null ? requestedItem : "";
    }

    @Override
    public String name() {
        return "equip_item";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("equip_item")
            .controls(ControlLane.HAND)
            .timeoutTicks(60)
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
        return equipItem(companion, target);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return equipItem(companion, this.requestedItem);
    }

    private SkillResult equipItem(CompanionEntity companion, String target) {
        if (target == null || target.isBlank()) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "장착할 아이템이 지정되지 않음", true);
        }

        InventoryController inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }

        // Receipt: 장착 전 메인핸드 아이템 기록
        ItemStack beforeStack = companion.getStackInHand(Hand.MAIN_HAND);
        String beforeItem = beforeStack.isEmpty()
            ? "empty"
            : Registries.ITEM.getId(beforeStack.getItem()).getPath();

        // 인벤토리에서 장비 추출
        Optional<InventoryController.EquippedItem> equipped = inv.extractEquipment(target);
        if (equipped.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "인벤토리에 해당 장비 없음: " + target
                    + " (현재 메인핸드: " + beforeItem + ")", true);
        }

        InventoryController.EquippedItem item = equipped.get();
        EquipmentSlot slot = item.slot();

        // 기존 슬롯 아이템을 인벤토리로 반환
        ItemStack existing = companion.getEquippedStack(slot);
        if (!existing.isEmpty()) {
            inv.returnStack(existing.copy());
        }

        // 새 아이템 장착
        companion.equipStack(slot, item.stack());
        String afterItem = Registries.ITEM.getId(item.stack().getItem()).getPath();

        // Receipt: 장착 결과 메시지
        String msg = afterItem + " 장착 완료"
            + " (슬롯: " + slot.getName()
            + ", 이전: " + beforeItem
            + " -> 이후: " + afterItem + ")";
        return SkillResult.success(msg);
    }
}
