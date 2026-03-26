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
import dev.aicompanion.mod.dialogue.BanterSystem;
import dev.aicompanion.mod.dialogue.DialogueGeneratorV2;
import dev.aicompanion.mod.dialogue.ProactiveDialogueTrigger;
import dev.aicompanion.mod.dialogue.ResponseLengthAdapter;
import dev.aicompanion.mod.skill.impl.EatSkill;
import dev.aicompanion.mod.skill.impl.EmoteSkill;
import dev.aicompanion.mod.skill.impl.EquipBestWeaponSkill;
import dev.aicompanion.mod.skill.impl.ExploreSkill;
import dev.aicompanion.mod.skill.impl.FleeSkill;
import dev.aicompanion.mod.skill.impl.LightAreaSkill;
import dev.aicompanion.mod.skill.impl.PickupItemsSkill;
import dev.aicompanion.mod.skill.impl.SleepSkill;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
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
        register(new EatWhenLowHealth());
        register(new FleeFromDanger());
        register(new EquipWeaponOnThreat());
        register(new PickupNearbyItems());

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
        register(new CuriousInvestigation());

        // COMFORT (night shelter)
        register(new NightShelter());

        // COMFORT — proximity etiquette
        register(new KeepPersonalSpace());
        register(new IdlePositioning());
        register(new StayOutOfBuildWay());

        // COSMETIC
        register(new MorningGreet());
        register(new DuskSunsetReaction());
        // CelebrateSuccess disabled: LLM already generates natural speech per plan.
        // Hardcoded "성공!/해냈다!/야호~!" overwrites LLM speech and feels robotic.
        // register(new CelebrateSuccess());
        register(new NodEmote());
        register(new ShakeHeadEmote());
        register(new WaveEmote());
        register(new ProactiveSpeech());
        register(new IdleBanter());

        // COSMETIC — initiative suggestions
        register(new SuggestFoodForPlayer());
        register(new SuggestActivityWhenIdle());

        // COSMETIC — context-aware idle social behavior
        register(new LookAtPlayerTarget());
        register(new CuriousGlanceAround());
        register(new ReactToPlayerAction());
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
     * Eats food when health drops below 50% and food is available.
     * Higher priority than hunger-based eating — survival mechanism.
     */
    static final class EatWhenLowHealth implements BehaviorNode {
        @Override public String id() { return "eat_when_low_health"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.REACTIVE; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.REACTIVE; }
        @Override public long cooldownTicks() { return 100; }
        @Override public boolean suppressIfPlayerTaskActive() { return false; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            // Trigger when health is below 50% and companion has food
            return state.health() < (state.maxHealth() / 2) && state.foodCount() > 0;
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
        private static final double DANGER_DISTANCE_SQ_CAUTIOUS = 64.0; // 8 blocks when cautious (night)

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
            // At night (cautious mode), flee from threats at greater distance
            double threshold = "cautious".equals(bb.dayBehaviorMode())
                ? DANGER_DISTANCE_SQ_CAUTIOUS : DANGER_DISTANCE_SQ;
            BlockPos cPos = companion.getBlockPos();
            for (ObservationResult threat : threats) {
                if (threat.location() != null && cPos.getSquaredDistance(threat.location()) <= threshold) {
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

    /**
     * Equips best weapon when a hostile entity is detected within 8 blocks.
     * Inspired by ObservationToSkillConverter's combat pattern detection.
     */
    static final class EquipWeaponOnThreat implements BehaviorNode {
        private static final double THREAT_DISTANCE_SQ = 64.0; // 8 blocks squared

        @Override public String id() { return "equip_weapon_on_threat"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.REACTIVE; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.REACTIVE; }
        @Override public long cooldownTicks() { return 100; }
        @Override public boolean suppressIfPlayerTaskActive() { return false; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (state.nearbyHostileCount() <= 0) return false;
            // Only equip if not already in a combat-related skill
            String current = state.currentSkill();
            if (current != null && (current.contains("defend") || current.contains("flee")
                || current.contains("equip"))) {
                return false;
            }
            // Check if a hostile is actually close enough to warrant weapon equip
            if (!(companion.getWorld() instanceof ServerWorld sw)) return false;
            BlockPos cPos = companion.getBlockPos();
            Box box = new Box(cPos).expand(8);
            return !sw.getEntitiesByClass(HostileEntity.class, box, Entity::isAlive).isEmpty();
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new EquipBestWeaponSkill();
        }
    }

    /**
     * Picks up nearby items when idle and items are within 5 blocks.
     * Inspired by ObservationToSkillConverter's observation of dropped items.
     */
    static final class PickupNearbyItems implements BehaviorNode {
        private static final double PICKUP_RANGE_SQ = 25.0; // 5 blocks squared

        @Override public String id() { return "pickup_nearby_items"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.REACTIVE; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 100; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            // Only pickup when idle
            if (state.currentSkill() != null && !state.currentSkill().isEmpty()) return false;
            // Don't pickup if inventory is almost full
            if (state.freeSlots() <= 1) return false;
            // Check for nearby items
            if (!(companion.getWorld() instanceof ServerWorld sw)) return false;
            BlockPos cPos = companion.getBlockPos();
            Box box = new Box(cPos).expand(5);
            List<ItemEntity> items = sw.getEntitiesByClass(
                ItemEntity.class, box,
                item -> item.isAlive() && !item.getStack().isEmpty()
            );
            return items.size() >= 2; // At least 2 items to be worth picking up
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new PickupItemsSkill();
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

    /**
     * CuriosityDriver-driven investigation. Sends the companion to explore
     * the direction suggested by CuriosityDriver when idle and curiosity
     * level is high enough.
     */
    static final class CuriousInvestigation implements BehaviorNode {
        @Override public String id() { return "curious_investigation"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.CURIOSITY; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 400; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            try {
                var curiosity = companion.getCompanionBrain().getCuriosityDriver();
                if (curiosity == null) return false;
                // Only activate when curiosity level is reasonably high
                if (curiosity.curiosityLevel() < 4) return false;
                return curiosity.suggestedExplorationTarget().isPresent();
            } catch (Exception e) {
                return false;
            }
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            try {
                var curiosity = companion.getCompanionBrain().getCuriosityDriver();
                if (curiosity == null) return null;
                var target = curiosity.suggestedExplorationTarget();
                if (target.isEmpty()) return null;
                return new ExploreSkill(target.get());
            } catch (Exception e) {
                return null;
            }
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
     * Reacts at sunset (dusk phase) with a comment about the approaching night.
     * Complements MorningGreet — together they provide day/night cycle awareness.
     */
    static final class DuskSunsetReaction implements BehaviorNode {
        private static final List<String> DUSK_LINES = List.of(
            "해가 지고 있어... 조심해야겠다.",
            "어두워지기 전에 준비해야 할 것 같아.",
            "밤이 오고 있어. 몬스터 조심!",
            "슬슬 어두워지네...",
            "해가 지네... 횃불 있으면 좋겠다."
        );

        @Override public String id() { return "dusk_sunset_reaction"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 24000; } // once per day cycle
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"sunset".equals(state.dayPhase())) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            return owner != null && companion.squaredDistanceTo(owner) < 225.0;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            String line = DUSK_LINES.get(ThreadLocalRandom.current().nextInt(DUSK_LINES.size()));
            return new DialogueSpeechSkill("dusk_sunset", line, companion);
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
    // NightShelter (COMFORT) — seeks shelter or bed when night falls
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Seeks shelter at night when idle and not already sheltered.
     * If a bed is nearby, navigates to it; otherwise finds a non-sky-visible block.
     */
    static final class NightShelter implements BehaviorNode {
        @Override public String id() { return "night_shelter"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 1200; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"night".equals(state.dayPhase())) return false;
            if (!"".equals(state.currentSkill())) return false;
            if (state.nearbyHostileCount() > 0) return false; // flee takes priority
            if (!(companion.getWorld() instanceof ServerWorld sw)) return false;
            // Already sheltered?
            return sw.isSkyVisible(companion.getBlockPos());
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            if (!(companion.getWorld() instanceof ServerWorld sw)) return null;
            // Try to find a bed first
            BlockPos bedPos = findNearbyBed(companion, sw);
            if (bedPos != null) {
                return new SleepSkill();
            }
            // Otherwise just find shelter
            BlockPos shelter = findShelter(companion, sw);
            if (shelter == null) return null;
            return new InlineGotoSkill("night_shelter", shelter, 200);
        }

        private static BlockPos findNearbyBed(CompanionEntity companion, ServerWorld sw) {
            BlockPos center = companion.getBlockPos();
            for (BlockPos pos : BlockPos.iterateOutwards(center, 16, 3, 16)) {
                BlockState state = sw.getBlockState(pos);
                if (state.getBlock() instanceof net.minecraft.block.BedBlock) {
                    return pos.toImmutable();
                }
            }
            return null;
        }

        private static BlockPos findShelter(CompanionEntity companion, ServerWorld sw) {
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
    // ProactiveSpeech (COSMETIC) — contextual commentary via ProactiveDialogueTrigger
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Uses {@link ProactiveDialogueTrigger} to check if there's something worth
     * commenting on (weather, time, health, dangers, rare items, etc.) and
     * delivers speech through {@link DialogueGeneratorV2}.
     */
    static final class ProactiveSpeech implements BehaviorNode {
        private final ProactiveDialogueTrigger trigger = new ProactiveDialogueTrigger();

        @Override public String id() { return "proactive_speech"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 600; } // 30 seconds
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            long worldTick = companion.getWorld().getTime();
            return trigger.evaluateAll(companion, worldTick).isPresent();
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            long worldTick = companion.getWorld().getTime();
            var candidateOpt = trigger.evaluateAll(companion, worldTick);
            if (candidateOpt.isEmpty()) return null;
            var candidate = candidateOpt.get();
            String response = trigger.selectResponse(candidate);
            if (response == null || response.isBlank()) return null;
            trigger.logTrigger(candidate, worldTick);
            return new DialogueSpeechSkill("proactive_speech", response, companion);
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // IdleBanter (COSMETIC) — contextual banter via BanterSystem
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Uses {@link BanterSystem} for idle/contextual banter when not busy.
     * Different from ProactiveSpeech: banter is lighter, shorter, less event-driven.
     */
    static final class IdleBanter implements BehaviorNode {
        private final BanterSystem banterSystem = new BanterSystem();

        @Override public String id() { return "idle_banter"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 800; } // 40 seconds
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            long worldTick = companion.getWorld().getTime();
            return banterSystem.tick(companion, worldTick).isPresent();
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            long worldTick = companion.getWorld().getTime();
            var banterOpt = banterSystem.tick(companion, worldTick);
            if (banterOpt.isEmpty()) return null;
            return new DialogueSpeechSkill("idle_banter", banterOpt.get(), companion);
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
     * Speech skill that routes through DialogueGeneratorV2 for proper delivery,
     * truth-checking, and voice support. Used by ProactiveSpeech and IdleBanter.
     */
    static final class DialogueSpeechSkill implements Skill {
        private final String skillName;
        private final String text;
        private final CompanionEntity speakerRef;
        private int tickCount;
        private boolean delivered;

        DialogueSpeechSkill(String skillName, String text, CompanionEntity companion) {
            this.skillName = skillName;
            this.text = text;
            this.speakerRef = companion;
        }

        @Override public String name() { return skillName; }

        @Override
        public SkillResult tick(CompanionEntity companion) {
            tickCount++;
            if (!delivered) {
                // Route through DialogueGeneratorV2 for proper delivery pipeline
                CompanionBrainV2 brain = companion.getBrainV2();
                if (brain != null && brain.dialogueGenerator() != null) {
                    // Apply response length adaptation based on context
                    String adapted = text;
                    try {
                        ResponseLengthAdapter lengthAdapter = new ResponseLengthAdapter();
                        boolean inCombat = companion.isInCombat();
                        if (inCombat) {
                            adapted = lengthAdapter.adaptLength(text,
                                companion.getBehaviorSettings().getSocialStyle());
                        }
                    } catch (Exception ignored) { /* use original text */ }
                    brain.dialogueGenerator().enqueueSpeech(
                        adapted != null && !adapted.isBlank() ? adapted : text, companion);
                } else {
                    // Fallback: direct chat message
                    ServerPlayerEntity owner = companion.getOwnerPlayer();
                    if (owner != null && text != null && !text.isBlank()) {
                        owner.sendMessage(Text.literal(
                            "<" + companion.getDisplayName().getString() + "> " + text), false);
                    }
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

    // ═════════════════════════════════════════════════════════════════════════
    // P9: PROXIMITY ETIQUETTE (COMFORT)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Keeps personal space — moves away when overlapping or too close to the player.
     * Prevents the companion from clipping through or standing on top of the player.
     */
    static final class KeepPersonalSpace implements BehaviorNode {
        private static final double TOO_CLOSE_SQ = 1.5; // ~1.2 blocks

        @Override public String id() { return "keep_personal_space"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 40; }
        @Override public boolean suppressIfPlayerTaskActive() { return false; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            // Only activate when idle — don't interrupt active skills
            if (!"".equals(state.currentSkill())) return false;
            return companion.squaredDistanceTo(owner) < TOO_CLOSE_SQ;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return null;
            // Move 2 blocks away from player, perpendicular to player's facing
            Vec3d playerPos = owner.getPos();
            Vec3d companionPos = companion.getPos();
            Vec3d away = companionPos.subtract(playerPos).normalize();
            if (away.lengthSquared() < 0.01) {
                // Directly overlapping — pick a random perpendicular direction
                away = new Vec3d(1, 0, 0);
            }
            BlockPos target = companion.getBlockPos().add(
                (int) Math.round(away.x * 2),
                0,
                (int) Math.round(away.z * 2)
            );
            return new InlineGotoSkill("keep_personal_space", target, 40);
        }
    }

    /**
     * When idle near the player, positions slightly behind or beside them rather than in front.
     * Makes the companion feel like a companion, not an obstacle.
     */
    static final class IdlePositioning implements BehaviorNode {
        @Override public String id() { return "idle_positioning"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 200; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            double distSq = companion.squaredDistanceTo(owner);
            // Only reposition when close enough to matter (4-16 blocks range doesn't need it)
            if (distSq > 16.0 || distSq < 2.0) return false;
            // Check if companion is directly in front of the player
            Vec3d ownerLook = owner.getRotationVector().multiply(1, 0, 1).normalize();
            Vec3d toCompanion = companion.getPos().subtract(owner.getPos()).multiply(1, 0, 1).normalize();
            // Dot product > 0.8 means we're right in front of the player's face
            return ownerLook.dotProduct(toCompanion) > 0.8;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return null;
            // Move to behind-right of the player
            Vec3d facing = owner.getRotationVector().multiply(1, 0, 1).normalize();
            // Behind = negative facing, offset to the right
            Vec3d behind = facing.multiply(-2);
            Vec3d right = new Vec3d(-facing.z, 0, facing.x); // perpendicular
            Vec3d target = owner.getPos().add(behind).add(right);
            BlockPos targetPos = new BlockPos(
                (int) Math.round(target.x),
                owner.getBlockY(),
                (int) Math.round(target.z)
            );
            return new InlineGotoSkill("idle_positioning", targetPos, 80);
        }
    }

    /**
     * Detects when the player is building (placing blocks rapidly) and moves away
     * to avoid being in the way.
     */
    static final class StayOutOfBuildWay implements BehaviorNode {
        @Override public String id() { return "stay_out_of_build_way"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COMFORT; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.IDLE; }
        @Override public long cooldownTicks() { return 200; }
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            // Check if companion is very close to player (within 3 blocks)
            if (companion.squaredDistanceTo(owner) > 9.0) return false;
            // Detect building: player is holding blocks and looking at nearby block
            var mainHand = owner.getMainHandStack();
            if (mainHand.isEmpty()) return false;
            // Check if item is a placeable block
            var item = mainHand.getItem();
            if (!(item instanceof net.minecraft.item.BlockItem)) return false;
            // Player is holding blocks and nearby — move away
            return true;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return null;
            // Move 4 blocks away from the player, behind them
            Vec3d facing = owner.getRotationVector().multiply(1, 0, 1).normalize();
            Vec3d behind = owner.getPos().add(facing.multiply(-4));
            BlockPos targetPos = new BlockPos(
                (int) Math.round(behind.x),
                owner.getBlockY(),
                (int) Math.round(behind.z)
            );
            return new InlineGotoSkill("stay_out_build_way", targetPos, 100);
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // P9: INITIATIVE SUGGESTIONS (COSMETIC)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Suggests giving food to the player when their health is low.
     * "체력이 낮아, 먹을 거 줄까?"
     */
    static final class SuggestFoodForPlayer implements BehaviorNode {
        @Override public String id() { return "suggest_food_for_player"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 1200; } // 60 seconds
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            if (companion.squaredDistanceTo(owner) > 100.0) return false; // within 10 blocks
            // Player health below 60%
            float healthRatio = owner.getHealth() / owner.getMaxHealth();
            if (healthRatio >= 0.6f) return false;
            // Companion has food
            return state.foodCount() > 0;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            return new DialogueSpeechSkill("suggest_food",
                "체력이 낮아 보이는데, 먹을 거 줄까?", companion);
        }
    }

    /**
     * Suggests an activity when idle for a long time.
     * "뭐 할까? 탐험이라도 갈래?"
     */
    static final class SuggestActivityWhenIdle implements BehaviorNode {
        private static final long LONG_IDLE_TICKS = 1200; // 60 seconds

        @Override public String id() { return "suggest_activity_when_idle"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 2400; } // 2 minutes
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            if (companion.squaredDistanceTo(owner) > 225.0) return false; // within 15 blocks
            long idleTick = bb.lastIdleTransitionTick();
            if (idleTick < 0) return false;
            return (companion.getWorld().getTime() - idleTick) >= LONG_IDLE_TICKS;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            // Pick a contextual suggestion based on time/biome
            String suggestion;
            String dayPhase = HotState.capture(companion, bb).dayPhase();
            if ("night".equals(dayPhase)) {
                suggestion = "밤이니까 조심해야겠다... 횃불이라도 놓을까?";
            } else if (companion.getWorld().isRaining()) {
                suggestion = "비가 오네... 실내에서 정리라도 할까?";
            } else {
                List<String> suggestions = List.of(
                    "뭐 할까? 탐험이라도 갈래?",
                    "심심한데... 뭐 만들어볼까?",
                    "주변에 뭐 재밌는 거 없나 살펴볼까?"
                );
                suggestion = suggestions.get(ThreadLocalRandom.current().nextInt(suggestions.size()));
            }
            return new DialogueSpeechSkill("suggest_activity", suggestion, companion);
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // P9: CONTEXT-AWARE IDLE SOCIAL BEHAVIOR (COSMETIC)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * When idle near the player, looks at what the player is looking at.
     * Creates the feeling of shared attention.
     */
    static final class LookAtPlayerTarget implements BehaviorNode {
        @Override public String id() { return "look_at_player_target"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 800; } // 40 seconds
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            // Only when close
            return companion.squaredDistanceTo(owner) < 64.0; // within 8 blocks
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return null;
            // Calculate the point the player is looking at (8 blocks ahead)
            Vec3d lookTarget = owner.getEyePos().add(owner.getRotationVector().multiply(8));
            return new LookAtPositionSkill("look_at_player_target", lookTarget, 60);
        }
    }

    /**
     * Occasionally looks around curiously when idle.
     * Makes the companion feel alive rather than standing still staring.
     */
    static final class CuriousGlanceAround implements BehaviorNode {
        @Override public String id() { return "curious_glance_around"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 800; } // 40 seconds
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            // Random chance — not every eval
            return ThreadLocalRandom.current().nextFloat() < 0.3f;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            // Look at a random nearby position
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            Vec3d pos = companion.getPos().add(
                rng.nextDouble(-6, 6),
                rng.nextDouble(0, 3),
                rng.nextDouble(-6, 6)
            );
            return new LookAtPositionSkill("curious_glance", pos, 40);
        }
    }

    /**
     * Reacts when the player starts attacking something nearby.
     * Offers to help: "도와줄까?"
     */
    static final class ReactToPlayerAction implements BehaviorNode {
        @Override public String id() { return "react_to_player_action"; }
        @Override public BehaviorGroup group() { return BehaviorGroup.COSMETIC; }
        @Override public ControlArbiter.Priority priority() { return ControlArbiter.Priority.EMOTE; }
        @Override public long cooldownTicks() { return 1200; } // 60 seconds
        @Override public boolean suppressIfPlayerTaskActive() { return true; }

        @Override
        public boolean shouldActivate(CompanionEntity companion, HotState state,
                                       RuntimeBlackboard bb, ObserverHub observers) {
            if (!"".equals(state.currentSkill())) return false;
            if (companion.isInCombat()) return false;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return false;
            if (companion.squaredDistanceTo(owner) > 100.0) return false; // within 10 blocks
            // Check if player is attacking something
            return owner.getAttacking() != null;
        }

        @Override
        public Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb) {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return null;
            var target = owner.getAttacking();
            String suggestion;
            if (target instanceof HostileEntity) {
                suggestion = "적이다! 도와줄까?";
            } else {
                suggestion = "뭔가 싸우고 있네... 도와줄까?";
            }
            return new DialogueSpeechSkill("react_to_player_action", suggestion, companion);
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // LookAtPositionSkill — looks at a specific world position for a duration
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Looks at a specific position in the world for a brief duration.
     * Used by LookAtPlayerTarget and CuriousGlanceAround.
     */
    static final class LookAtPositionSkill implements Skill {
        private final String skillName;
        private final Vec3d target;
        private final int duration;
        private int tickCount;

        LookAtPositionSkill(String name, Vec3d target, int duration) {
            this.skillName = name;
            this.target = target;
            this.duration = duration;
        }

        @Override public String name() { return skillName; }

        @Override
        public SkillResult tick(CompanionEntity companion) {
            tickCount++;
            if (tickCount > duration) {
                return SkillResult.success("looked_at_position");
            }
            companion.getLookControl().lookAt(target.x, target.y, target.z);
            return SkillResult.running("looking");
        }

        @Override public void cancel() { tickCount = 0; }
    }
}
