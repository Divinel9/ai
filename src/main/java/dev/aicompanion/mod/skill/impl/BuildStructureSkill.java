package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 간단한 구조물을 짓는다.
 * 지원 구조물: shelter(대피소), wall(벽), tower(감시탑), house(집)
 * PLACE_INTERVAL_TICKS(4틱)마다 1블록씩 설치.
 * - 설치 전 support validation (공중에 뜨는 블록 방지)
 * - 방향 블록(문, 계단 등) HORIZONTAL_FACING 자동 설정
 * - 설치 사운드 재생
 * - 시야 확인 후 설치
 */
public final class BuildStructureSkill implements Skill {
    private static final double REACH_SQ = 16.0D;  // 4블록
    private static final int STUCK_THRESHOLD = 40;  // 2초 동안 못 가면 스킵
    private static final int PLACE_INTERVAL_TICKS = 4;  // 4틱마다 1블록 설치
    private int skippedNoMaterial;  // 재료 부족으로 스킵된 블록 수
    private int placedCount;       // 실제로 설치한 블록 수

    private static final Map<String, String> TYPE_ALIASES = Map.ofEntries(
        Map.entry("대피소", "shelter"), Map.entry("쉘터", "shelter"),
        Map.entry("벽", "wall"), Map.entry("담", "wall"),
        Map.entry("탑", "tower"), Map.entry("감시탑", "tower"),
        Map.entry("집", "house"), Map.entry("오두막", "house")
    );

    private final String structureType;
    private final List<BuildStep> steps = new ArrayList<>();
    private int stepIndex;
    private int stuckTicks;
    private long lastPlacementTick = Long.MIN_VALUE;

    private record BuildStep(BlockPos pos, BlockState state) {}

    public BuildStructureSkill(String type, BlockPos origin) {
        this.structureType = TYPE_ALIASES.getOrDefault(type, type);
        generateBlueprint(origin);
    }

    @Override
    public String name() { return "build_structure"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("build_structure")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(3600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.STUCK)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        if (this.stepIndex >= this.steps.size()) {
            String msg = "built " + this.structureType + " (" + this.placedCount + " placed";
            if (this.skippedNoMaterial > 0) msg += ", " + this.skippedNoMaterial + " skipped:no_material";
            msg += ")";
            return SkillResult.success(msg);
        }

        // 이미 놓인 블록은 스킵
        while (this.stepIndex < this.steps.size()) {
            BuildStep s = this.steps.get(this.stepIndex);
            BlockState existing = serverWorld.getBlockState(s.pos);
            if (!existing.isAir() && !existing.isReplaceable()) {
                this.stepIndex++;
                continue;
            }
            break;
        }
        if (this.stepIndex >= this.steps.size()) {
            String msg = "built " + this.structureType + " (" + this.placedCount + " placed";
            if (this.skippedNoMaterial > 0) msg += ", " + this.skippedNoMaterial + " skipped:no_material";
            msg += ")";
            return SkillResult.success(msg);
        }

        // PLACE_INTERVAL_TICKS 간격 체크 — 매 틱 놓지 않음
        long currentTick = serverWorld.getTime();
        if (this.lastPlacementTick != Long.MIN_VALUE && currentTick - this.lastPlacementTick < PLACE_INTERVAL_TICKS) {
            return SkillResult.running("waiting " + this.stepIndex + "/" + this.steps.size());
        }

        BuildStep step = this.steps.get(this.stepIndex);

        // 수평 거리로 판단
        double dx = companion.getX() - (step.pos.getX() + 0.5);
        double dz = companion.getZ() - (step.pos.getZ() + 0.5);
        double horizDistSq = dx * dx + dz * dz;

        if (horizDistSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                step.pos.getX() + 0.5, companion.getBlockPos().getY(), step.pos.getZ() + 0.5, 1.0);
            this.stuckTicks++;
            if (this.stuckTicks > STUCK_THRESHOLD) {
                this.stepIndex++;
                this.stuckTicks = 0;
            }
            return SkillResult.running("moving to build pos " + this.stepIndex + "/" + this.steps.size());
        }

        this.stuckTicks = 0;

        // 시야 확인 — 직접 볼 수 없으면 이동
        if (!hasDirectLineOfSight(companion, step.pos)) {
            companion.getNavigation().startMovingTo(
                step.pos.getX() + 0.5, companion.getBlockPos().getY(), step.pos.getZ() + 0.5, 1.0);
            return SkillResult.running("repositioning for line of sight " + this.stepIndex + "/" + this.steps.size());
        }

        // support validation — 공중에 뜨는 블록 방지
        if (!hasPlacementSupport(serverWorld, step.pos, step.state)) {
            // support 없으면 스킵 (허공에 놓으면 부자연스러움)
            this.stepIndex++;
            return SkillResult.running("skipped unsupported pos " + this.stepIndex + "/" + this.steps.size());
        }

        // 바라보기
        companion.getLookControl().lookAt(step.pos.getX() + 0.5, step.pos.getY() + 0.5, step.pos.getZ() + 0.5);

        // 인벤토리에서 재료 확인 + 소비
        InventoryController inv = companion.getInventoryController();
        if (!consumeBlockFromInventory(inv, step.state)) {
            // 재료 부족 → 스킵
            this.skippedNoMaterial++;
            this.stepIndex++;
            if (this.skippedNoMaterial >= this.steps.size()) {
                return SkillResult.failed("no_materials: 재료가 부족해서 건설할 수 없어");
            }
            return SkillResult.running("no material for block, skipping " + this.stepIndex + "/" + this.steps.size());
        }

        // 방향 블록 상태 보정 (HORIZONTAL_FACING 등)
        BlockState placedState = orientState(companion, step.state);

        // 설치
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockState(step.pos, placedState);

        // 설치 사운드 재생
        serverWorld.playSound(
            null,
            step.pos,
            placedState.getSoundGroup().getPlaceSound(),
            SoundCategory.BLOCKS,
            1.0F,
            1.0F
        );

        this.lastPlacementTick = currentTick;
        this.placedCount++;
        this.stepIndex++;

        return SkillResult.running("building " + this.structureType + " " + this.stepIndex + "/" + this.steps.size());
    }

    /**
     * 인벤토리에서 블록 아이템 1개 소비. 해당 블록의 아이템이 있으면 소비하고 true 반환.
     */
    private boolean consumeBlockFromInventory(InventoryController inv, BlockState state) {
        if (inv == null) {
            return false;
        }
        Item blockItem = state.getBlock().asItem();
        if (blockItem == Items.AIR) {
            // 아이템으로 변환 불가 (예: fire 등) → 허용 (장식 블록)
            return true;
        }
        return inv.consume(blockItem, 1);
    }

    /**
     * 블록 설치 전 지지대 확인. 블록 자체가 canPlaceAt이면 OK,
     * 아니면 인접한 방향에 비-공기 블록이 있어야 설치 가능.
     */
    private boolean hasPlacementSupport(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.canPlaceAt(world, pos)) {
            return true;
        }
        for (Direction direction : Direction.values()) {
            BlockState neighbor = world.getBlockState(pos.offset(direction));
            if (!neighbor.isAir()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 방향 블록(문, 계단 등)의 HORIZONTAL_FACING / FACING 속성을
     * 동료가 바라보는 반대 방향으로 설정.
     */
    private BlockState orientState(CompanionEntity companion, BlockState targetState) {
        BlockState result = targetState;
        Direction facing = companion.getHorizontalFacing().getOpposite();
        if (result.contains(Properties.HORIZONTAL_FACING)) {
            result = result.with(Properties.HORIZONTAL_FACING, facing);
        }
        if (result.contains(Properties.FACING)) {
            result = result.with(Properties.FACING, facing);
        }
        return result;
    }

    /**
     * 동료 눈높이에서 목표 블록까지 시야 확인.
     */
    private boolean hasDirectLineOfSight(CompanionEntity companion, BlockPos pos) {
        Vec3d eye = companion.getEyePos();
        Vec3d center = Vec3d.ofCenter(pos);
        BlockHitResult hit = companion.getWorld().raycast(new RaycastContext(
            eye,
            center,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            companion
        ));
        return hit.getType() == HitResult.Type.MISS || pos.equals(hit.getBlockPos());
    }

    private void generateBlueprint(BlockPos origin) {
        switch (this.structureType) {
            case "shelter" -> generateShelter(origin);
            case "wall" -> generateWall(origin);
            case "tower" -> generateTower(origin);
            case "house" -> generateHouse(origin);
            default -> generateShelter(origin);
        }
    }

    /**
     * 3x3x3 대피소 (입구 1칸)
     */
    private void generateShelter(BlockPos origin) {
        BlockState wall = Blocks.OAK_PLANKS.getDefaultState();
        BlockState roof = Blocks.OAK_SLAB.getDefaultState();

        // 바닥 (3x3)
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                steps.add(new BuildStep(origin.add(x, 0, z), wall));
            }
        }
        // 벽 (높이 2, 입구는 z=0 x=1)
        for (int y = 1; y <= 2; y++) {
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    if (x == 0 || x == 2 || z == 0 || z == 2) {
                        if (z == 0 && x == 1 && y <= 2) continue;
                        steps.add(new BuildStep(origin.add(x, y, z), wall));
                    }
                }
            }
        }
        // 지붕 (3x3)
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                steps.add(new BuildStep(origin.add(x, 3, z), roof));
            }
        }
    }

    /**
     * 직선 벽 (길이 7, 높이 3)
     */
    private void generateWall(BlockPos origin) {
        BlockState wall = Blocks.COBBLESTONE.getDefaultState();
        for (int x = 0; x < 7; x++) {
            for (int y = 0; y < 3; y++) {
                steps.add(new BuildStep(origin.add(x, y, 0), wall));
            }
        }
    }

    /**
     * 2x2 감시탑 (높이 6 + 전망대)
     */
    private void generateTower(BlockPos origin) {
        BlockState wall = Blocks.COBBLESTONE.getDefaultState();
        BlockState slab = Blocks.COBBLESTONE_SLAB.getDefaultState();

        // 기둥 4개 (높이 6)
        for (int y = 0; y < 6; y++) {
            steps.add(new BuildStep(origin.add(0, y, 0), wall));
            steps.add(new BuildStep(origin.add(3, y, 0), wall));
            steps.add(new BuildStep(origin.add(0, y, 3), wall));
            steps.add(new BuildStep(origin.add(3, y, 3), wall));
        }
        // 전망대 바닥 (4x4)
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                steps.add(new BuildStep(origin.add(x, 6, z), slab));
            }
        }
        // 난간
        for (int x = 0; x < 4; x++) {
            steps.add(new BuildStep(origin.add(x, 7, 0), wall));
            steps.add(new BuildStep(origin.add(x, 7, 3), wall));
        }
        for (int z = 1; z < 3; z++) {
            steps.add(new BuildStep(origin.add(0, 7, z), wall));
            steps.add(new BuildStep(origin.add(3, 7, z), wall));
        }
    }

    /**
     * 5x5 집 (벽, 문, 창문, 지붕, 횃불)
     * 통나무 프레임 + 판자 벽 + 박공 지붕
     */
    private void generateHouse(BlockPos origin) {
        BlockState wall = Blocks.OAK_PLANKS.getDefaultState();
        BlockState log = Blocks.OAK_LOG.getDefaultState();
        BlockState glass = Blocks.GLASS_PANE.getDefaultState();
        BlockState roof = Blocks.OAK_STAIRS.getDefaultState();
        BlockState roofFlat = Blocks.OAK_SLAB.getDefaultState();

        // 바닥
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                steps.add(new BuildStep(origin.add(x, 0, z), wall));
            }
        }
        // 벽 (높이 3) — 모서리는 통나무 기둥
        for (int y = 1; y <= 3; y++) {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        // 문 (z=0 x=2 높이1~2)
                        if (z == 0 && x == 2 && y <= 2) continue;
                        // 모서리는 통나무 기둥
                        boolean isCorner = (x == 0 || x == 4) && (z == 0 || z == 4);
                        // 창문 (높이2, 양 옆 벽 중앙)
                        if (y == 2 && !isCorner && ((x == 0 && z == 2) || (x == 4 && z == 2) ||
                                       (z == 0 && x == 1) || (z == 0 && x == 3) ||
                                       (z == 4 && x == 2))) {
                            steps.add(new BuildStep(origin.add(x, y, z), glass));
                            continue;
                        }
                        steps.add(new BuildStep(origin.add(x, y, z), isCorner ? log : wall));
                    }
                }
            }
        }
        // 박공 지붕 — 계단 블록으로 양쪽 경사
        // y=4: 양쪽 경사 (x=0~4에 걸침)
        for (int z = 0; z < 5; z++) {
            steps.add(new BuildStep(origin.add(0, 4, z), roof));  // 왼쪽 경사
            steps.add(new BuildStep(origin.add(4, 4, z), roof));  // 오른쪽 경사
            steps.add(new BuildStep(origin.add(1, 4, z), roofFlat));
            steps.add(new BuildStep(origin.add(3, 4, z), roofFlat));
            steps.add(new BuildStep(origin.add(2, 4, z), roofFlat));  // 꼭대기
        }
        // 내부 횃불
        steps.add(new BuildStep(origin.add(1, 2, 1), Blocks.TORCH.getDefaultState()));
        steps.add(new BuildStep(origin.add(3, 2, 3), Blocks.TORCH.getDefaultState()));
    }
}
