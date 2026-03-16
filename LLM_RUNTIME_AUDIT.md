# LLM Runtime Audit

## 현재 실제 배선
1. 플레이어 채팅 입력
   - `src/main/java/dev/aicompanion/mod/dialogue/DialogueChatRouter.java`
   - Fabric `ServerMessageEvents.CHAT_MESSAGE`에서 동료 보유 여부와 소유권을 확인한 뒤 대화 시스템으로 전달한다.
2. 인터프리터 선택
   - `src/main/java/dev/aicompanion/mod/dialogue/NaturalLanguageInterpreter.java`
   - 우선 `OpenAiDialogueModelClient`를 호출하고, 실패하면 한국어 휴리스틱, 마지막으로 규칙 기반 해석기로 내려간다.
3. OpenAI 호출
   - `src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java`
   - 현재는 별도 요청 큐/워커 없이 서버 스레드에서 동기 HTTP 호출을 수행한다.
4. 런타임 키/설정 로딩
   - `src/main/java/dev/aicompanion/mod/dialogue/OpenAiRuntimeConfig.java`
   - `OPENAI_API_KEY`를 환경변수, 시스템 속성, `.env`, `openai.env`, `config/ai-companion.properties`에서 읽는다.
   - 게임 런타임 프로세스 기준으로 직접 읽기 때문에 쉘에서만 보이고 Minecraft 프로세스에서 안 보이는 문제를 우회한다.
5. 응답 파싱
   - `src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java`
   - `choices[0].message.content`의 plain string, fenced JSON, content-part array를 파싱해 `DialogueIntent`로 변환한다.
6. 구조화 intent 적용
   - `src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java`
   - `DialogueStateUpdater`를 통해 directive, requested resource/build, 기타 행동 설정을 갱신한다.
7. 실제 엔티티 행동
   - `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java`
   - 매 틱 perception/combat/gather/build 컨트롤러를 실행한다.
   - 수집 행동은 `src/main/java/dev/aicompanion/mod/gather/GatherController.java`에서 directive와 requested resource를 읽어 실제 이동/채집을 수행한다.

## 정확한 고장 지점
### 1. `OPENAI_API_KEY`가 게임 런타임에서 보이는지 확인할 수 없었음
- 분류:
  - `OPENAI_API_KEY not visible to the game runtime`
  - `fallback rule interpreter always used`
- 증상:
  - 기존 구현은 `System.getenv("OPENAI_API_KEY")`만 읽었고, Minecraft 런타임에서 키가 안 보이면 조용히 fallback으로 내려갔다.
  - 서버 안에서 현재 키가 실제 보이는지 확인할 방법이 없었다.
- 수정:
  - `OpenAiRuntimeConfig` 추가
  - `LlmRuntimeDiagnostics` 추가
  - `/aicompanion debug llm` 추가

### 2. fallback 사용 여부와 원인이 런타임에서 보이지 않았음
- 분류:
  - `fallback rule interpreter always used`
- 증상:
  - OpenAI 미호출, HTTP 실패, JSON 파싱 실패, 휴리스틱/규칙 기반 전환을 플레이어나 서버 로그에서 분간할 수 없었다.
- 수정:
  - 로그 추가:
    - `LLM request started`
    - `LLM response received`
    - `fallback used`
    - `동료 intent 적용`
  - 진단 상태 추가:
    - 마지막 인터프리터
    - 마지막 fallback 이유
    - 마지막 parsed intent
    - 마지막 request/response 시각

### 3. 행동 상태가 바뀌어도 실제 수집 행동에 잘 반영되지 않았음
- 분류:
  - `behavior changes not reflected in actual entity actions`
- 정확한 원인:
  - `GatherController`가 한국어 대상 `"나무"`를 실제 자원 매칭 값으로 인식하지 못했다.
  - `"동료야 나무 좀 모아와"` 같은 문장은 호출어 판정이 먼저 걸려 freeform으로 내려갈 수 있었다.
  - 일부 정규화/라우터 문자열이 깨져 있어 한국어 경로가 불안정했다.
- 수정:
  - `KoreanTextNormalizer` 전면 교체
  - `KoreanIntentHeuristics`의 호출어 판정 축소 및 수집 대상 정제 보강
  - `GatherController`에 한국어 자원 질의 정규화 추가
  - `/aicompanion status`에 현재 directive와 requested resource/build 표시 추가

## 수정한 파일
- `src/main/java/dev/aicompanion/mod/dialogue/DialogueChatRouter.java`
- `src/main/java/dev/aicompanion/mod/dialogue/NaturalLanguageInterpreter.java`
- `src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java`
- `src/main/java/dev/aicompanion/mod/dialogue/OpenAiRuntimeConfig.java`
- `src/main/java/dev/aicompanion/mod/dialogue/LlmRuntimeDiagnostics.java`
- `src/main/java/dev/aicompanion/mod/dialogue/KoreanTextNormalizer.java`
- `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`
- `src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java`
- `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java`
- `src/main/java/dev/aicompanion/mod/command/CompanionDebugCommands.java`
- `src/main/java/dev/aicompanion/mod/summon/CompanionSummoner.java`
- `src/test/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClientTest.java`
- `src/test/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristicsTest.java`

## 적용한 정확한 수정
- 게임 런타임이 직접 읽는 OpenAI 키 로더를 추가했다.
- OpenAI 호출 시작/응답 수신/fallback/intent 적용 로그를 추가했다.
- `/aicompanion debug llm` 명령으로 런타임 진단 상태를 출력하게 했다.
- `"동료야 나무 좀 모아와"`가 `GATHER` intent와 `"나무"` target으로 해석되도록 테스트를 추가했다.
- 수집 컨트롤러가 `"나무"`, `"통나무"`, `"목재"`를 실제 `wood` 자원 질의로 정규화하도록 수정했다.
- `/aicompanion status`가 현재 지시 상태와 수집/건설 대상을 보이도록 수정했다.

## 현재 검증 상태
- `./gradlew.bat test build` 성공
- 단위 검증:
  - OpenAI 응답 파서 정상
  - `"동료야 나무 좀 모아와"` 휴리스틱 해석 정상
- 비대화형 환경 한계:
  - 이 세션에서는 실제 `runClient` 상호작용 플레이를 수행하지 못했다.
  - 대신 런타임 로그와 `/aicompanion debug llm`, `/aicompanion status`로 게임 안에서 바로 확인 가능한 진단 경로를 추가했다.

## 게임 안에서 확인할 1차 수용 절차
1. 게임 런타임이 읽을 수 있는 위치 중 하나에 키를 둔다.
   - 환경변수 `OPENAI_API_KEY`
   - 또는 게임 디렉터리 `.env`
   - 또는 게임 디렉터리 `config/ai-companion.properties`
2. `/aicompanion debug llm`
   - `api key visible: yes` 확인
3. 동료 소환 후 채팅:
   - `동료야 나무 좀 모아와`
4. 서버 로그 확인:
   - `LLM request started` 또는 명확한 `fallback used`
   - `동료 intent 적용`
5. `/aicompanion status`
   - `지시=GATHER_RESOURCE`
   - `수집대상=나무` 확인

## 결론
- 이전 상태는 OpenAI 런타임 가시성 부족과 한국어 수집 질의 미반영 때문에 실제 게임에서는 더미 NPC처럼 보일 가능성이 높았다.
- 현재는 실패 지점이 로그와 디버그 명령으로 노출되고, 한국어 수집 명령 한 건은 실제 행동 컨트롤러까지 이어지도록 배선을 수정했다.
