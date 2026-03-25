package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

public final class MineBlockSkill implements Skill {
    private static final double REACH_DISTANCE_SQ = 9.0D; // 3블록 (위쪽도 닿게)
    private static final int SCAN_RADIUS = 24;
    private static final int SCAN_HEIGHT = 16;

    // 한국어/영어 일반 명칭 → 실제 블록 ID 매핑
    private static final java.util.Map<String, List<String>> ALIASES = java.util.Map.ofEntries(
        // 나무
        java.util.Map.entry("나무", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        java.util.Map.entry("원목", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        java.util.Map.entry("wood", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        java.util.Map.entry("log", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        java.util.Map.entry("참나무", List.of("oak_log")),
        java.util.Map.entry("자작나무", List.of("birch_log")),
        java.util.Map.entry("가문비나무", List.of("spruce_log")),
        java.util.Map.entry("정글나무", List.of("jungle_log")),
        java.util.Map.entry("아카시아", List.of("acacia_log")),
        java.util.Map.entry("벚꽃나무", List.of("cherry_log")),
        // 돌
        java.util.Map.entry("돌", List.of("stone", "cobblestone", "deepslate")),
        java.util.Map.entry("석재", List.of("stone", "cobblestone")),
        java.util.Map.entry("조약돌", List.of("cobblestone")),
        java.util.Map.entry("stone", List.of("stone", "cobblestone", "deepslate")),
        // 광석
        java.util.Map.entry("광석", List.of("coal_ore", "iron_ore", "gold_ore", "diamond_ore", "emerald_ore", "lapis_ore", "redstone_ore", "copper_ore")),
        java.util.Map.entry("ore", List.of("coal_ore", "iron_ore", "gold_ore", "diamond_ore", "emerald_ore", "lapis_ore", "redstone_ore", "copper_ore")),
        java.util.Map.entry("철", List.of("iron_ore", "deepslate_iron_ore")),
        java.util.Map.entry("철광석", List.of("iron_ore", "deepslate_iron_ore")),
        java.util.Map.entry("다이아", List.of("diamond_ore", "deepslate_diamond_ore")),
        java.util.Map.entry("다이아몬드", List.of("diamond_ore", "deepslate_diamond_ore")),
        java.util.Map.entry("금", List.of("gold_ore", "deepslate_gold_ore")),
        java.util.Map.entry("석탄", List.of("coal_ore", "deepslate_coal_ore")),
        java.util.Map.entry("구리", List.of("copper_ore", "deepslate_copper_ore")),
        java.util.Map.entry("에메랄드", List.of("emerald_ore", "deepslate_emerald_ore")),
        java.util.Map.entry("레드스톤", List.of("redstone_ore", "deepslate_redstone_ore")),
        // 흙/모래
        java.util.Map.entry("흙", List.of("dirt", "grass_block")),
        java.util.Map.entry("모래", List.of("sand", "red_sand")),
        java.util.Map.entry("자갈", List.of("gravel"))
    );

    private final String blockId;
    private final List<String> resolvedIds;
    private final int targetCount;
    private int minedCount;
    private BlockPos currentTarget;

    public MineBlockSkill(String blockId, int count) {
        this.blockId = blockId;
        this.resolvedIds = resolveBlockIds(blockId);
        this.targetCount = count;
    }

    @Override
    public String name() {
        return "mine_block";
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // 1. 타겟 없으면 찾기
        if (this.currentTarget == null || !isTargetBlock(serverWorld, this.currentTarget)) {
            this.currentTarget = findNearestBlock(companion, serverWorld);
            if (this.currentTarget == null) {
                if (this.minedCount > 0) {
                    return SkillResult.success("mined " + this.minedCount + " (no more found)");
                }
                return SkillResult.failed("block_not_found: " + this.blockId);
            }
        }

        // 2. 타겟까지 이동 (수평 거리 기준, 위쪽 블록은 제자리서 캘 수 있음)
        double horizontalDistSq = horizontalDistanceSq(companion, this.currentTarget);
        double fullDistSq = companion.squaredDistanceTo(
            this.currentTarget.getX() + 0.5,
            this.currentTarget.getY() + 0.5,
            this.currentTarget.getZ() + 0.5
        );

        if (horizontalDistSq > 4.0D) { // 수평 2블록 이내로 접근
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX() + 0.5,
                companion.getBlockPos().getY(), // 자기 높이로 이동
                this.currentTarget.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("navigating to " + this.blockId + " " + this.minedCount + "/" + this.targetCount);
        }

        // 위쪽 블록이면 올려다보기
        if (this.currentTarget.getY() > companion.getBlockPos().getY() + 1) {
            companion.getLookControl().lookAt(
                this.currentTarget.getX() + 0.5,
                this.currentTarget.getY() + 0.5,
                this.currentTarget.getZ() + 0.5
            );
        }

        // 3. 채굴
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.breakBlock(this.currentTarget, true, companion);
        this.minedCount++;

        // 나무면 위로 연속 체크 (통나무 전체 벌목)
        if (isLog(serverWorld, this.currentTarget)) {
            BlockPos above = this.currentTarget.up();
            if (isLog(serverWorld, above)) {
                this.currentTarget = above; // 다음 틱에 위 블록 캐기
                return SkillResult.running("chopping upward " + this.minedCount + "/" + this.targetCount);
            }
        }

        this.currentTarget = null;

        // 4. 목표 달성 확인
        if (this.minedCount >= this.targetCount) {
            return SkillResult.success("mined " + this.minedCount + " " + this.blockId);
        }
        return SkillResult.running("mining " + this.blockId + " " + this.minedCount + "/" + this.targetCount);
    }

    private boolean isLog(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        return id.contains("log") || id.contains("stem") || id.contains("wood");
    }

    private boolean isTargetBlock(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return false;
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        for (String resolved : this.resolvedIds) {
            if (id.contains(resolved) || resolved.contains(id)) {
                return true;
            }
        }
        return false;
    }

    private BlockPos findNearestBlock(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -SCAN_HEIGHT; dy <= SCAN_HEIGHT; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (isTargetBlock(world, pos)) {
                        double distSq = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        if (distSq < nearestDistSq) {
                            nearestDistSq = distSq;
                            nearest = pos;
                        }
                    }
                }
            }
        }
        return nearest;
    }

    private double horizontalDistanceSq(CompanionEntity companion, BlockPos pos) {
        double dx = companion.getX() - (pos.getX() + 0.5);
        double dz = companion.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    private static List<String> resolveBlockIds(String input) {
        // 별칭 확인
        if (ALIASES.containsKey(input)) {
            return ALIASES.get(input);
        }
        // 별칭에 포함되는지 확인 (부분 매칭)
        for (var entry : ALIASES.entrySet()) {
            if (input.contains(entry.getKey()) || entry.getKey().contains(input)) {
                return entry.getValue();
            }
        }
        // 그대로 사용
        return List.of(input);
    }
}
