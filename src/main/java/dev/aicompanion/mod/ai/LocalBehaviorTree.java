package dev.aicompanion.mod.ai;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.ObservationResult;
import dev.aicompanion.mod.observation.ObserverHub;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.HotState;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillExecutor;
import dev.aicompanion.mod.skill.SkillExecutorV2;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.SkillSource;
import dev.aicompanion.mod.skill.impl.EatSkill;
import dev.aicompanion.mod.skill.impl.EmoteSkill;
import dev.aicompanion.mod.skill.impl.FleeSkill;
import dev.aicompanion.mod.skill.impl.LightAreaSkill;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Local behavior tree for idle, reactive, comfort, curiosity, and cosmetic behaviors.
 * <p>
 * Evaluation groups (in priority order): REACTIVE, COMFORT, CURIOSITY, COSMETIC.
 * Each node has its own cooldown. The tree uses an internal cadence scheduler
 * (not raw worldTick modulo) with companion-specific jitter.
 * <p>
 * By default, NO LLM calls are made for idle behaviors.
 * Feature flag {@code enableExperimentalIdleLlm} reserved for future use.
 */
public final class LocalBehaviorTree {

    // ── BehaviorNode ────────────────────────────────────────────────────────

    /**
     * A single evaluatable behavior within the tree.
     */
    public interface BehaviorNode {
        /** Unique identifier for this behavior. */
        String id();

        /** Which group this behavior belongs to. */
        BehaviorGroup group();

        /** Arbiter priority when creating a skill from this node. */
        ControlArbiter.Priority priority();

        /**
         * Returns true if the behavior should activate given current state.
         * Must be cheap (no LLM, no heavy world scan).
         */
        boolean shouldActivate(
            CompanionEntity companion,
            HotState state,
            RuntimeBlackboard bb,
            ObserverHub observers
        );

        /** Creates the skill to execute when this behavior activates. */
        Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb);

        /** Cooldown in ticks between activations of this behavior. */
        long cooldownTicks();

        /** If true, this behavior is suppressed when a player-initiated task is active. */
        boolean suppressIfPlayerTaskActive();
    }

    // ── BehaviorGroup ───────────────────────────────────────────────────────

    public enum BehaviorGroup {
        REACTIVE,
        COMFORT,
        CURIOSITY,
        COSMETIC
    }

    private static final List<BehaviorGroup> EVALUATION_ORDER = List.of(
        BehaviorGroup.REACTIVE,
        BehaviorGroup.COMFORT,
        BehaviorGroup.CURIOSITY,
        BehaviorGroup.COSMETIC
    );

    // ── State ───────────────────────────────────────────────────────────────

    private final Map<BehaviorGroup, List<BehaviorNode>> nodesByGroup = new HashMap<>();
    private final Map<String, Long> lastRunTick = new HashMap<>();
    private long nextEvaluationTick = 0L;
    private static final int BASE_CADENCE_TICKS = 10;

    // ── Construction ────────────────────────────────────────────────────────

    public LocalBehaviorTree() {
        registerDefaults();
    }

    /**
     * Registers all default behavior nodes.
     */
    private void registerDefaults() {
        // REACTIVE
        register(new EatWhenHungry());
        register(new FleeFromDanger());

        // COMFORT
        register(new StepAside());
        register(new LookAtOwner());
        register(new WanderHomeRadius());
        register(new SitNearCampfire());
        register(new ShelterFromRain());

        // CURIOSITY
        register(new InspectInterestingBlock());
        register(new AdmireAnimal());
        register(new LightNearbyDarkSpot());

        // COSMETIC
        register(new MorningGreet());
        // CelebrateSuccess disabled: LLM already generates natural speech per plan.
        // Hardcoded "성공!/해냈다!/야호~!" overwrites LLM speech and feels robotic.
        // register(new CelebrateSuccess());
        register(new NodEmote());
        register(new ShakeHeadEmote());
        register(new WaveEmote());
    }

    // ── Registration ────────────────────────────────────────────────────────

    /**
     * Registers a behavior node in the tree.
     */
    public void register(BehaviorNode node) {
        nodesByGroup.computeIfAbsent(node.group(), k -> new ArrayList<>()).add(node);
    }

    // ── Tick (SkillExecutor variant — current runtime) ──────────────────────

    /**
     * Evaluates behaviors if the internal cadence timer has fired.
     * Groups are evaluated in priority order (REACTIVE first).
     * The first successfully started behavior ends evaluation for this tick.
     *
     * @param companion  the companion entity
     * @param state      current hot state snapshot
     * @param bb         runtime blackboard
     * @param observers  observer hub for environmental data
     * @param executor   the V1 skill executor
     */
    public void tickIfDue(
            CompanionEntity companion,
            HotState state,
            RuntimeBlackboard bb,
            ObserverHub observers,
            SkillExecutor executor) {

        long worldTick = companion.getWorld().getTime();
        if (worldTick < nextEvaluationTick) {
            return;
        }
        // Suppressed after player stop command (cooldown period)
        if (bb.isBehaviorTreeSuppressed(worldTick)) {
            return;
        }
        nextEvaluationTick = worldTick + BASE_CADENCE_TICKS + deterministicJitter(companion.getUuid());

        for (BehaviorGroup group : EVALUATION_ORDER) {
            List<BehaviorNode> nodes = nodesByGroup.get(group);
            if (nodes == null || nodes.isEmpty()) {
                continue;
            }

            for (BehaviorNode node : nodes) {
                if (isOnCooldown(node, worldTick)) {
                    continue;
                }
                if (node.suppressIfPlayerTaskActive() && !executor.isIdle()) {
                    continue;
                }
                if (!node.shouldActivate(companion, state, bb, observers)) {
                    continue;
                }

                Skill skill = node.createSkill(companion, bb);
                if (skill == null) {
                    continue;
                }

                executor.setSkill(skill);
                lastRunTick.put(node.id(), worldTick);
                AiCompanionMod.LOGGER.debug("[BehaviorTree] Activated: {}", node.id());
                return; // Only one behavior per evaluation cycle
            }
        }
    }

    // ── Tick (SkillExecutorV2 variant — canonical runtime) ─────────────────

    /**
     * V2 overload: evaluates behaviors using SkillExecutorV2 for lane-aware execution.
     * Called from CompanionBrainV2.tickServer().
     */
    public void tickIfDue(
            CompanionEntity companion,
            HotState state,
            RuntimeBlackboard bb,
            ObserverHub observers,
            SkillExecutorV2 executor) {

        long worldTick = companion.getWorld().getTime();
        if (worldTick < nextEvaluationTick) {
            return;
        }
        // Suppressed after player stop command (cooldown period)
        if (bb.isBehaviorTreeSuppressed(worldTick)) {
            return;
        }
        nextEvaluationTick = worldTick + BASE_CADENCE_TICKS + deterministicJitter(companion.getUuid());

        for (BehaviorGroup group : EVALUATION_ORDER) {
            List<BehaviorNode> nodes = nodesByGroup.get(group);
            if (nodes == null || nodes.isEmpty()) {
                continue;
            }

            for (BehaviorNode node : nodes) {
                if (isOnCooldown(node, worldTick)) {
                    continue;
                }
                if (node.suppressIfPlayerTaskActive() && executor.hasPlayerOwnedTask()) {
                    continue;
                }
                if (!node.shouldActivate(companion, state, bb, observers)) {
                    continue;
                }

                Skill skill = node.createSkill(companion, bb);
                if (skill == null) {
                    continue;
                }

                SkillContext ctx = new SkillContext(
                    -1L,
                    0L,
                    SkillSource.IDLE,
                    ControlArbiter.Priority.IDLE.rank(),
                    new JsonObject(),
                    companion.getOwnerPlayer() != null ? companion.getOwnerPlayer().getUuid() : null,
                    null,
                    null,
                    null,
                    null,
                    0,
                    null,
                    Map.of("behaviorId", node.id())
                );

                SkillExecutorV2.StartDecision decision = executor.enqueueOrStart(
                    companion, skill, ctx, node.priority());

                if (decision.started()) {
                    lastRunTick.put(node.id(), worldTick);
                    AiCompanionMod.LOGGER.debug("[BehaviorTree-V2] Activated: {}", node.id());
                    return; // Only one behavior per evaluation cycle
                }
            }
        }
    }

    // ── Internal ────────────────────────────────────────────────────────────

    private boolean isOnCooldown(BehaviorNode node, long worldTick) {
        Long lastRun = lastRunTick.get(node.id());
        if (lastRun == null) {
            return false;
        }
        return (worldTick - lastRun) < node.cooldownTicks();
    }

    private static int deterministicJitter(UUID uuid) {
        return Math.abs(uuid.hashCode() % 5);
    }

    // ═════════════════════════════════════════════════════════════════════════
    // REACTIVE Behaviors
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Eats food when hunger drops below threshold (hunger < 8).
     */
    static final class EatWhenHungry implements BehaviorNode {
        @Override public String id() { return "eat_when_hungry"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.REACTIVE; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.REACTIVE; }
        @Override public long cooldownTicks() { return 200; }
        @Override public boolean suppressIfPlayerTaskActive() { return false; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            return state.hunger() < 8 && state.foodCount() > 0;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new EatSkill();
        }
    }

    /**
     * Flees when a hostile entity is within 4 blocks (from observer data).
     */
    static final class FleeFromDanger implements BehaviorNode {
        private static final double DANGER_DISTANCE_SQ = 16.0; // 4 blocks squared

        @Override public String id() { return "flee_from_danger"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.REACTIVE; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.SAFETY; }
        @Override public long cooldownTicks() { return 40; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            List<ObservationResult> threats = observers.getTopThreats(3);
            if (threats.isEmpty()) return false;
            BlockPos cPos = companion.getBlockPos();
            for (ObservationResult threat : threats) {
                if (threat.location() != null && cPos.getSquaredDistance(threat.location()) <= DANGER_DISTANCE_SQ) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new FleeSkill();
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // COMFORT Behaviors
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Steps aside when blocking a doorway.
     */
    static final class StepAside implements BehaviorNode {
        @Override public String id() { return "step_aside"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 100; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!(companion.getWorld() instanceof ServerWorld sw)) return false;
            BlockPos pos = companion.getBlockPos();
            for (BlockPos check : new BlockPos[]{pos, pos.north(), pos.south(), pos.east(), pos.west()}) {
                if (sw.getBlockState(check).getBlock() instanceof DoorBlock) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            BlockPos target = companion.getBlockPos().offset(companion.getHorizontalFacing(), 2);
            return new InlineGotoSkill("step_aside", target, 60);
        }
    }

    /**
     * Looks at the owner when idle and nearby (within 10 blocks).
     */
    static final class LookAtOwner implements BehaviorNode {
        @Override public String id() { return "look_at_owner"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 200; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            return companion.squaredDistanceTo(owner) < 100.0 && "".equals(state.currentSkill());
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new LookAtOwnerSkill();
        }
    }

    /**
     * Wanders within home radius after being idle for 30+ seconds.
     */
    static final class WanderHomeRadius implements BehaviorNode {
        private static final long IDLE_THRESHOLD_TICKS = 600;

        @Override public String id() { return "wander_home_radius"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 400; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            long idleTick = bb.lastIdleTransitionTick();
            if (idleTick < 0) return false;
            return (companion.getWorld().getTime() - idleTick) >= IDLE_THRESHOLD_TICKS;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            BlockPos current = companion.getBlockPos();
            BlockPos target = current.add(rng.nextInt(-8, 9), 0, rng.nextInt(-8, 9));
            return new InlineGotoSkill("wander_home", target, 200);
        }
    }

    /**
     * Sits near a campfire at night.
     */
    static final class SitNearCampfire implements BehaviorNode {
        @Override public String id() { return "sit_near_campfire"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 1200; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"night".equals(state.dayPhase())) return false;
            if (!"".equals(state.currentSkill())) return false;
            return findNearbyCampfire(companion) != null;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            BlockPos campfire = findNearbyCampfire(companion);
            if (campfire == null) return null;
            BlockPos seat = campfire.offset(companion.getHorizontalFacing().getOpposite(), 1);
            return new InlineGotoSkill("sit_campfire", seat, 100);
        }

        private static BlockPos findNearbyCampfire(CompanionEntity companion) {
            if (!(companion.getWorld() instanceof ServerWorld sw)) return null;
            BlockPos center = companion.getBlockPos();
            for (BlockPos pos : BlockPos.iterateOutwards(center, 8, 3, 8)) {
                if (sw.getBlockState(pos).getBlock() instanceof CampfireBlock) {
                    return pos.toImmutable();
                }
            }
            return null;
        }
    }

    /**
     * Seeks shelter from rain when exposed.
     */
    static final class ShelterFromRain implements BehaviorNode {
        @Override public String id() { return "shelter_from_rain"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 600; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"rain".equals(state.weather()) && !"thunder".equals(state.weather())) return false;
            if (!(companion.getWorld() instanceof ServerWorld sw)) return false;
            return sw.isSkyVisible(companion.getBlockPos());
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            BlockPos shelter = findShelter(companion);
            if (shelter == null) return null;
            return new InlineGotoSkill("shelter_rain", shelter, 200);
        }

        private static BlockPos findShelter(CompanionEntity companion) {
            if (!(companion.getWorld() instanceof ServerWorld sw)) return null;
            BlockPos center = companion.getBlockPos();
            for (BlockPos pos : BlockPos.iterateOutwards(center, 12, 3, 12)) {
                if (!sw.isSkyVisible(pos)
                    && !sw.getBlockState(pos).blocksMovement()
                    && sw.getBlockState(pos.down()).isSolidBlock(sw, pos.down())) {
                    return pos.toImmutable();
                }
            }
            return null;
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // CURIOSITY Behaviors
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Inspects an interesting (high-value) block nearby.
     */
    static final class InspectInterestingBlock implements BehaviorNode {
        @Override public String id() { return "inspect_interesting_block"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.CURIOSITY; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 800; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            List<ObservationResult> resources = observers.getTopResources(3);
            for (ObservationResult r : resources) {
                if ("ore".equals(r.type()) && r.priority() >= 60) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new EmoteSkill("curious");
        }
    }

    /**
     * Admires a baby animal nearby.
     */
    static final class AdmireAnimal implements BehaviorNode {
        @Override public String id() { return "admire_animal"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.CURIOSITY; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 600; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            var bundle = observers.getBundle("animal");
            if (bundle == null) return false;
            for (ObservationResult r : bundle.results()) {
                if ("baby_animal".equals(r.type())) return true;
            }
            return false;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            if (!(companion.getWorld() instanceof ServerWorld sw)) {
                return new EmoteSkill("admire");
            }
            BlockPos center = companion.getBlockPos();
            Box box = new Box(
                center.getX() - 12, center.getY() - 4, center.getZ() - 12,
                center.getX() + 12, center.getY() + 4, center.getZ() + 12
            );
            List<AnimalEntity> babies = sw.getEntitiesByClass(
                AnimalEntity.class, box, e -> e.isAlive() && e.isBaby()
            );
            if (!babies.isEmpty()) {
                return new LookAtEntitySkill(babies.get(0));
            }
            return new EmoteSkill("admire");
        }
    }

    /**
     * Places torches in dark areas when the companion has torches.
     */
    static final class LightNearbyDarkSpot implements BehaviorNode {
        @Override public String id() { return "light_nearby_dark_spot"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.CURIOSITY; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 400; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            var bundle = observers.getBundle("light");
            if (bundle == null || bundle.results().isEmpty()) return false;
            return state.inventorySummary().contains("torch");
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new LightAreaSkill();
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // COSMETIC Behaviors
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Greets the owner in the morning.
     */
    static final class MorningGreet implements BehaviorNode {
        @Override public String id() { return "morning_greet"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 24000; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"morning".equals(state.dayPhase())) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            return owner != null && companion.squaredDistanceTo(owner) < 225.0;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new SpeechSkill("morning.greet", companion);
        }
    }

    /**
     * Celebrates when a skill just succeeded.
     */
    static final class CelebrateSuccess implements BehaviorNode {
        @Override public String id() { return "celebrate_success"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 200; }
        @Override public boolean suppressIfPlayerTaskActive() { return false; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            long successTick = bb.lastSkillSuccessTick();
            if (successTick < 0) return false;
            return (companion.getWorld().getTime() - successTick) <= 20;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new SpeechSkill("celebrate.success", companion);
        }
    }

    /**
     * Nod emote when owner is looking at the companion.
     */
    static final class NodEmote implements BehaviorNode {
        @Override public String id() { return "nod"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 400; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            if (companion.squaredDistanceTo(owner) > 36.0) return false;
            Vec3d ownerLook = owner.getRotationVector();
            Vec3d toCompanion = companion.getPos().subtract(owner.getPos()).normalize();
            return ownerLook.dotProduct(toCompanion) > 0.9;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new EmoteSkill("nod");
        }
    }

    /**
     * Shake head emote after a recent skill failure.
     */
    static final class ShakeHeadEmote implements BehaviorNode {
        @Override public String id() { return "shake_head"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 400; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            String failureCode = state.lastFailureCode();
            if ("NONE".equals(failureCode) || failureCode == null) return false;
            long successTick = bb.lastSkillSuccessTick();
            return successTick < 0 || (companion.getWorld().getTime() - successTick) > 100;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new EmoteSkill("shake_head");
        }
    }

    /**
     * Wave emote when owner is at medium distance.
     */
    static final class WaveEmote implements BehaviorNode {
        @Override public String id() { return "wave"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 1200; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            double dist = companion.squaredDistanceTo(owner);
            return dist >= 64.0 && dist <= 225.0 && "".equals(state.currentSkill());
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new EmoteSkill("wave");
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Inline Skills for Behavior Tree Use
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Simple goto skill for behavior tree use (step aside, wander, sit near campfire, etc.).
     */
    static final class InlineGotoSkill implements Skill {
        private final String skillName;
        private final BlockPos target;
        private final int timeoutTicks;
        private int tickCount;
        private boolean started;

        InlineGotoSkill(String skillName, BlockPos target, int timeoutTicks) {
            this.skillName = skillName;
            this.target = target;
            this.timeoutTicks = timeoutTicks;
        }

        @Override public String name() { return skillName; }

        @Override
        public SkillResult tick(CompanionEntity companion) {
            tickCount++;
            if (tickCount > timeoutTicks) {
                return SkillResult.success("timeout_reached");
            }

            if (!started) {
                companion.getNavigation().startMovingTo(
                    target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.8);
                started = true;
                return SkillResult.running("moving to target");
            }

            double distSq = companion.squaredDistanceTo(
                target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            if (distSq < 4.0) {
                companion.getNavigation().stop();
                return SkillResult.success("arrived");
            }

            if (companion.getNavigation().isIdle()) {
                return SkillResult.success("navigation_complete");
            }

            return SkillResult.running("moving");
        }

        @Override
        public void cancel() {
            tickCount = 0;
            started = false;
        }
    }

    /**
     * Looks at the owner for a brief duration.
     */
    static final class LookAtOwnerSkill implements Skill {
        private int tickCount;
        private static final int DURATION = 60;

        @Override public String name() { return "look_at_owner"; }

        @Override
        public SkillResult tick(CompanionEntity companion) {
            tickCount++;
            if (tickCount > DURATION) {
                return SkillResult.success("looked at owner");
            }
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return SkillResult.success("owner_gone");
            companion.getLookControl().lookAt(owner, 30.0F, 30.0F);
            return SkillResult.running("looking at owner");
        }

        @Override public void cancel() { tickCount = 0; }
    }

    /**
     * Looks at a specific entity for a brief duration (for AdmireAnimal).
     */
    static final class LookAtEntitySkill implements Skill {
        private final Entity targetEntity;
        private int tickCount;
        private static final int DURATION = 80;

        LookAtEntitySkill(Entity target) {
            this.targetEntity = target;
        }

        @Override public String name() { return "look_at_entity"; }

        @Override
        public SkillResult tick(CompanionEntity companion) {
            tickCount++;
            if (tickCount > DURATION) return SkillResult.success("admired entity");
            if (targetEntity == null || !targetEntity.isAlive()) return SkillResult.success("target_gone");
            companion.getLookControl().lookAt(targetEntity, 30.0F, 30.0F);
            return SkillResult.running("admiring");
        }

        @Override public void cancel() { tickCount = 0; }
    }

    /**
     * Sends a template speech from the speech template pool and completes.
     * Used for MorningGreet, CelebrateSuccess, etc.
     */
    static final class SpeechSkill implements Skill {
        private static final Map<String, List<String>> SPEECH_POOL = Map.ofEntries(
            Map.entry("morning.greet", List.of("좋은 아침!", "잘 잤어?", "오늘도 화이팅!")),
            Map.entry("celebrate.success", List.of("해냈다!", "성공!", "야호~!"))
        );

        private final String speechKey;
        private final CompanionEntity speakerRef;
        private int tickCount;
        private boolean delivered;

        SpeechSkill(String speechKey, CompanionEntity companion) {
            this.speechKey = speechKey;
            this.speakerRef = companion;
        }

        @Override public String name() { return "speech_" + speechKey; }

        @Override
        public SkillResult tick(CompanionEntity companion) {
            tickCount++;
            if (!delivered) {
                List<String> variants = SPEECH_POOL.get(speechKey);
                String text;
                if (variants != null && !variants.isEmpty()) {
                    text = variants.get(ThreadLocalRandom.current().nextInt(variants.size()));
                } else {
                    text = speechKey;
                }
                ServerPlayerEntity owner = companion.getOwnerPlayer();
                if (owner != null) {
                    owner.sendMessage(Text.literal(
                        "<" + companion.getDisplayName().getString() + "> " + text), false);
                }
                delivered = true;
            }
            if (tickCount > 20) return SkillResult.success("speech_delivered");
            return SkillResult.running("speaking");
        }

        @Override
        public void cancel() {
            tickCount = 0;
            delivered = false;
        }
    }
}
