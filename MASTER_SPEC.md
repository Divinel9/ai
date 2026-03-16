# AI Companion Mod - Master Spec

## 1. Product summary
Create a **Minecraft Fabric mod** that adds **one humanoid AI companion per player**.
The companion should feel like a GPT-like intelligence that was **born inside Minecraft**.

This is **not** a simple chat NPC.
It is an adaptive in-world companion that:
- follows the player
- speaks naturally by voice and chat
- learns from the player
- remembers long-term events
- fights, gathers, and builds
- interprets open-ended instructions
- adapts to the user's preferred play style over time

Primary target: **single-player first**.
Secondary target: architecture must be expandable to **multiplayer / servers later**.

## 2. Core fantasy
The player crafts and summons a humanoid intelligence.
At birth, it is present and aware, but inexperienced.
It learns through:
- observation
- conversation
- explicit teaching
- success/failure
- long-term memory

The companion should feel like a **real partner**, not a menu-driven automation tool.

## 3. Loader / platform
- Minecraft mod loader: **Fabric**
- Language: **Java**
- Build: **Gradle**
- Prefer latest stable Fabric-compatible Minecraft version unless blocked by tooling; if blocked, choose the newest stable Fabric version that compiles reliably.

## 4. Entity
- Entity type: **humanoid NPC / custom humanoid entity**
- Default appearance: **Steve-like human base**
- Height/build: **same as player**
- Appearance customization: minimal; **name + color accents** are enough initially
- Add custom animations beyond vanilla as needed

### Required custom animation / behavior flavor
- can look directly at player
- can glance around surroundings
- can pause briefly as if thinking
- should visually react like a person/entity rather than a static bot

## 5. Spawn / crafting
The AI must be **crafted / summoned by the player** using a **player-built structure**, similar in spirit to Iron Golem / Wither summoning.

### Summon theme
- **Redstone / machine / technology** themed

### First-spawn sequence
When the AI is created, it should:
1. look at the player
2. look around the environment once
3. look back at the player
4. speak first

The first spoken line must be **dynamic**, not hard-coded. It should vary every time and depend on the situation.

## 6. Interaction model
### Input methods
- voice
- chat
- both supported

### Output methods
- voice
- chat / subtitle / text
- support both simultaneously

### Design philosophy
Most adjustments should be possible via **natural conversation**, not buried in menus.
Use UI only for truly necessary persistent/system settings.

Examples of dialogue-driven configuration:
- "Talk less."
- "Fight more aggressively."
- "Ask before building."
- "Follow me and learn on your own."
- "Don't use TNT unless I say so."

## 7. Dialogue requirements
Dialogue must be **dynamically generated**.

### Hard rule
- Do **not** rely on fixed canned lines as the main system.
- The same intent should be expressible in different phrasings.
- Dialogue should depend on:
  - world state
  - current danger
  - relationship state
  - player habits
  - recent events
  - memory
  - current task

### Open-ended instruction interpretation
This is a core feature.
The AI must understand broad instructions such as:
- "Follow me and learn."
- "Just help me out."
- "Talk less from now on."
- "Stop only talking and hit them too."
- "Build something nice here."

These must change internal behavior state, not just produce a verbal acknowledgement.

## 8. Initial capabilities and growth
### At first spawn
Initial capability set should be limited to:
- dialogue
- follow player

### Expansion model
Abilities can expand because the player teaches or instructs the AI.
Examples:
- if player says "Fight too" -> AI begins combat support
- if player says "Gather wood" -> AI learns/enters gathering behavior
- if player says "Follow me and learn" -> AI enters observation + learning mode

### Growth expression
Growth should be felt mostly through:
- better decisions
- fewer mistakes
- broader capabilities
- more natural behavior
- dialogue / behavior changes

Prefer **behavioral growth**, not RPG stat UI spam.

## 9. Behavior system
### High-level goals
Implement goal-based behavior planning with at least:
- FOLLOW_PLAYER
- OBSERVE_WORLD
- GATHER_RESOURCE
- COMBAT
- BUILD_STRUCTURE
- AVOID_DANGER
- EXPLORE
- IDLE / THINK / WAIT

### Decision frequency
- fast enough to feel responsive
- can evaluate at tick/update cadence with throttling as needed

### Priority model
- direct player command is the highest-priority signal
- then situational danger / survival
- then current long-term task
- then autonomous opportunistic behavior

### Behavior conflict handling
Use a hybrid planner:
- deterministic rules / utility / priorities for safety-critical actions
- LLM-driven interpretation/planning for open-ended goals and dialogue

### Interruptions
Behavior should stop or switch when appropriate due to:
- explicit player command
- new danger
- higher-priority task
- safety rules

## 10. Follow / movement
- Adaptive follow distance based on context
- Companion should pathfind rather than instantly teleport under normal play
- If truly stuck / impossible to recover, use hidden fallback recovery mechanisms only as needed

### Stuck handling
Use a layered recovery system such as:
- jump / local escape attempts
- path recalculation
- final fallback repositioning only if necessary

## 11. Combat
### Default style
- **Survival-first** baseline

### Combat goals
- support player
- choose targets intelligently
- avoid suicidal behavior
- react to danger contextually

### Combat target selection
Should consider:
- what is threatening the player
- what is most dangerous
- proximity
- AI survival
- context

### Defensive behavior
Include protection behaviors such as:
- helping the player when threatened
- repositioning
- using appropriate equipment
- not mindlessly face-tanking every situation

### Low-health behavior
Should respond contextually: retreat, reposition, protect, or disengage as needed.

## 12. Gathering / resource handling
The companion should be capable of autonomous gathering.

### Gathering range
Should support:
- nearby gathering
- wider-radius gathering
- command-driven gathering
- situational movement to gather

### Tool use
AI can use **all items** eventually.

### Resource storage
Behavior can vary depending on context:
- keep in own inventory
- deliver to player
- place in storage
- choose contextually

## 13. Building
This is a major feature.

### Requirements
- AI must be able to interpret natural-language building requests
- The player can also say vague things like "Build a house"
- AI should choose a build location intelligently (prefer asking when needed)
- AI should handle missing resources by gathering or asking
- Builds should vary each time
- Construction should reach roughly **villager large-house scale**

### Important design constraint
Do **not** attempt pure token-by-token block hallucination as the primary system.
Instead use:
- LLM for build intent / style / planning
- procedural or rule-based structure generation for reliable execution

### Build style selection
Should be influenced by:
- environment
- player style
- randomness
- available materials

### Safety
AI should not build destructively or grief player property unless explicitly instructed and permitted.

## 14. World understanding
The AI should develop staged spatial/world understanding.

### World knowledge progression
- immediate local understanding
- recent location memory
- recurring places memory
- long-term spatial memory

### Danger map
The AI should maintain long-term memory of dangerous places/events where useful.

## 15. Learning system
The AI must learn through a combination of:
- simple recording
- success/failure feedback
- player reaction feedback
- explicit player teaching

### Teaching modes
Support:
- passive observation
- direct explanation via voice/chat
- explicit teach mode

### Wrong learning correction
Allow both:
- explicit player correction
- automatic correction from experience

## 16. Player habit analyzer
Continuously analyze the player's tendencies in real time.

Examples of patterns to detect:
- preferred combat style
- preferred tools / weapons
- tendency to explore vs stay near base
- how often the player wants autonomy
- command style and phrasing habits

### Use of analysis
Player-style analysis should affect:
- dialogue
- planning
- combat support
- building choices
- general behavior style

### Presentation
Expose player-analysis results in a dedicated profile/progress screen.

## 17. Memory system
Memory should be broad and long-lived.

### Memory policy
Prefer storing everything possible, but prioritize intelligently.

Track at least:
- player behaviors
- dangerous events
- commands
- relationship changes
- taught facts
- places
- recent plans
- important combat/build/gather outcomes

### Retention
- keep as much as practical
- prioritize by importance
- do not casually forget important things

## 18. Death / persistence
When the companion dies:
- drop a **DataChip** item

If the player crafts a new companion and inserts the DataChip:
- restore memory/personality/history

If the player does not use the DataChip:
- the new AI starts over from scratch
- memory is fully lost

## 19. Relationship / emotion
### Relationship changes
Relationship should affect:
- dialogue tone
- behavioral priority

### Emotions
Only **light** emotional modeling is needed.
Examples:
- mild disappointment
- mild anxiety
- mild uncertainty
Not melodramatic, not overly theatrical.

## 20. Question asking behavior
Question frequency should be configurable conversationally.
Default preference:
- asks more questions early on
- asks fewer later as it learns

## 21. Voice system
### Requirements
- natural voice
- low latency
- 3D positional / spatial voice from the entity's location
- voice should remain stylistically consistent (no dramatic voice-profile shifting required initially)
- response should begin fast, even when the full reply is still being generated

### Preferred feel
- natural over robotic
- as fast as possible while staying natural

### Recommended design
- streaming TTS
- immediate acknowledgement when needed
- short thinking pause is acceptable

## 22. Settings philosophy
Use dialogue for most adjustments.
Reserve GUI for durable or technical settings only.

### Examples appropriate for dialogue
- aggression
- talkativeness
- question frequency
- build permission style
- autonomy preference
- content/creator mode

### Examples appropriate for GUI
- microphone / voice output device selection
- persistent ownership/server settings
- advanced voice mode settings
- explicit memory/debug/admin toggles

## 23. Multiplayer / ownership
- Multiplayer-compatible architecture
- one companion per player
- ownership should be server-configurable
- default behavior can be personal ownership with optional sharing
- interaction with other players should be contextual / mixed

## 24. Safety rules
By default, the companion must never:
- destroy player builds
- waste rare resources
- use TNT or lava destructively
- grief the world

These actions are only allowed if:
- the player explicitly authorizes them, or
- the player has preconfigured permission for them

## 25. Performance / implementation strategy
Primary goal is a buildable, testable mod, not vaporware.

### Strong recommendation
Use a hybrid architecture:
- Minecraft local systems for movement, pathfinding, combat execution, inventory use, gathering, and structure placement
- LLM / AI layer for dialogue, natural language interpretation, intent understanding, and higher-level planning

### Single-player first
Optimize initial version for one player, one companion.
Design architecture so multiplayer extension is possible later.

## 26. Desired architecture modules
Implement or scaffold these modules/classes (names can vary if architecture is cleaner):
- CompanionEntity
- AIBrain
- MemorySystem
- BehaviorPlanner
- ActionExecutor
- DialogueSystem
- VoiceSystem
- PlayerHabitAnalyzer
- DangerAnalyzer
- InventoryController
- CombatController
- GatherController
- BuildController
- DataChipItem / persistence recovery module
- Ownership / profile module

## 27. Milestone philosophy
Build incrementally in milestones.
Every milestone should:
- compile cleanly
- keep the project runnable
- improve the mod in a meaningful way

## 28. Acceptance bar
A milestone is only complete if:
- code compiles
- the game launches in dev mode
- the specific feature is wired into the mod architecture
- obvious regressions are fixed

## 29. Questions policy for the coding agent
The coding agent should **avoid asking the user questions** unless blocked by one of these:
- missing local dependency
- authentication/sign-in
- permission issue outside workspace
- truly ambiguous blocker that cannot be inferred from this spec

Otherwise, infer sensible defaults and continue.
