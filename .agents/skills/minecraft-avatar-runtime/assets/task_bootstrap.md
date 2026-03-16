Use this repository to build an embodied Minecraft AI companion.

Definitions:
- embodied = has an in-world entity/body, local position, limited perception, risk, pathing, and executor-confirmed actions
- natural = speaks like an in-world companion, not a debug tool
- grounded = does not claim actions or world knowledge beyond the runtime

Preferred order:
1. expose hidden runtime abilities already in code
2. migrate OpenAI integration to Responses API + structured outputs
3. add voice runtime
4. add desktop agent harness only if necessary
