package dev.aicompanion.mod.ai;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillExecutor;
import dev.aicompanion.mod.skill.impl.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 자율 행동 컨트롤러.
 * 컴패니언이 idle 상태일 때 로컬 LLM(ollama)에 상황을 보내서 스킬을 결정.
 * 플레이어 명령과 충돌하지 않음.
 */
public final class AutonomousBehaviorController {
    private static final Gson GSON = new Gson();

    // 트리거 체크 간격 (틱)
    private static final int DANGER_CHECK_INTERVAL = 10;
    private static final int HEALTH_CHECK_INTERVAL = 10;
    private static final int HUNGER_CHECK_INTERVAL = 200;
    private static final int NIGHT_CHECK_INTERVAL = 600;
    private static final int IDLE_CHECK_INTERVAL = 600;

    // 트리거 임계값
    private static final int HOSTILE_RANGE = 8;
    private static final float LOW_HEALTH_THRESHOLD = 0.3f;
    private static final int LOW_FOOD_THRESHOLD = 6;
    private static final long NIGHT_START = 12542L;

    // 플레이어 명령 보호 시간
    private static final int PLAYER_COMMAND_GRACE_TICKS = 200;

    private final LocalLlmClient llmClient = new LocalLlmClient();
    private long lastCheckTick;
    private long idleStartTick = -1;
    private long lastPlayerCommandTick = -1;
    private CompletableFuture<JsonObject> pendingDecision;

    /**
     * 플레이어가 명령을 내렸을 때 호출. 자율행동을 잠시 중단.
     */
    public void notifyPlayerCommand(long worldTick) {
        this.lastPlayerCommandTick = worldTick;
        this.idleStartTick = -1;
    }

    /**
     * 매 틱 CompanionBrain에서 호출.
     * @param companion 컴패니언 엔티티
     * @param skillExecutor 스킬 실행기
     */
    public void tick(CompanionEntity companion, SkillExecutor skillExecutor) {
        long worldTick = companion.getWorld().getTime();

        // 비동기 결과 수거
        if (this.pendingDecision != null && this.pendingDecision.isDone()) {
            try {
                JsonObject result = this.pendingDecision.join();
                if (result != null && skillExecutor.isIdle()) {
                    applyDecision(result, companion, skillExecutor);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[AUTONOMY] Decision processing failed: {}", e.getMessage());
            }
            this.pendingDecision = null;
        }

        // 이미 요청 중이면 스킵
        if (this.llmClient.isInFlight()) {
            return;
        }

        // 스킬 실행 중이면 idle 추적 리셋
        if (!skillExecutor.isIdle()) {
            this.idleStartTick = -1;
            return;
        }

        // 플레이어 명령 보호 기간
        if (this.lastPlayerCommandTick > 0
            && (worldTick - this.lastPlayerCommandTick) < PLAYER_COMMAND_GRACE_TICKS) {
            return;
        }

        // idle 시작 추적
        if (this.idleStartTick < 0) {
            this.idleStartTick = worldTick;
        }

        // 트리거 체크
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null) {
            return;
        }

        AutonomousTrigger trigger = evaluateTriggers(companion, snapshot, worldTick);
        if (trigger == null) {
            return;
        }

        // 주기 체크 (DANGER/HEALTH_LOW는 즉시, 나머지는 간격 지켜야 함)
        if (!trigger.isImmediate()) {
            long interval = getCheckInterval(trigger);
            if (worldTick - this.lastCheckTick < interval) {
                return;
            }
        }

        this.lastCheckTick = worldTick;

        // 상황 JSON 빌드 & 로컬 LLM에 비동기 요청
        String situationJson = buildSituationJson(companion, snapshot, trigger);
        AiCompanionMod.LOGGER.info("[AUTONOMY] Trigger={}, requesting skill decision", trigger.name());
        this.pendingDecision = this.llmClient.requestSkillDecision(situationJson);
    }

    private AutonomousTrigger evaluateTriggers(CompanionEntity companion, CompanionPerceptionSnapshot snapshot, long worldTick) {
        if (snapshot == null) {
            return null;
        }
        // 1. DANGER: hostile within 8 blocks → 즉시
        if (snapshot.nearbyHostileCount() > 0) {
            return AutonomousTrigger.DANGER;
        }

        // 2. HEALTH_LOW: health < 30% → 즉시
        float healthRatio = companion.getHealth() / companion.getMaxHealth();
        if (healthRatio < LOW_HEALTH_THRESHOLD) {
            return AutonomousTrigger.HEALTH_LOW;
        }

        // 3. HUNGER: food level < 6
        if (snapshot.companionFoodLevel() < LOW_FOOD_THRESHOLD) {
            return AutonomousTrigger.HUNGER;
        }

        // 4. NIGHT: 밤이고 shelter 없음
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            long timeOfDay = serverWorld.getTimeOfDay() % 24000L;
            if (timeOfDay > NIGHT_START && !hasShelterNearby(companion)) {
                return AutonomousTrigger.NIGHT;
            }
        }

        // 5. IDLE: 600틱 이상 idle
        if (this.idleStartTick > 0 && (worldTick - this.idleStartTick) >= IDLE_CHECK_INTERVAL) {
            return AutonomousTrigger.IDLE;
        }

        return null;
    }

    private long getCheckInterval(AutonomousTrigger trigger) {
        return switch (trigger) {
            case DANGER, HEALTH_LOW -> 0; // 즉시
            case HUNGER -> HUNGER_CHECK_INTERVAL;
            case NIGHT -> NIGHT_CHECK_INTERVAL;
            case IDLE -> IDLE_CHECK_INTERVAL;
        };
    }

    private boolean hasShelterNearby(CompanionEntity companion) {
        BlockPos pos = companion.getBlockPos();
        // 머리 위에 블록이 있으면 shelter로 간주
        for (int dy = 1; dy <= 3; dy++) {
            if (!companion.getWorld().getBlockState(pos.up(dy)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private String buildSituationJson(CompanionEntity companion, CompanionPerceptionSnapshot snapshot, AutonomousTrigger trigger) {
        if (snapshot == null || trigger == null) {
            return "{}";
        }
        JsonObject state = new JsonObject();
        state.addProperty("trigger", trigger.name().toLowerCase());

        BlockPos pos = companion.getBlockPos();
        state.addProperty("pos", pos.getX() + "," + pos.getY() + "," + pos.getZ());
        state.addProperty("health", (int) companion.getHealth() + "/" + (int) companion.getMaxHealth());
        state.addProperty("food_level", snapshot.companionFoodLevel());
        state.addProperty("hostile_count", snapshot.nearbyHostileCount());
        state.addProperty("weather", snapshot.weather());
        state.addProperty("is_night", snapshot.isNight());

        // 주변 hostile 엔티티 상세 (전투 결정용)
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            List<String> hostiles = new ArrayList<>();
            Box box = companion.getBoundingBox().expand(HOSTILE_RANGE);
            for (LivingEntity entity : serverWorld.getEntitiesByClass(
                    LivingEntity.class, box, e -> e.isAlive() && e instanceof HostileEntity)) {
                String id = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
                int dist = (int) companion.distanceTo(entity);
                hostiles.add(id + "(d=" + dist + ",hp=" + (int) entity.getHealth() + ")");
                if (hostiles.size() >= 5) break;
            }
            if (!hostiles.isEmpty()) {
                state.addProperty("hostiles", String.join(",", hostiles));
            }

            long timeOfDay = serverWorld.getTimeOfDay() % 24000;
            state.addProperty("time", timeOfDay < 12000 ? "day" : "night");
        }

        // 인벤토리 간단 요약
        try {
            var inv = companion.getInventoryController();
            if (inv != null) {
                var counts = inv.snapshotStoredItemCounts();
                int foodCount = 0;
                List<String> items = new ArrayList<>();
                for (var entry : counts.entrySet()) {
                    items.add(entry.getKey() + ":" + entry.getValue());
                    String key = entry.getKey().toLowerCase();
                    if (key.contains("cooked") || key.contains("bread") || key.contains("apple")
                        || key.contains("carrot") || key.contains("potato") || key.contains("stew")
                        || key.contains("melon") || key.contains("cookie") || key.contains("pie")) {
                        foodCount += entry.getValue();
                    }
                    if (items.size() >= 10) break;
                }
                if (!items.isEmpty()) {
                    state.addProperty("inventory", String.join(",", items));
                }
                state.addProperty("food_count", foodCount);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousBehaviorController] Swallowed exception", ignored);
        }

        return GSON.toJson(state);
    }

    private void applyDecision(JsonObject decision, CompanionEntity companion, SkillExecutor skillExecutor) {
        String skillName = decision.has("skill") ? decision.get("skill").getAsString() : "";
        JsonObject args = decision.has("args") && decision.get("args").isJsonObject()
            ? decision.getAsJsonObject("args") : new JsonObject();

        if (skillName.isBlank()) {
            return;
        }

        Skill skill = createSkill(skillName, args, companion);
        if (skill != null) {
            skillExecutor.setSkill(skill);
            AiCompanionMod.LOGGER.info("[AUTONOMY] Executing: {} args={}", skillName, args);
            this.idleStartTick = -1;
        }
    }

    private Skill createSkill(String skillName, JsonObject args, CompanionEntity companion) {
        return switch (skillName) {
            case "follow" -> new FollowSkill();
            case "stay" -> new StaySkill();
            case "flee" -> new FleeSkill();
            case "eat" -> new EatSkill();
            case "defend" -> new DefendSkill();
            case "attack" -> {
                String target = args.has("target") ? args.get("target").getAsString() : "hostile";
                yield new AttackSkill(target);
            }
            case "explore" -> new ExploreSkill(companion,
                args.has("direction") ? args.get("direction").getAsString() : "");
            case "pickup_items" -> new PickupItemsSkill();
            case "harvest_crops" -> new HarvestCropsSkill();
            case "light_area" -> new LightAreaSkill();
            case "equip_best_weapon" -> new EquipBestWeaponSkill();
            case "scan_area" -> new ScanAreaSkill(args.has("radius") ? args.get("radius").getAsInt() : 16);
            case "sleep" -> new SleepSkill();
            case "patrol" -> {
                int radius = args.has("radius") ? args.get("radius").getAsInt() : 16;
                yield new PatrolSkill(companion.getBlockPos(), radius);
            }
            case "guard_area" -> {
                int radius = args.has("radius") ? args.get("radius").getAsInt() : 8;
                yield new GuardAreaSkill(companion.getBlockPos(), radius);
            }
            case "mine_block" -> {
                String block = args.has("block") ? args.get("block").getAsString() : "oak_log";
                int count = args.has("count") ? args.get("count").getAsInt() : 8;
                yield new MineBlockSkill(block, count);
            }
            case "craft" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 1;
                yield new CraftSkill(item, count);
            }
            case "cook" -> {
                String food = args.has("food") ? args.get("food").getAsString() : "";
                yield new CookSkill(food);
            }
            case "sort_inventory" -> new SortInventorySkill();
            case "build_structure" -> {
                String type = args.has("type") ? args.get("type").getAsString() : "shelter";
                BlockPos origin = new BlockPos(
                    companion.getBlockPos().getX() + 2,
                    companion.getBlockPos().getY(),
                    companion.getBlockPos().getZ() + 2
                );
                yield new BuildStructureSkill(type, origin);
            }
            default -> {
                AiCompanionMod.LOGGER.debug("[AUTONOMY] Unknown skill: {}", skillName);
                yield null;
            }
        };
    }

    public LocalLlmClient getLlmClient() {
        return this.llmClient;
    }

    /**
     * 자율행동 트리거 종류.
     */
    enum AutonomousTrigger {
        DANGER(true),
        HEALTH_LOW(true),
        HUNGER(false),
        NIGHT(false),
        IDLE(false);

        private final boolean immediate;

        AutonomousTrigger(boolean immediate) {
            this.immediate = immediate;
        }

        public boolean isImmediate() {
            return this.immediate;
        }
    }
}
