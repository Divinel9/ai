package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class EatSkill implements Skill {
    @Override
    public String name() { return "eat"; }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        // 메인핸드에서 음식 찾기
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (mainHand.contains(DataComponentTypes.FOOD)) {
            companion.setCurrentHand(Hand.MAIN_HAND);
            companion.heal(2.0F);
            mainHand.decrement(1);
            return SkillResult.success("ate " + mainHand.getItem().toString());
        }

        ItemStack offHand = companion.getStackInHand(Hand.OFF_HAND);
        if (offHand.contains(DataComponentTypes.FOOD)) {
            companion.setCurrentHand(Hand.OFF_HAND);
            companion.heal(2.0F);
            offHand.decrement(1);
            return SkillResult.success("ate " + offHand.getItem().toString());
        }

        return SkillResult.failed("no_food");
    }
}
