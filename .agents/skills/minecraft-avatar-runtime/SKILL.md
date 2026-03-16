---
name: minecraft-avatar-runtime
description: Use this when the task is to make a Minecraft companion feel embodied in-world, wire dialogue to actual game actions, expose hidden dig/mining capabilities, add voice/runtime APIs, or scaffold a desktop agent harness for Minecraft control.
---

# Purpose

Turn an LLM-backed Minecraft companion from "chatting NPC" into a more embodied in-world agent.

# Use this skill when

- The task mentions Minecraft, Fabric, companion, avatar, NPC, embodiment, in-world GPT, voice, STT, TTS, mining, digging, gathering, building, combat, or desktop control.
- The repo already has a game runtime and the model must be grounded to what the runtime can actually do.
- The user wants Codex to read repo-local instructions and keep iterating without re-explaining the project each run.

# Do not use this skill when

- The task is generic Java cleanup unrelated to Minecraft runtime embodiment.
- The task is only about prose/docs and does not change runtime behavior.

# Workflow

1. Audit the current runtime path first.
   - Find chat entrypoint.
   - Find LLM client.
   - Find intent schema / parser / executor.
   - Find controllers for combat, gather, build, dig, inventory, voice.

2. List "already implemented but not exposed" capabilities.
   - In this kind of repo, check for enums/controllers that the prompt/schema do not mention.
   - Expose those capabilities end-to-end before adding new systems.

3. Tighten grounding.
   - System prompt must only mention real executors.
   - Output schema must reject impossible actions.
   - Dialogue must describe intent / next step, not fake completion.

4. Prefer these implementation stages.
   - Stage A: surface existing hidden capabilities (for example dig).
   - Stage B: migrate model integration to modern OpenAI APIs.
   - Stage C: add audio capture/transcription/playback.
   - Stage D: add desktop/computer-use harness only if the mod route is insufficient.

5. Validate.
   - Build/test if possible.
   - If a blocker is packaging-related (for example missing Gradle wrapper jar), document it clearly.

# Quality bar

- Keep Korean-first player-facing output.
- Preserve survival-grounded behavior.
- Minimize hardcoded phrase matching.
- Prefer schema + executor alignment over freeform prompting.
- Never claim an action succeeded unless the runtime side confirmed it.
