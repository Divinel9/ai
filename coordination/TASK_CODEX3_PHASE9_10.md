# CODEX3 지시서 — Phase 9 + Phase 10 (건축 완성도 → 관찰/기억 고급)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기
2. 이 파일의 체크리스트 순서대로 실행

## 진행 체크리스트
- [x] [A] BuildController 재료 자동 선택 로직 강화
- [x] [B] 건축 중 장애물 처리 개선
- [x] [C] light_area 어두운 위치 탐지 로직 검증
- [x] [D] cancel_build 후 상태 정리 확인
- [x] [F] MemorySystem POI 저장/조회 end-to-end 검증
- [x] [G] ObservationReportHandler 보고 품질 개선
- [x] [H] CompanionTask result -> LLM context 피드백 연결
- [x] [I] ContextResolver "아까 그 위치" 패턴 추가
- [ ] [E] `Build*` 대상 테스트 개별 통과 확인
- [ ] [J] `observation.*` 대상 테스트 개별 통과 확인
- [x] 전체 build 재실행 성공 (`GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel`)
  메모: `Build*` / `observation.*` 개별 Gradle 호출은 sandbox의 daemon socket 제한(`java.net.SocketException: Operation not permitted`)으로 재실행이 막혔습니다. 구현과 전체 build는 끝났지만, 지시서의 개별 테스트 통과 마킹은 보류 상태입니다.

## 소유 파일
- `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java`
- `src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java`
- `src/main/java/dev/aicompanion/mod/task/CompanionTask.java`

---

## Phase 9 — 건축 완성도 + 재료 시스템 강화

### [A] BuildController 재료 자동 선택 로직 강화 ★최우선
작업 전 읽을 파일: `BuildController.java` 전체, `gather/InventoryController.java`

현재 상황 파악:
- hollow_box, wall_or_fence 등에서 재료 블록을 어떻게 선택하는지 확인
- slots에 block_id가 없을 때 인벤토리에서 "건축 가능한 블록" 자동 선택 로직 있는지 확인

개선 목표:
- 우선순위 기반 재료 자동 선택:
  1. slots에 block_id 지정 → 해당 블록 사용
  2. 없으면 인벤토리에서 `cobblestone > stone > planks > sandstone > dirt` 순서로 탐색
  3. 건축용 블록 판별: 단단함(hardness > 0) + 공기/식물/유리가 아닌 블록
- 재료 부족 시: 필요 수량 vs 보유 수량을 메시지에 포함
  - "조약돌이 10개 필요한데 5개밖에 없어요"
- 테스트: 인벤토리에 cobblestone 20개 + planks 10개 → cobblestone 우선 선택 확인

### [B] 건축 중 장애물 처리 개선
- BuildController에서 world.setBlockState() 전에 해당 위치가 공기인지 확인
- 공기가 아닌 경우:
  - 인공 블록: 먼저 제거(breakBlock) 후 배치
  - 자연 블록(돌/흙): 건너뛰고 다음 위치로 이동 + "자연 블록이 있어서 해당 위치를 건너뜀" 로그
- 전체 worklist 처리 후 건너뛴 위치 수 포함 완료 메시지:
  - "벽 10블록 중 8블록 설치, 2곳은 장애물로 건너뜀"
- 테스트: 이미 블록 있는 위치 포함 worklist → 건너뜀 확인

### [C] light_area 어두운 위치 탐지 로직 검증
- BuildController.planLightAreaPlacements() 또는 동등 메서드 확인
- 어두운 위치 판별: `world.getLightLevel(LightType.BLOCK, pos) < 7` 조건 사용 여부 확인
- 횃불 배치 간격: 현재 구현된 간격이 얼마인지 확인 (권장: 7~8블록 간격)
- 천장 있는 위치에만 배치하는 로직 있는지 확인 (없으면 추가)
- 테스트: 빛 레벨 < 7 위치 3개 → 횃불 3개 배치 계획 생성 확인

### [D] cancel_build 후 상태 정리 확인
- BuildController에서 cancel_build 수신 시:
  - 현재 worklist 비우기
  - pendingBuild 상태 초기화
  - directive OBSERVE_WORLD로 복귀
  - "건축을 중단했어요" 플레이어 채팅 전송
- 위 4가지 모두 구현되어 있는지 확인 후 누락 보완
- 테스트: cancel_build → worklist 비어 있음 + directive 복귀 확인

### [E] Phase 9 검증
- `./gradlew test --tests "dev.aicompanion.mod.build.Build*" --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- STATE.md CODEX3 Phase 9 완료 표시

---

## Phase 10 — 관찰/기억 고급 기능

### [F] MemorySystem POI 저장/조회 실제 동작 검증 ★최우선
작업 전 읽을 파일:
1. `src/main/java/dev/aicompanion/mod/ai/MemorySystem.java` 또는 동등 클래스 (있으면)
2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — remember_poi 케이스
3. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java` — POI 관련

확인 목표:
- "여기 집으로 저장해줘" → remember_poi → POI 저장 API 호출 흐름 end-to-end 추적
- 저장된 POI를 나중에 "집이 어디야?" 발화로 조회할 수 있는지 확인
- MemorySystem API 없으면: `CompanionBehaviorSettings`에 homePos 필드 있는지 확인 후 활용
- 테스트: storePoi("home", pos) → retrievePoi("home") → 동일 pos 반환 확인

### [G] ObservationReportHandler 보고 품질 개선
- countEntities() 결과를 더 구체적으로:
  - "주변에 적 3마리 있어요" → "주변에 좀비 2마리, 스켈레톤 1마리 있어요"
  - entity type별 카운트 후 한국어 이름 매핑 (RegistryLexicon 활용)
- inspectTarget() 결과 개선:
  - 블록이면: "앞에 석탄 광석이 있어요"
  - 엔티티이면: "앞에 체력 12/20인 좀비가 있어요"
- reportInventory() 결과 개선:
  - 카테고리별 정리: "도구: 곡괭이 1, 검 1 / 자원: 석탄 12, 철광석 5 / 음식: 없음"
- 테스트: entity 타입별 카운트 메시지 형식 확인

### [H] CompanionTask result → LLM 피드백 연결
- CompanionTask 완료 시 result 내용이 다음 LLM 요청의 context에 포함되는지 확인
- 없으면: `AsyncDialogueOrchestrator` 또는 `AgentContextBuilder`에서
  가장 최근 완료된 task의 result를 context slot에 추가하는 로직 구현
  - 예: `"last_action_result": "석탄 5개 채굴 완료"` 슬롯 추가
- 이를 통해 LLM이 "방금 뭐 했어?" 질문에 정확히 답할 수 있음
- 테스트: task 완료 후 context에 result 포함 여부 확인

### [I] ContextResolver 확장 — "아까 그 위치" 패턴
- ContextResolver에 최근 방문 위치 기억 기능 추가:
  - companion이 이전에 방문/작업한 위치를 최대 5개 기억
  - "아까 그 곳", "방금 전 거기" → 가장 최근 기억 위치 반환
  - "아까 채굴하던 곳" → 마지막 채굴 위치 반환
- 구현: ContextResolver에 `private final Deque<BlockPos> recentPositions = new ArrayDeque<>(5);`
- 위치 기록 시점: DigController, BuildController 작업 완료 시 ContextResolver에 위치 전달
  - 소유권 주의: DigController(CODEX2), BuildController(CODEX3) — CODEX3는 BuildController만 직접 수정 가능
  - DigController에는 `// TODO(CODEX3→CODEX2): 작업 완료 시 ContextResolver에 위치 전달` 주석 추가
- 테스트: 위치 기록 3번 → "아까 그 곳" → 가장 최근 위치 반환 확인

### [J] Phase 10 검증
- `./gradlew test --tests "dev.aicompanion.mod.build.Build*" --no-parallel` 통과
- `./gradlew test --tests "dev.aicompanion.mod.observation.*" --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- TASK_CODEX3_PHASE9_10.md 전체 [x] 처리
- STATE.md CODEX3 Phase 10 완료 표시

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.build.Build*" --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.observation.*" --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```
