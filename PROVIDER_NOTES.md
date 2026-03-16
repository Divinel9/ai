# Provider Notes

## Dialogue Provider Hook
- Current interpreter stack uses `NaturalLanguageInterpreter` with `OpenAiDialogueModelClient`.
- Configure the provider with:
  - `OPENAI_API_KEY`
  - optional `OPENAI_MODEL` (default: `gpt-4o-mini`)
  - optional `OPENAI_BASE_URL` (default: `https://api.openai.com/v1`)
- The OpenAI client sends:
  - player message
  - recent memory snapshot
  - perception snapshot
  - behavior state
  - habit profile
  - relationship state
- The provider must return normalized structured intent JSON so behavior state remains deterministic.
- If the provider is unavailable or credentials are missing, the system automatically falls back to Korean heuristics and the rule-based interpreter.
- Runtime hardening in the current client also:
  - logs once when `OPENAI_API_KEY` is missing
  - logs once when the OpenAI interpreter becomes active
  - strips fenced code blocks from model output before JSON parsing
  - accepts a few intent aliases such as `attack -> combat`, `collect -> gather`, `construct -> build`

## Voice Provider Hook
- `AiCompanionMod.VOICE_SYSTEM` currently points to `NoOpVoiceSystem`.
- Replace it with a `VoiceSystem` implementation that supplies:
  - `SpeechToTextProvider`
  - `TextToSpeechProvider`
  - `VoicePlaybackAdapter`
- `queueReply(...)` is already called from the dialogue pipeline, so provider integration does not require refactoring the chat flow.

## Profile Sync
- The profile screen is currently a local client scaffold.
- To make it authoritative, add a server-to-client payload carrying:
  - relationship state
  - habit profile
  - behavior settings
  - current directive

## Build / Gather / Combat Limits
- Gather, build, and combat controllers are prototype implementations meant to keep the mod runnable.
- They should be upgraded with:
  - proper inventory/tool tracking
  - path-aware block interaction
  - equipment selection
  - robust resource accounting
## 2026-03-10 Voice Provider Runtime

- OpenAI STT is wired through `/audio/transcriptions`.
- OpenAI TTS is wired through `/audio/speech`.
- Client `V` uploads microphone capture as WAV to the server runtime.
- Client `P` opens a transcript-text submission screen that routes into the same brain.
- TTS playback currently uses WAV playback on the client after server-side synthesis.
