---
name: minecraft-omni-interaction
description: Use this skill when expanding the AI companion so it can understand broad natural language and map it to real Minecraft interactions across movement, combat, breaking, building, inventory, crafting, farming, animal handling, trading, transport, portals, utility blocks, memory, and task control. Do not use for tiny copy-only edits.
---

Read these in order:

1. `references/OMNI_INTERACTION_MASTER_SPEC_KR.md`
2. `assets/interaction_catalog.json`
3. `assets/nlu_golden_set_kr.json`

Mandatory rules for this repo task:

- Keep the existing Fabric 1.21.4 mod structure unless there is a strong technical reason not to.
- Prefer registry-driven and family-driven generalization over hardcoded one-off keywords.
- Expand prompt/schema/runtime/tests together; never widen natural-language promises without a matching executor or explicit unsupported path.
- Preserve existing follow/wait/observe/combat/gather/build/dig behavior.
- Use a task queue and canonical action schema instead of piling more ad-hoc directives into a single enum.
- If a domain cannot be fully automated yet, make it parseable and explicitly return clarification or unsupported status instead of pretending it worked.
- Update tests with the supplied golden set.
