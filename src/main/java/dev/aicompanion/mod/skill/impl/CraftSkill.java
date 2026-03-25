package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class CraftSkill implements Skill {
    private final String itemId;
    private final int count;

    public CraftSkill(String itemId, int count) {
        this.itemId = itemId;
        this.count = count;
    }

    @Override
    public String name() { return "craft"; }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        // TODO: 실제 레시피 조회 + 재료 확인 + 제작
        // 지금은 기본 동작만: 아이템 존재 확인
        Item item = Registries.ITEM.get(Identifier.of("minecraft", this.itemId));
        if (item == null) {
            return SkillResult.failed("unknown_item: " + this.itemId);
        }
        return SkillResult.failed("craft_not_yet_implemented: " + this.itemId);
    }
}
