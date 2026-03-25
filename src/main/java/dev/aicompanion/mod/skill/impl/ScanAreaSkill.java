package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ScanAreaSkill implements Skill {
    private final int radius;

    public ScanAreaSkill(int radius) {
        this.radius = radius > 0 ? radius : 16;
    }

    @Override
    public String name() { return "scan_area"; }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // 주변 엔티티 카운트
        Box box = companion.getBoundingBox().expand(this.radius);
        Map<String, Integer> entityCounts = new LinkedHashMap<>();
        for (LivingEntity entity : serverWorld.getEntitiesByClass(LivingEntity.class, box,
                e -> e.isAlive() && e != companion && !(e instanceof ServerPlayerEntity))) {
            String id = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            entityCounts.merge(id, 1, Integer::sum);
        }

        // 결과 보고
        StringBuilder report = new StringBuilder("주변 " + this.radius + "블록: ");
        if (entityCounts.isEmpty()) {
            report.append("아무것도 없어.");
        } else {
            entityCounts.forEach((name, count) -> report.append(name).append(" ").append(count).append("마리, "));
            report.setLength(report.length() - 2); // 마지막 ", " 제거
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + report), false);
        }

        return SkillResult.success(report.toString());
    }
}
