# Codex Development Rules – AI Companion Mod

## Project Facts

- Spawn works.
- Follow-player works.
- Speaking/chat already works.
- These are NOT the current priorities.
- The current failure mode is spending time on dialogue polish, duplicate chat cleanup, phrasing, or extra tests without adding gameplay-visible behaviors.
- The repository already contains core systems such as:
  - CompanionBrain
  - PlannerLoop
  - CompanionPerceptionSystem
  - ActionRegistry
  - CompanionEntity
  - CombatController
  - BuildController
  - DigController
  - GatherController
  - InventoryController
  - StuckRecoveryController
  - DialogueIntentExecutor
  - SupportedCanonicalTaskCompiler
  - MemorySystem
- Prefer extending and connecting existing systems instead of creating parallel frameworks.
- There is a known Gradle/Loom cache race when build and test run in parallel. Do not run them in parallel.

## Primary Objective

Continuously increase gameplay-visible in-game capabilities.

Visible behavior in Minecraft is more important than:
- dialogue phrasing
- chat formatting
- duplicate reply cleanup
- extra test polish
- cosmetic refactors
- architecture churn
- speculative abstractions

## Critical System To Complete

Implement and strengthen a Grounded Capability Loop:

1. Perceive real game state
2. Translate command or autonomous need into a canonical task
3. Produce executable action steps
4. Execute them through concrete controllers
5. Verify the outcome from runtime state
6. Retry or recover if stuck / failed
7. Speak only truthful summaries derived from verified outcomes
8. Store relevant memory and planner state

Loop shape:

player command / autonomous need
-> perception snapshot
-> canonical task
-> executable action steps
-> runtime execution
-> outcome verification
-> retry / recovery
-> truthful dialogue summary
-> memory update

Without this loop, controllers and planners exist but visible gameplay remains weak.

## Non-Negotiable Rules

1. Every development cycle must add at least one gameplay-visible capability or meaningfully improve the reliability of one existing visible capability.
2. Do not count internal polish as progress unless it directly enables visible behavior.
3. Do not spend time on dialogue polish unless it is required for:
   - command interpretation
   - truthful post-action summaries
   - blocking execution bugs
4. Do not create duplicate planners, duplicate dialogue stacks, or duplicate action abstractions unless absolutely necessary.
5. Reuse existing classes first.
6. Fake success claims are unacceptable. The companion must only report outcomes verified from runtime state.
7. A feature is not complete unless it can be triggered in-game or through a debug command and produces visible behavior.
8. Build success alone does not count as capability progress.

## Capability Definition Of Done

A capability counts as done only if all are true:

- It can be triggered by player command, AI autonomy, or debug command
- It causes visible in-game behavior
- The action uses the real execution path, not a mock-only path
- The result is verified from runtime state
- Failure cases produce a truthful reason
- Relevant targeted tests pass
- The project builds successfully
- STATUS.md is updated with what changed and what remains

## Immediate Priority Order

1. End-to-end mining
2. End-to-end combat
3. End-to-end resource gathering
4. End-to-end building from instruction
5. Autonomous exploration
6. Reliable task chaining
7. Memory-driven adaptation

## Detailed Priority Notes

### Mining
The companion should:
- receive a mining instruction
- choose a reachable target block
- path to it
- break it
- collect the drop if possible
- verify outcome from world state and/or inventory state
- report the truthful result

### Combat
The companion should:
- identify a valid target
- approach or reposition
- attack through the real entity combat path
- verify hits / kill / abort condition
- disengage truthfully if unsafe or unreachable

### Gathering
The companion should:
- collect requested resources to a requested count when possible
- use inventory state to track progress
- stop truthfully on danger, missing tools, or no reachable targets

### Building
The companion should:
- parse a basic building instruction
- produce a minimal block placement plan
- gather or use available materials
- place blocks in the world
- verify placed blocks against the intended plan

### Exploration
The companion should:
- move to unexplored or directed locations
- avoid obvious danger
- recover when stuck
- surface truthful status updates

## Required Execution Style

For each cycle:
1. Pick the highest-priority incomplete visible capability
2. Implement the minimum end-to-end version
3. Connect it through the Grounded Capability Loop
4. Add targeted tests only for the changed behavior
5. Add or improve debug commands/logging needed to verify it
6. Build the project
7. Update STATUS.md
8. Report exact files changed, exact visible behavior added, exact remaining blocker

## Output Format For Each Work Cycle

Use this exact structure:

=== GOAL ===
(one sentence)

=== VISIBLE BEHAVIOR ADDED ===
(what the player can now actually see in-game)

=== GROUNDED EXECUTION PATH ===
(command/autonomy -> planner -> controller -> verification -> response)

=== FILES CHANGED ===
(list)

=== TESTS RUN ===
(list)

=== BUILD STATUS ===
(success/fail)

=== REMAINING BLOCKER ===
(one short paragraph)

=== NEXT HIGHEST PRIORITY ===
(one sentence)

## Forbidden Drift

Do NOT drift into:
- dialogue naturalness work
- phrasing cleanup
- duplicate chat polish
- unrelated test expansion
- broad refactors
- new abstraction layers that do not produce visible behavior

If you notice drift, stop and return to the highest-priority visible capability.