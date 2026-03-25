# ARCHITECTURE V2 -- Companion Mod Redesign

## 1. System Overview

```
                         ┌─────────────────────────────┐
                         │     CompanionEntity          │
                         │  mobTick() → brain.tickV2()  │
                         └─────────────┬───────────────┘
                                       │
              ┌────────────────────────┼────────────────────────┐
              │                        │                        │
    ┌─────────▼────────┐    ┌─────────▼────────┐    ┌─────────▼────────┐
    │ CompanionSafety   │    │  CompanionBrainV2 │    │  ObserverHub      │
    │   System          │    │  (tick orchestrator)│    │  (staggered scans)│
    │ pre+post check    │    │                    │    │                    │
    └──────────────────┘    └────────┬───────────┘    └────────────────────┘
                                     │
         ┌───────────────────────────┼───────────────────────────┐
         │                           │                           │
┌────────▼────────┐       ┌─────────▼─────────┐       ┌────────▼────────┐
│CommandIntentRouter│       │   TaskPlanner      │       │DialogueGenerator │
│ (fast path)      │       │ (LLM multi-step)   │       │ (async speech)   │
│ input→Skill      │       │ input→Skill[]      │       │ ColdContext only  │
└────────┬────────┘       └─────────┬─────────┘       └─────────────────┘
         │                           │
         └─────────┬─────────────────┘
                   │
          ┌────────▼────────┐
          │  ControlArbiter  │
          │  lane+priority   │
          │  dispatch        │
          └────────┬────────┘
                   │
          ┌────────▼────────┐
          │  SkillExecutorV2 │
          │  manifest-aware  │
          │  progress/timeout│
          └────────┬────────┘
                   │
          ┌────────▼────────┐
          │  Skill impls     │
          │  (SkillManifest) │
          └─────────────────┘
```

## 2. Priority 1: Core Structure

### 2.1 SkillManifest

The current `Skill` interface is too thin -- it has `tick()`, `name()`, `cancel()` and nothing else. The executor has no idea what lanes a skill needs, when it should time out, what constitutes success, or why it failed. Every skill is a black box.

**New interface:**

```java
package dev.aicompanion.mod.skill;

import java.util.EnumSet;

public interface Skill {
    /** Tick execution. Called by SkillExecutorV2 every server tick. */
    SkillResult tick(CompanionEntity companion);

    /** Skill manifest describing contract, lanes, preconditions. */
    SkillManifest manifest();

    /** Cleanup on cancel/interrupt. */
    default void cancel() {}
}
```

```java
package dev.aicompanion.mod.skill;

import java.util.EnumSet;
import java.util.List;

public record SkillManifest(
    String name,
    EnumSet<ControlLane> controls,
    int timeoutTicks,
    InterruptPolicy interruptPolicy,
    List<Precondition> preconditions,
    Postcondition postcondition,
    ProgressProbe progressProbe,
    List<FailureCode> knownFailures
) {
    /** Builder for convenience */
    public static Builder builder(String name) {
        return new Builder(name);
    }

    public static final class Builder {
        private final String name;
        private EnumSet<ControlLane> controls = EnumSet.of(ControlLane.MOVE);
        private int timeoutTicks = 1200;
        private InterruptPolicy interruptPolicy = InterruptPolicy.SAFE_CANCEL;
        private List<Precondition> preconditions = List.of();
        private Postcondition postcondition = Postcondition.NONE;
        private ProgressProbe progressProbe = ProgressProbe.NONE;
        private List<FailureCode> knownFailures = List.of();

        Builder(String name) { this.name = name; }

        public Builder controls(ControlLane... lanes) {
            this.controls = EnumSet.of(lanes[0], lanes);
            return this;
        }
        public Builder timeoutTicks(int t) { this.timeoutTicks = t; return this; }
        public Builder interruptPolicy(InterruptPolicy p) { this.interruptPolicy = p; return this; }
        public Builder preconditions(Precondition... p) { this.preconditions = List.of(p); return this; }
        public Builder postcondition(Postcondition p) { this.postcondition = p; return this; }
        public Builder progressProbe(ProgressProbe p) { this.progressProbe = p; return this; }
        public Builder knownFailures(FailureCode... f) { this.knownFailures = List.of(f); return this; }

        public SkillManifest build() {
            return new SkillManifest(name, controls, timeoutTicks, interruptPolicy,
                preconditions, postcondition, progressProbe, knownFailures);
        }
    }
}
```

**Supporting enums/interfaces:**

```java
public enum ControlLane {
    MOVE,   // navigation, pathfinding
    LOOK,   // head/body yaw
    HAND,   // hand swing, block break/place, item use
    CHAT,   // chat message output
    VOICE,  // TTS output
    EMOTE   // particle, pose, animation
}

public enum InterruptPolicy {
    SAFE_CANCEL,    // can cancel between sub-steps
    FORCE_CANCEL,   // cancel immediately, may leave partial work
    NO_INTERRUPT    // must complete (e.g., portal transition)
}

public enum FailureCode {
    STUCK, NO_ITEM, TARGET_GONE, PROTECTED_BLOCK, NO_PATH,
    OUT_OF_RANGE, INVENTORY_FULL, TOOL_BROKEN, NO_RECIPE,
    DIMENSION_MISMATCH, TIMEOUT, CANCELLED, EXCEPTION
}

@FunctionalInterface
public interface Precondition {
    /** Returns null if satisfied, or a FailureCode if not. */
    FailureCode check(CompanionEntity companion);

    // Common factory methods
    static Precondition hasItem(String itemId) { ... }
    static Precondition withinDistance(double blocks) { ... }
    static Precondition inDimension(String dimId) { ... }
    static Precondition healthAbove(float fraction) { ... }
    static Precondition hasFreeSlots(int count) { ... }
}

@FunctionalInterface
public interface Postcondition {
    boolean isMet(CompanionEntity companion);
    Postcondition NONE = c -> true;
}

@FunctionalInterface
public interface ProgressProbe {
    /** Returns 0.0..1.0. Used by ControlArbiter for stuck detection. */
    float measure(CompanionEntity companion);
    ProgressProbe NONE = c -> -1f; // unknown
}
```

**Example: FollowSkill manifest**

```java
@Override
public SkillManifest manifest() {
    return SkillManifest.builder("follow")
        .controls(ControlLane.MOVE, ControlLane.LOOK)
        .timeoutTicks(Integer.MAX_VALUE) // never times out
        .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
        .progressProbe(c -> {
            var owner = c.getOwnerPlayer();
            if (owner == null) return 0f;
            double dist = c.distanceTo(owner);
            return dist < 3.0 ? 1.0f : (float) Math.max(0, 1.0 - dist / 24.0);
        })
        .knownFailures(FailureCode.NO_PATH, FailureCode.STUCK)
        .build();
}
```

**Example: MineBlockSkill manifest**

```java
@Override
public SkillManifest manifest() {
    return SkillManifest.builder("mine_block")
        .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
        .timeoutTicks(2400) // 2 minutes
        .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
        .preconditions(Precondition.hasFreeSlots(1))
        .postcondition(c -> this.mined >= this.targetCount)
        .progressProbe(c -> (float) this.mined / this.targetCount)
        .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH,
                       FailureCode.PROTECTED_BLOCK, FailureCode.TOOL_BROKEN,
                       FailureCode.INVENTORY_FULL)
        .build();
}
```

**Interaction with SkillExecutorV2:** Before starting any skill, the executor calls `manifest().preconditions()` and checks each. If any returns a non-null FailureCode, the skill is not started and the failure is reported to the caller (ControlArbiter or TaskPlanner).

**LLM output mapping:** The LLM still returns `{"skill":"mine_block","args":{"block":"iron_ore","count":8}}`. The `createSkill()` switch in SkillPlanner constructs the Skill impl which internally builds its manifest. The LLM never sees the manifest directly -- it only picks skill names. The manifest is an implementation-side contract.

### 2.2 ControlArbiter -- Lane-Based Concurrent Control

The current system is single-skill: one `currentSkill` at a time. This means `FollowSkill` (MOVE) blocks `EmoteBehavior` (EMOTE), `SaySkill` (CHAT) blocks `EatSkill` (HAND), etc.

```java
package dev.aicompanion.mod.skill;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

public final class ControlArbiter {

    public enum Priority {
        SAFETY(0),       // flee from lava, eat when dying
        REACTIVE(1),     // combat, flee, eat
        PLAYER_CMD(2),   // direct player command
        TASK(3),         // multi-step task from planner
        IDLE(4),         // autonomous idle behavior
        EMOTE(5);        // cosmetic animations, particles

        final int rank;
        Priority(int rank) { this.rank = rank; }
    }

    /** Active lane claim: who holds each lane and at what priority */
    private final EnumMap<ControlLane, LaneClaim> claims = new EnumMap<>(ControlLane.class);

    /** A claim on a control lane */
    record LaneClaim(Skill skill, Priority priority, long startTick) {}

    /**
     * Attempt to acquire lanes for a skill at given priority.
     * Returns true if all lanes acquired (or preempted lower priority).
     * Returns false if any lane held by equal-or-higher priority.
     */
    public boolean tryAcquire(Skill skill, Priority priority, long currentTick) {
        EnumSet<ControlLane> needed = skill.manifest().controls();

        // Check if all lanes can be claimed
        for (ControlLane lane : needed) {
            LaneClaim existing = claims.get(lane);
            if (existing != null && existing.priority.rank <= priority.rank
                && existing.skill != skill) {
                return false; // blocked by equal-or-higher priority
            }
        }

        // Preempt lower-priority holders
        for (ControlLane lane : needed) {
            LaneClaim existing = claims.get(lane);
            if (existing != null && existing.skill != skill) {
                cancelSkillFromLane(existing.skill, lane);
            }
            claims.put(lane, new LaneClaim(skill, priority, currentTick));
        }
        return true;
    }

    /** Release all lanes held by a specific skill */
    public void release(Skill skill) {
        claims.entrySet().removeIf(e -> e.getValue().skill == skill);
    }

    /** Get all currently active skills (deduplicated) */
    public List<Skill> activeSkills() {
        return claims.values().stream()
            .map(LaneClaim::skill)
            .distinct()
            .toList();
    }

    /** Check if a specific lane is free or held at lower priority */
    public boolean isAvailable(ControlLane lane, Priority priority) {
        LaneClaim claim = claims.get(lane);
        return claim == null || claim.priority.rank > priority.rank;
    }

    private void cancelSkillFromLane(Skill skill, ControlLane lane) {
        if (skill.manifest().interruptPolicy() == InterruptPolicy.NO_INTERRUPT) {
            return; // cannot preempt NO_INTERRUPT skills
        }
        skill.cancel();
        claims.entrySet().removeIf(e -> e.getValue().skill == skill);
    }
}
```

**How it sits in the tick loop:**

1. Safety system pre-check runs first.
2. ControlArbiter iterates its active skills and calls `tick()` on each one.
3. If a skill finishes (SUCCESS/FAILED), ControlArbiter releases its lanes and notifies the source (TaskPlanner or CommandIntentRouter).
4. New skill requests (from CommandIntentRouter, TaskPlanner, or AutonomousBehavior) go through `tryAcquire()`.

**Concurrency example:**
- Player says "follow me" -> FollowSkill acquires MOVE+LOOK at PLAYER_CMD priority.
- Autonomous behavior wants to emit heart particles -> EmoteBehavior acquires EMOTE at EMOTE priority. Both run simultaneously.
- Hostile detected -> FleeSkill requests MOVE+LOOK at SAFETY priority -> preempts FollowSkill.

### 2.3 Hot/Cold State Separation

Current `buildStateJson()` (line 559 of SkillPlanner) collects everything every time: position, health, inventory, nearby entities, nearby blocks, biome, weather. For simple commands like "follow me", most of this is wasted tokens.

```java
package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;

/** Cheap per-tick state. Always available. ~150 tokens. */
public record HotState(
    // Position & Environment
    int x, int y, int z,
    String dimension,
    String time,        // "day" | "night"
    String weather,     // "clear" | "rain" | "thunder"
    String biome,

    // Vitals
    int health, int maxHealth,
    int hunger,

    // Current activity
    String currentSkill,
    String lastFailure,  // last FailureCode + summary
    float skillProgress, // from ProgressProbe

    // Threats
    int nearbyHostileCount,
    String nearestThreat, // "creeper(d=4)" or ""

    // Inventory summary
    String inventorySummary, // "oak_log:12,iron_ingot:3" (top 8 items)
    int freeSlots,
    int foodCount,

    // Target
    String destination   // "123,64,456" or ""
) {
    public JsonObject toJson() { ... }

    /** Collect from companion entity -- designed to be <0.1ms */
    public static HotState capture(CompanionEntity companion) {
        // Uses only cached/pre-computed values from PerceptionSnapshot
        // and InventoryController.snapshotStoredItemCounts()
        ...
    }
}
```

```java
/** Expensive context. Collected only for LLM dialogue generation or complex planning. */
public record ColdContext(
    // Personality
    String personalityType,
    String emotionState,     // "happy", "scared", "bored"
    float emotionIntensity,

    // Relationship
    float trustLevel,
    int interactionCount,
    String relationshipStage, // "stranger", "acquaintance", "friend", "companion"

    // Conversation
    List<String> recentMessages,  // last 5 player messages
    String conversationTopic,

    // Memory
    List<String> relevantMemories, // top 3 memories related to current context
    String playerPreferences,

    // Strategy
    String lastPlanSummary,
    String habitPatterns
) {
    /** Collect from companion entity -- can take 1-5ms */
    public static ColdContext capture(CompanionEntity companion) { ... }
}
```

**When ColdContext is collected:**
1. DialogueGenerator always uses ColdContext (speech needs personality, emotion, relationship).
2. TaskPlanner uses ColdContext only for complex multi-step commands that require context.
3. CommandIntentRouter NEVER collects ColdContext.
4. AutonomousBehaviorController uses ColdContext every 10th decision cycle.

**LLM prompt impact:**
- Fast-path (CommandIntentRouter): no LLM call at all.
- Single-skill planning (TaskPlanner simple): HotState only, ~150 tokens input.
- Multi-step planning (TaskPlanner complex): HotState + ColdContext, ~400 tokens input.
- Dialogue generation: ColdContext + last action result, ~300 tokens input.

## 3. Priority 2: Input Path Separation

### 3.1 CommandIntentRouter -- Fast Path

The current system sends EVERY player message to the LLM, even "follow me" or "stop". This adds 500ms-2s latency for commands that could execute instantly.

```java
package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Fast-path router for unambiguous direct commands.
 * This is NOT pattern matching / intent detection.
 * These are explicit, deterministic command-to-skill mappings
 * for phrases that have exactly one possible meaning.
 *
 * If the input does not match any fast-path entry,
 * it falls through to TaskPlanner (LLM).
 */
public final class CommandIntentRouter {

    public record RouteResult(Skill skill, String speechKey) {}

    /**
     * Attempt to route a player message to a skill without LLM.
     * @return RouteResult if matched, null if should fall through to LLM.
     */
    public RouteResult tryRoute(String message, CompanionEntity companion) {
        String normalized = normalize(message);

        // Exact match table (deterministic, no ambiguity)
        RouteResult exact = EXACT_ROUTES.get(normalized);
        if (exact != null) return exact;

        // Prefix match for parameterized commands
        for (var entry : PREFIX_ROUTES.entrySet()) {
            if (normalized.startsWith(entry.getKey())) {
                String remainder = normalized.substring(entry.getKey().length()).trim();
                RouteResult result = entry.getValue().apply(remainder, companion);
                if (result != null) return result;
            }
        }

        // No match -> fall through to TaskPlanner (LLM)
        return null;
    }

    private String normalize(String input) {
        return input.strip().toLowerCase()
            .replaceAll("[.!?~]+$", "")    // strip trailing punctuation
            .replaceAll("\\s+", " ");       // collapse whitespace
    }

    // ── Exact Routes ──
    // These are commands where the intent is 100% unambiguous.
    private static final Map<String, RouteResult> EXACT_ROUTES = Map.ofEntries(
        // Korean
        Map.entry("따라와",      route("follow", "follow.ack")),
        Map.entry("따라 와",     route("follow", "follow.ack")),
        Map.entry("멈춰",        route("stay",   "stay.ack")),
        Map.entry("기다려",      route("stay",   "stay.ack")),
        Map.entry("먹어",        route("eat",    "eat.ack")),
        Map.entry("밥 먹어",     route("eat",    "eat.ack")),
        Map.entry("도망쳐",      route("flee",   "flee.ack")),
        Map.entry("공격",        route("defend", "defend.ack")),
        Map.entry("방어",        route("defend", "defend.ack")),
        Map.entry("정리",        route("sort_inventory", "sort.ack")),

        // English
        Map.entry("follow me",   route("follow", "follow.ack")),
        Map.entry("follow",      route("follow", "follow.ack")),
        Map.entry("stop",        route("stay",   "stay.ack")),
        Map.entry("stay",        route("stay",   "stay.ack")),
        Map.entry("wait",        route("stay",   "stay.ack")),
        Map.entry("eat",         route("eat",    "eat.ack")),
        Map.entry("flee",        route("flee",   "flee.ack")),
        Map.entry("run",         route("flee",   "flee.ack")),
        Map.entry("defend",      route("defend", "defend.ack")),
        Map.entry("sort",        route("sort_inventory", "sort.ack"))
    );

    // ── Prefix Routes (parameterized) ──
    private static final Map<String, BiFunction<String, CompanionEntity, RouteResult>> PREFIX_ROUTES = Map.of(
        // "mine <block>" / "<block> 캐" / "<block> 채굴"
        // These still need RegistryLexicon for the block name,
        // but no LLM is needed for intent detection.
    );

    private static RouteResult route(String skillName, String speechKey) {
        // Creates the appropriate Skill impl
        // speechKey maps to a random acknowledgment from a template pool
        return new RouteResult(/* constructed skill */, speechKey);
    }
}
```

**Coexistence with "no hardcoding" rule:** The CommandIntentRouter is NOT doing intent detection or NLU. It is handling explicitly-known command phrases with zero ambiguity. "따라와" means "follow" -- there is no other interpretation. The LLM remains the sole decision-maker for anything ambiguous, complex, or multi-step. The router is a performance optimization that avoids paying 500ms+ for a trivial mapping.

**Flow:**
```
PlayerInput
    │
    ▼
CommandIntentRouter.tryRoute()
    │
    ├─ non-null → ControlArbiter.tryAcquire() → execute immediately
    │              + DialogueGenerator.generateAck(speechKey) [async]
    │
    └─ null → TaskPlanner.plan() [async LLM call]
```

### 3.2 TaskPlanner -- Multi-Step LLM Planning

```java
package dev.aicompanion.mod.skill;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * LLM-based planner for complex or multi-step commands.
 * Activated when CommandIntentRouter returns null.
 *
 * Input: HotState + player message (+ ColdContext for complex queries)
 * Output: ordered List<SkillSpec> where each SkillSpec is {skill, args}
 *
 * The planner validates each step's preconditions against
 * the postconditions of previous steps before dispatching.
 */
public final class TaskPlanner {

    /** A single step in a plan */
    public record SkillSpec(String skillName, JsonObject args) {}

    /** Full plan result from LLM */
    public record Plan(
        List<SkillSpec> steps,
        String speech,
        ReplanPolicy replanPolicy
    ) {}

    private final LlmClient llmClient;  // abstracts OpenAI/Claude
    private final SkillFactory skillFactory;
    private CompletableFuture<Plan> pendingPlan;

    /**
     * Start planning asynchronously. Does not block server tick.
     */
    public void plan(CompanionEntity companion, String playerMessage) {
        if (pendingPlan != null && !pendingPlan.isDone()) {
            return; // already planning
        }

        HotState hot = HotState.capture(companion);
        boolean needsCold = isComplexQuery(playerMessage);
        ColdContext cold = needsCold ? ColdContext.capture(companion) : null;

        String prompt = buildPrompt(hot, cold, playerMessage);

        pendingPlan = llmClient.requestAsync(prompt)
            .thenApply(this::parsePlan);
    }

    /**
     * Called every tick from CompanionBrainV2 to check for completed plans.
     */
    public void tickPendingPlan(CompanionEntity companion, ControlArbiter arbiter) {
        if (pendingPlan == null || !pendingPlan.isDone()) return;

        try {
            Plan plan = pendingPlan.join();
            pendingPlan = null;
            executePlan(plan, companion, arbiter);
        } catch (Exception e) {
            pendingPlan = null;
            // log error
        }
    }

    private void executePlan(Plan plan, CompanionEntity companion, ControlArbiter arbiter) {
        // 1. Validate preconditions for first step
        // 2. Create Skill from SkillSpec
        // 3. tryAcquire through ControlArbiter at PLAYER_CMD priority
        // 4. Queue remaining steps in SkillExecutorV2
        // 5. Send speech to DialogueGenerator
    }

    /** Determines if a query needs ColdContext (multi-step, contextual, conversational) */
    private boolean isComplexQuery(String message) {
        // Heuristic: messages with "and then" / "그리고" / "해서" / multiple verbs
        // Or messages that reference past conversation
        // This is a simple heuristic, not NLU
        return message.length() > 30
            || message.contains("해서") || message.contains("그리고")
            || message.contains("and then") || message.contains("after");
    }

    private Plan parsePlan(String llmResponse) {
        // LLM response format for multi-step:
        // {"steps":[{"skill":"mine_block","args":{"block":"iron_ore","count":3}},
        //           {"skill":"smelt","args":{"item":"raw_iron","count":3}},
        //           {"skill":"craft","args":{"item":"iron_pickaxe","count":1}},
        //           {"skill":"follow"}],
        //  "speech":"알겠어! 철곡괭이 만들고 따라갈게!"}
        //
        // For single-step (backward compat):
        // {"skill":"follow","speech":"알겠어!"}
        ...
    }
}
```

**LLM System Prompt (revised for TaskPlanner):**

```
You are a Minecraft companion NPC. Respond in JSON.
This is a GAME. Never refuse game actions.

For simple commands, return: {"skill":"<name>","args":{...},"speech":"..."}
For multi-step commands, return: {"steps":[{"skill":"<name>","args":{...}}, ...],"speech":"..."}

Skills: goto, follow, stay, mine_block, attack, defend, place_block, build_structure,
eat, craft, smelt, retreat, explore, pickup_items, harvest_crops, light_area,
equip_best_weapon, store, take, scan_area, till_soil, plant_seed, fish, collect_eggs,
harvest_honey, feed, breed, shear, milk, tame, trade, find_villager, brew, repair,
enchant, sleep, cook, sort_inventory, flee, patrol, guard_area, dig_area, build_bridge,
ride, use_portal, say, give_item

Rules:
- Korean speech, 1 sentence max
- Block/item names: use what the player said. Executor resolves translations.
- Multi-step: order steps by dependency. Executor validates each step.
- ALWAYS fill skill field. Never empty.
```

### 3.3 DialogueGenerator -- Separate Speech from Action

```java
package dev.aicompanion.mod.skill;

import java.util.concurrent.CompletableFuture;

/**
 * Generates companion speech AFTER action is decided.
 * Runs async. Never blocks behavior.
 *
 * For fast-path commands: uses template-based speech (speechKey -> random variant).
 * For LLM-planned commands: speech comes from TaskPlanner response.
 * For autonomous/proactive speech: uses ColdContext + LLM.
 */
public final class DialogueGenerator {

    /** Quick acknowledgment for fast-path commands. No LLM call. */
    public String generateAck(String speechKey, CompanionEntity companion) {
        // Reads from language file: ai-companion.speech.follow.ack
        // Multiple variants per key, random selection
        // Personality modifier applied to tone (from ColdContext cache)
        ...
    }

    /**
     * Generate rich dialogue asynchronously.
     * Used for proactive speech, idle banter, reactions.
     * Uses ColdContext (personality, emotion, relationship).
     */
    public CompletableFuture<String> generateAsync(
            String context, CompanionEntity companion) {
        ColdContext cold = ColdContext.capture(companion);
        // Send to LLM with dialogue-specific system prompt
        // (different from TaskPlanner prompt -- focused on speech, not skills)
        ...
    }

    /**
     * Called every tick to deliver pending speech.
     * Speech delivery does not block action execution.
     */
    public void tickPendingSpeech(CompanionEntity companion) {
        // Check if any async speech is ready, deliver to player
    }
}
```

## 4. Priority 3-8: Additional Components

### 4.1 GiveItemSkill + CompanionLifecycleManager (Priority 3)

**GiveItemSkill:**

```java
package dev.aicompanion.mod.skill.impl;

public final class GiveItemSkill implements Skill {
    private final String itemId;
    private final int count;
    private int phase; // 0=approach, 1=face, 2=drop

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("give_item")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(200) // 10 seconds
            .preconditions(Precondition.hasItem(itemId))
            .postcondition(c -> /* item no longer in inventory */)
            .knownFailures(FailureCode.NO_ITEM, FailureCode.TARGET_GONE)
            .build();
    }
    // tick: approach owner (2 blocks), face owner, drop item toward owner
}
```

**CompanionLifecycleManager:**

```java
package dev.aicompanion.mod.entity;

public final class CompanionLifecycleManager {

    public enum LifecycleState {
        ALIVE,        // normal operation
        DOWNED,       // health <= 0, shows death animation, drops DataChip
        DEAD,         // fully removed from world
        RESPAWNING,   // DataChip used, entity being recreated
        RECOVERING,   // just respawned, temporary debuffs
        READY         // recovery complete, normal operation
    }

    private LifecycleState state = LifecycleState.ALIVE;
    private long stateEntryTick;

    /** State transition rules */
    public void onDamage(CompanionEntity companion, float damage) {
        if (companion.getHealth() - damage <= 0 && state == LifecycleState.ALIVE) {
            transitionTo(LifecycleState.DOWNED, companion);
        }
    }

    /** DataChip interaction */
    public void onDataChipUsed(CompanionEntity newEntity, DataChipItem chip) {
        // Restore: personality, memory, relationship from chip NBT
        // Set equipment from chip's snapshot
        transitionTo(LifecycleState.RECOVERING, newEntity);
    }

    private void transitionTo(LifecycleState newState, CompanionEntity companion) {
        LifecycleState old = this.state;
        this.state = newState;
        this.stateEntryTick = companion.getWorld().getTime();

        switch (newState) {
            case DOWNED -> {
                // Play death animation
                // Drop DataChip with companion data
                // Schedule removal after 100 ticks
            }
            case RECOVERING -> {
                // Apply slowness + weakness for 200 ticks
                // Send "I'm back!" speech
            }
            case READY -> {
                // Remove debuffs, resume normal operation
            }
        }
    }

    public void tick(CompanionEntity companion) {
        long elapsed = companion.getWorld().getTime() - stateEntryTick;
        if (state == LifecycleState.RECOVERING && elapsed > 200) {
            transitionTo(LifecycleState.READY, companion);
        }
    }
}
```

### 4.2 Developer HUD (Priority 4)

```java
package dev.aicompanion.mod.client;

/**
 * Client-side debug HUD. Rendered when F3+C is toggled.
 * Data comes from server via custom packet every 5 ticks.
 */
public final class CompanionDevHud {

    /** Data packet sent server->client every 5 ticks */
    public record HudData(
        // Current state
        String currentSkill,
        String skillSubstate,     // e.g., "approaching", "mining", "stuck_recovery"
        float skillProgress,
        int skillElapsedTicks,
        int skillTimeoutTicks,

        // Control lanes
        Map<String, String> laneOccupancy,  // "MOVE" -> "follow@PLAYER_CMD"

        // Navigation
        String destination,       // "123, 64, 456"
        double pathDistance,
        int stuckTicks,
        String stuckPhase,        // "none", "reroute", "jump", "break", "sweep"

        // Planner
        int plannerLatencyMs,     // last LLM call duration
        boolean plannerInFlight,
        String lastFailureCode,
        String lastReplanReason,

        // Safety
        String lastSafetyRejection,  // e.g., "PROTECTED_BLOCK at 100,64,200"
        boolean throttled,

        // Inventory
        int freeSlots,
        int reservedSlots,

        // Performance
        float tickDurationMs,     // last tick duration
        float avgTickDurationMs   // rolling 20-tick average
    ) {}

    /** Render in top-left corner, monospace font, semi-transparent background */
    public void render(DrawContext context, HudData data) {
        // Line format:
        // [SKILL] follow | prog=0.8 | 342t/INF | MOVE+LOOK@PLAYER_CMD
        // [NAV]   dest=123,64,456 | path=12.3 | stuck=0
        // [PLAN]  idle | lat=0ms | fail=NONE | replan=NONE
        // [SAFE]  ok | throttle=N
        // [INV]   free=24 | rsv=0
        // [PERF]  tick=0.3ms | avg=0.4ms
    }
}
```

Update frequency: HudData packet sent every 5 ticks (250ms). Rendering happens every client frame using cached data. Network packet is small (~200 bytes).

### 4.3 Local Behavior Tree (Priority 5)

```java
package dev.aicompanion.mod.ai;

/**
 * Tick-based behavior nodes for idle/reactive behaviors.
 * NO LLM calls. Pure local logic.
 * Runs through ControlArbiter at IDLE or EMOTE priority.
 */
public final class LocalBehaviorTree {

    /** A behavior node */
    public interface BehaviorNode {
        /** Check if this behavior should activate. Called every N ticks. */
        boolean shouldActivate(CompanionEntity companion, HotState state);

        /** Create the skill to execute this behavior */
        Skill createSkill(CompanionEntity companion);

        /** Priority for ControlArbiter */
        ControlArbiter.Priority priority();
    }

    // ── Registered behaviors, evaluated in order ──

    private final List<BehaviorNode> behaviors = List.of(
        new EatWhenHungry(),        // hunger < 8 -> eat, REACTIVE
        new FleeFromDanger(),       // hostile within 4 blocks -> flee, SAFETY
        new LookAtOwner(),          // idle + owner nearby -> look, IDLE
        new StepAside(),            // blocking doorway -> step, IDLE
        new WanderHomeRadius(),     // idle 30s+ -> wander within 8 blocks, IDLE
        new SitNearCampfire(),      // idle + campfire nearby + night -> sit, IDLE
        new ShelterFromRain(),      // raining + no roof -> find shelter, IDLE
        new InspectBlock(),         // idle + new block type nearby -> look at it, EMOTE
        new AdmireAnimal(),         // idle + baby animal nearby -> face it, EMOTE
        new LightDarkSpot(),        // dark area nearby + has torch -> place, IDLE
        new MorningGreet(),         // day transition -> speech, EMOTE
        new CelebrateSuccess()      // skill just succeeded -> particle, EMOTE
    );

    /** Called every 10 ticks from CompanionBrainV2 */
    public void evaluate(CompanionEntity companion, HotState state, ControlArbiter arbiter) {
        for (BehaviorNode node : behaviors) {
            if (node.shouldActivate(companion, state)) {
                Skill skill = node.createSkill(companion);
                if (arbiter.tryAcquire(skill, node.priority(), companion.getWorld().getTime())) {
                    return; // first match wins
                }
            }
        }
    }
}
```

### 4.4 ScanArea Split (Priority 6)

Replace the monolithic `ScanAreaSkill` with discrete observers:

```java
package dev.aicompanion.mod.observation;

public interface EnvironmentObserver {
    /** Unique observer ID */
    String id();

    /** How often to run (in ticks) */
    int interval();

    /** Perform observation. Returns null if nothing notable. */
    ObservationResult observe(CompanionEntity companion);
}

public record ObservationResult(
    String type,           // "threat", "resource", "structure", "animal", "portal"
    String description,    // "creeper at 5 blocks north"
    int priority,          // 0-10, higher = more urgent
    BlockPos location
) {}

// Implementations:
public final class ThreatObserver implements EnvironmentObserver { ... }     // 10 ticks
public final class ResourceObserver implements EnvironmentObserver { ... }   // 40 ticks
public final class StructureObserver implements EnvironmentObserver { ... }  // 60 ticks
public final class AnimalObserver implements EnvironmentObserver { ... }     // 40 ticks
public final class LightObserver implements EnvironmentObserver { ... }      // 60 ticks
public final class PortalObserver implements EnvironmentObserver { ... }     // 100 ticks

/**
 * Runs all observers on their individual schedules.
 * Results are cached and available to HotState, TaskPlanner, and LocalBehaviorTree.
 */
public final class ObserverHub {
    private final List<EnvironmentObserver> observers;
    private final Map<String, ObservationResult> latestResults = new HashMap<>();

    public void tick(CompanionEntity companion, long worldTick) {
        for (var obs : observers) {
            if (worldTick % obs.interval() == 0) {
                ObservationResult result = obs.observe(companion);
                if (result != null) {
                    latestResults.put(obs.id(), result);
                } else {
                    latestResults.remove(obs.id());
                }
            }
        }
    }

    public List<ObservationResult> getActiveObservations() {
        return List.copyOf(latestResults.values());
    }

    public boolean hasThreats() {
        return latestResults.values().stream()
            .anyMatch(r -> "threat".equals(r.type()));
    }
}
```

### 4.5 ReplanPolicy (Priority 6)

```java
package dev.aicompanion.mod.skill;

public enum ReplanReason {
    COMPLETED_STEP,         // normal: step done, next step
    STUCK,                  // skill progress stalled for N ticks
    RESOURCE_MISSING,       // precondition failed mid-plan
    PLAYER_INTERRUPTED,     // player gave new command
    THREAT_ESCALATED,       // new high-priority threat
    TARGET_INVALIDATED,     // target entity died/despawned
    TIMEOUT                 // skill timed out
}

public final class ReplanPolicy {
    private static final int DEFAULT_COOLDOWN_TICKS = 60;  // 3 seconds
    private static final int MAX_REPLANS_PER_MINUTE = 5;

    private final Map<ReplanReason, Long> lastReplanTick = new EnumMap<>(ReplanReason.class);
    private int replanCountThisMinute;
    private long minuteStartTick;

    /**
     * Should we replan?
     * @return true if replan is allowed, false if suppressed (cooldown / rate limit)
     */
    public boolean shouldReplan(ReplanReason reason, long currentTick) {
        // PLAYER_INTERRUPTED always allowed
        if (reason == ReplanReason.PLAYER_INTERRUPTED) return true;

        // THREAT_ESCALATED: 20 tick cooldown
        // COMPLETED_STEP: 10 tick cooldown
        // STUCK: 60 tick cooldown
        // RESOURCE_MISSING: 100 tick cooldown (avoids thrashing)
        // TIMEOUT: 40 tick cooldown

        int cooldown = switch (reason) {
            case COMPLETED_STEP -> 10;
            case THREAT_ESCALATED -> 20;
            case TIMEOUT -> 40;
            case STUCK -> 60;
            case RESOURCE_MISSING -> 100;
            default -> DEFAULT_COOLDOWN_TICKS;
        };

        Long last = lastReplanTick.get(reason);
        if (last != null && currentTick - last < cooldown) {
            return false; // cooldown active
        }

        // Global rate limit
        if (currentTick - minuteStartTick > 1200) {
            minuteStartTick = currentTick;
            replanCountThisMinute = 0;
        }
        if (replanCountThisMinute >= MAX_REPLANS_PER_MINUTE) {
            return false;
        }

        lastReplanTick.put(reason, currentTick);
        replanCountThisMinute++;
        return true;
    }

    /** Same-skill repeat suppression */
    private String lastReplanSkill;
    private int sameSkillReplanCount;

    public boolean isRepeatSuppressed(String skillName) {
        if (skillName.equals(lastReplanSkill)) {
            sameSkillReplanCount++;
            return sameSkillReplanCount > 3; // suppress after 3 consecutive same-skill replans
        }
        lastReplanSkill = skillName;
        sameSkillReplanCount = 0;
        return false;
    }
}
```

### 4.6 Safety Post-Check (Priority 6)

```java
package dev.aicompanion.mod.ai;

/**
 * Extension to CompanionSafetySystem.
 * Called AFTER each skill tick to validate the result.
 */
public final class SafetyPostCheck {

    /**
     * Validate a skill result after execution.
     * Can modify or reject the result.
     */
    public SkillResult validatePostAction(
            CompanionEntity companion,
            Skill skill,
            SkillResult result) {

        // 1. Check if companion moved outside boundary
        if (isOutOfBounds(companion)) {
            skill.cancel();
            return SkillResult.failed("out_of_bounds");
        }

        // 2. Check if companion damaged a protected area
        if (antiGriefViolation(companion)) {
            skill.cancel();
            return SkillResult.failed("grief_detected");
        }

        // 3. Check performance impact
        if (tickBudgetExceeded()) {
            // Don't fail, but mark for throttling
            companion.getBrain().getSafetySystem().requestThrottle();
        }

        return result; // pass through unchanged
    }

    /**
     * Called after a skill fully completes (SUCCESS or FAILED).
     * Records outcomes for learning and rollback decisions.
     */
    public void finalizeResult(
            CompanionEntity companion,
            Skill skill,
            SkillResult result) {

        // Record to memory with failure code
        String summary = skill.manifest().name() + ":" + result.status();
        if (result.status() == SkillResult.Status.FAILED) {
            summary += ":" + result.summary();
        }
        companion.getMemorySystem().record(
            MemoryEventType.ACTION_OUTCOME,
            summary,
            result.status() == SkillResult.Status.SUCCESS ? 3 : 5,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );

        // If failed with PROTECTED_BLOCK, add to rollback system
        if (result.summary() != null && result.summary().contains("PROTECTED_BLOCK")) {
            companion.getBrain().getSafetySystem().getRollbackSystem()
                .markForRollback(companion.getBlockPos());
        }
    }
}
```

## 5. Tick Loop Redesign

The current tick loop (`CompanionBrain.tickServer()`) runs 100+ subsystems across 20 phases. The V2 tick loop is dramatically simplified:

```java
public final class CompanionBrainV2 {

    private final CompanionSafetySystem safetySystem;
    private final ControlArbiter controlArbiter;
    private final SkillExecutorV2 skillExecutor;
    private final CommandIntentRouter commandRouter;
    private final TaskPlanner taskPlanner;
    private final DialogueGenerator dialogueGenerator;
    private final LocalBehaviorTree localBehaviorTree;
    private final ObserverHub observerHub;
    private final ReplanPolicy replanPolicy;
    private final SafetyPostCheck safetyPostCheck;
    private final CompanionLifecycleManager lifecycleManager;

    // Cached state
    private HotState cachedHotState;

    public void tickServer(CompanionEntity companion) {
        long tickStart = System.nanoTime();
        long worldTick = companion.getWorld().getTime();

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 0: SAFETY PRE-CHECK  (every tick)    ║
        // ╚══════════════════════════════════════════════╝
        if (!safetySystem.validatePreTick(companion)) {
            safetySystem.recordTickDuration(System.nanoTime() - tickStart);
            return;
        }

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 1: COLLECT HOT STATE  (every tick)   ║
        // ╚══════════════════════════════════════════════╝
        cachedHotState = HotState.capture(companion);

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 2: OBSERVERS  (staggered)            ║
        // ╚══════════════════════════════════════════════╝
        observerHub.tick(companion, worldTick);

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 3: SKILL EXECUTION  (every tick)     ║
        // ║  Tick all active skills via ControlArbiter   ║
        // ╚══════════════════════════════════════════════╝
        for (Skill skill : controlArbiter.activeSkills()) {
            SkillResult result = skill.tick(companion);

            // Post-check
            result = safetyPostCheck.validatePostAction(companion, skill, result);

            switch (result.status()) {
                case RUNNING -> { /* continue */ }
                case SUCCESS, FAILED, INTERRUPTED -> {
                    controlArbiter.release(skill);
                    safetyPostCheck.finalizeResult(companion, skill, result);
                    handleSkillCompletion(companion, skill, result, worldTick);
                }
            }
        }

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 4: PENDING PLAN CHECK  (every tick)  ║
        // ╚══════════════════════════════════════════════╝
        taskPlanner.tickPendingPlan(companion, controlArbiter);

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 5: LOCAL BEHAVIORS  (every 10 ticks) ║
        // ╚══════════════════════════════════════════════╝
        if (worldTick % 10 == 0) {
            localBehaviorTree.evaluate(companion, cachedHotState, controlArbiter);
        }

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 6: DIALOGUE DELIVERY  (every tick)   ║
        // ╚══════════════════════════════════════════════╝
        dialogueGenerator.tickPendingSpeech(companion);

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 7: LIFECYCLE  (every 20 ticks)       ║
        // ╚══════════════════════════════════════════════╝
        if (worldTick % 20 == 0) {
            lifecycleManager.tick(companion);
        }

        // ╔══════════════════════════════════════════════╗
        // ║  PHASE 8: SAFETY POST + PERF RECORD         ║
        // ╚══════════════════════════════════════════════╝
        safetySystem.recordTickDuration(System.nanoTime() - tickStart);
    }

    private void handleSkillCompletion(
            CompanionEntity companion, Skill skill,
            SkillResult result, long worldTick) {

        ReplanReason reason = switch (result.status()) {
            case SUCCESS -> ReplanReason.COMPLETED_STEP;
            case FAILED -> result.summary().contains("timeout")
                ? ReplanReason.TIMEOUT
                : ReplanReason.STUCK;
            case INTERRUPTED -> ReplanReason.PLAYER_INTERRUPTED;
            default -> null;
        };

        if (reason != null && replanPolicy.shouldReplan(reason, worldTick)
                && !replanPolicy.isRepeatSuppressed(skill.manifest().name())) {
            taskPlanner.replan(companion, result, reason);
        }
    }

    /** Called by chat handler when player sends a message */
    public void handlePlayerInput(CompanionEntity companion,
                                   ServerPlayerEntity player, String message) {
        // Step 1: Try fast path
        CommandIntentRouter.RouteResult fast = commandRouter.tryRoute(message, companion);
        if (fast != null) {
            Skill skill = fast.skill();
            if (controlArbiter.tryAcquire(skill, ControlArbiter.Priority.PLAYER_CMD,
                    companion.getWorld().getTime())) {
                // Schedule ack speech (async, non-blocking)
                dialogueGenerator.generateAck(fast.speechKey(), companion);
                return;
            }
        }

        // Step 2: Fall through to LLM planner
        taskPlanner.plan(companion, message);
    }
}
```

**Key differences from current tick loop:**

| Aspect | Current (CompanionBrain) | V2 (CompanionBrainV2) |
|--------|--------------------------|------------------------|
| Subsystem count | ~100+ fields, 20 phases | ~10 components |
| Skills per tick | 1 (single executor) | N concurrent (lane-based) |
| Observer pattern | Each detector is a separate class ticked individually | ObserverHub with staggered schedules |
| Safety | Pre-check only | Pre + post + finalize |
| State for LLM | Full buildStateJson every call | Hot (always) / Cold (on demand) |
| Input routing | Everything goes to LLM | Fast path for known commands |
| Replan | Unconditional on every completion | Reason-based with cooldown |
| Idle behavior | LLM-dependent (AutonomousBehaviorController) | Local behavior tree (no LLM) |

## 6. LLM Interaction Redesign

### When LLM is called

| Scenario | LLM Called? | Input | Output | Latency |
|----------|------------|-------|--------|---------|
| "따라와" / "follow me" | NO | - | - | 0ms |
| "멈춰" / "stop" | NO | - | - | 0ms |
| "나무 캐" / "mine wood" | NO (if prefix-route works) or YES | HotState | {skill, args, speech} | 0ms or ~500ms |
| "철곡괭이 만들어서 따라와" | YES | HotState + ColdContext | {steps[], speech} | ~800ms |
| "오늘 어때?" (conversation) | YES | ColdContext | {skill:"say", speech} | ~600ms |
| Replan on completion | YES | HotState + last_result | {skill, args} | ~400ms |
| Autonomous idle decision | YES (local ollama) | HotState | {skill, args} | ~200ms |
| Proactive speech | YES | ColdContext | speech only | ~500ms |

### LLM Client Abstraction

```java
package dev.aicompanion.mod.skill;

import java.util.concurrent.CompletableFuture;

/**
 * Unified LLM client. Supports OpenAI and Claude.
 * All calls are async (CompletableFuture).
 * Supports SSE streaming for early speech extraction.
 */
public interface LlmClient {
    /** Send request and get full response */
    CompletableFuture<String> requestAsync(String systemPrompt, String userContent);

    /** Send request with streaming, calling speechCallback when speech field is detected */
    CompletableFuture<String> requestStreamingAsync(
        String systemPrompt, String userContent,
        java.util.function.Consumer<String> speechCallback);
}
```

Two implementations: `OpenAiLlmClient` and `ClaudeLlmClient`, selected by `LlmProviderConfig`.

## 7. Migration Plan

### What stays (no changes needed):
- All 44 skill implementations in `dev.aicompanion.mod.skill.impl.*` -- they just need to add `manifest()` method
- `CompanionSafetySystem` (pre-check logic) -- extended with post-check
- `RegistryLexicon` (Korean/English name resolution)
- `SseStreamParser` (SSE streaming)
- `MemorySystem`, `RelationshipState`, emotion/personality systems
- `CompanionEntity` as PathAwareEntity with NBT persistence
- `LlmProviderConfig` (OpenAI/Claude selection)

### What changes:

**Step 1: SkillManifest (non-breaking)**
1. Add `SkillManifest` record and supporting types to `dev.aicompanion.mod.skill`
2. Add default `manifest()` method to `Skill` interface returning a generic manifest
3. Gradually add proper manifests to each of the 44 skill impls

**Step 2: ControlArbiter (requires SkillExecutor refactor)**
1. Create `ControlArbiter` in `dev.aicompanion.mod.skill`
2. Modify `SkillExecutorV2` to use ControlArbiter for lane management
3. Support multiple concurrent skills
4. Wire into CompanionBrainV2

**Step 3: Hot/Cold State Split (requires SkillPlanner refactor)**
1. Create `HotState` and `ColdContext` records
2. Modify `buildStateJson()` in SkillPlanner to use HotState
3. Add ColdContext collection as separate method

**Step 4: CommandIntentRouter (new, additive)**
1. Create `CommandIntentRouter`
2. Wire into CompanionBrainV2.handlePlayerInput() BEFORE SkillPlanner
3. Existing SkillPlanner becomes the fallback

**Step 5: TaskPlanner (refactor of SkillPlanner)**
1. Rename/refactor `SkillPlanner` to `TaskPlanner`
2. Add multi-step plan parsing
3. Add plan validation against SkillManifest preconditions
4. Integrate ReplanPolicy

**Step 6: DialogueGenerator (new, additive)**
1. Extract speech delivery from SkillPlanner into DialogueGenerator
2. Add template-based ack for fast-path commands
3. Add async LLM dialogue generation

**Step 7: CompanionBrainV2 (major refactor)**
1. Create new CompanionBrainV2 alongside existing CompanionBrain
2. Move the 100+ subsystem fields into either:
   - ObserverHub (for environmental detectors)
   - LocalBehaviorTree (for idle behaviors)
   - Remove (for subsystems that duplicate skill functionality)
3. Switch CompanionEntity.mobTick() to call brainV2.tickServer()

**Step 8: ObserverHub (consolidation)**
1. Create ObserverHub with unified EnvironmentObserver interface
2. Migrate ~40 detector classes into 6 observers (ThreatObserver absorbs CreeperProximityAlert, HostileGroupDetector, etc.)
3. Remove individual detector fields from brain

**Step 9: LocalBehaviorTree (replacement)**
1. Replace AutonomousBehaviorController (local LLM) with LocalBehaviorTree
2. Keep local LLM as optional enhancement for truly creative idle decisions
3. 12 behavior nodes for deterministic reactive behaviors

**Step 10: Developer HUD + Lifecycle + Post-check**
1. Add dev HUD networking and client rendering
2. Add CompanionLifecycleManager to CompanionEntity
3. Add SafetyPostCheck to tick loop

### Migration order (dependencies):

```
Step 1 (SkillManifest)           ← no dependencies
    ↓
Step 2 (ControlArbiter)          ← requires Step 1
    ↓
Step 3 (Hot/Cold State)          ← independent
    ↓
Step 4 (CommandIntentRouter)     ← independent
    ↓
Step 5 (TaskPlanner)             ← requires Step 1, 3
    ↓
Step 6 (DialogueGenerator)       ← requires Step 3
    ↓
Step 7 (CompanionBrainV2)        ← requires Steps 1-6
    ↓
Step 8 (ObserverHub)             ← requires Step 7
    ↓
Step 9 (LocalBehaviorTree)       ← requires Steps 2, 7
    ↓
Step 10 (HUD + Lifecycle + Safety) ← requires Step 7
```

Steps 1, 3, and 4 can be done in parallel. Steps 5 and 6 can be done in parallel after Step 3.

### Critical Files for Implementation
- `/home/hyebi/ai/src/main/java/dev/aicompanion/mod/skill/Skill.java` - Must be extended with manifest() method; foundation for the entire SkillManifest system
- `/home/hyebi/ai/src/main/java/dev/aicompanion/mod/skill/SkillExecutor.java` - Must be refactored to SkillExecutorV2 with ControlArbiter integration and multi-skill support
- `/home/hyebi/ai/src/main/java/dev/aicompanion/mod/skill/SkillPlanner.java` - Must be split into TaskPlanner (action) + DialogueGenerator (speech) + CommandIntentRouter (fast path)
- `/home/hyebi/ai/src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` - The 11000+ line monolith that must be replaced with CompanionBrainV2; contains the tick loop and all 100+ subsystem fields
- `/home/hyebi/ai/src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java` - Entry point (mobTick -> brain.tickServer); must be updated to use CompanionBrainV2 and CompanionLifecycleManager