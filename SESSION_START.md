# SESSION_START — 새 세션 시작 시 읽을 파일

## 이 프로젝트란?

마인크래프트 Fabric Mod (MC 1.21.4, Java 21, Gradle)으로 만드는 **AI 동료 모드**.
플레이어가 한국어로 말하면 NPC 동료가 이해하고 마인크래프트 세계에서 실제로 행동합니다.

## 팀 구조

| 역할 | 담당 |
|------|------|
| **팀장** (Claude Pro) | 설계, 감독, 핵심 아키텍처, 지시서 작성 |
| **CODEX1** (GPT Codex CLI) | 전투, 대화 NLU |
| **CODEX2** (GPT Codex CLI) | 채굴, 수집 |
| **CODEX3** (GPT Codex CLI) | 건축, 관찰 |
| **CODEX4** (GPT Codex CLI) | 탐색, 자율행동, 농업, 거래 |

## 진행 상황

**Phase 1~10 완료.** 빌드 통과 확인됨.

현재 단계: Phase 11 준비 중

## 필수 읽기 순서

1. `coordination/STATE.md` — 현재 완료 상태 및 소유권 맵
2. `coordination/ARCHITECTURE.md` — 전체 아키텍처 설계도
3. `coordination/VISIBLE_BACKLOG.md` — 남은 게임플레이 개선 항목

## 코덱스에게 줄 프롬프트 위치

- `05-codex1-start-prompt.txt` / `06-codex1-repeat-prompt.txt` — CODEX1 Phase 9+10
- `07-codex2-start-prompt.txt` / `08-codex2-repeat-prompt.txt` — CODEX2 Phase 9+10
- `09-codex3-start-prompt.txt` / `10-codex3-repeat-prompt.txt` — CODEX3 Phase 9+10
- `11-codex4-start-prompt.txt` / `12-codex4-repeat-prompt.txt` — CODEX4 Phase 9+10

## Gradle 빌드 명령

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel
```

## 핵심 파일 위치

| 파일 | 역할 |
|------|------|
| `src/main/java/dev/aicompanion/mod/agent/AgentLoop.java` | LLM 도구 호출 루프 |
| `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java` | LLM에 보낼 컨텍스트 JSON 생성 |
| `src/main/java/dev/aicompanion/mod/agent/tool/ToolRegistry.java` | 25개 도구 등록소 |
| `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java` | 한국어 NLU 휴리스틱 |
| `src/main/java/dev/aicompanion/mod/dialogue/ActionRegistry.java` | 인텐트 → 컨트롤러 매핑 |
| `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` | 동료 틱 루프 (메인 업데이트) |
| `prompts/agent_system_prompt.txt` | AgentLoop용 시스템 프롬프트 |

## 팀장 작업 시 주의사항

1. `ActionRegistry.java`는 팀장 소유 — 직접 수정 가능
2. `KoreanIntentHeuristics.java` 구조 변경은 팀장 — 각 코덱스는 자기 분기만 확장
3. `CompanionBrain.java`는 CODEX간 공유 — 수정 시 `// TODO(CODEX?→LEAD)` 주석 사용
4. 빌드 통과 필수: 지시서 전달 전 `./gradlew build --no-parallel` 실행

## AgentLoop 이중 경로 구조

```
플레이어 채팅
    ├─ AgentLoop (새 경로): LLM에 도구 목록 전송 → 도구 호출 실행 → 반복
    └─ AsyncDialogueOrchestrator (구 경로): KoreanIntentHeuristics → ActionRegistry → 컨트롤러
```

두 경로가 병렬로 존재. AgentLoop가 우선 실행되며, 설정에서 Claude/OpenAI API 키가 있으면 사용됨.
