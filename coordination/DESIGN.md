# 전체 설계도 — 새 세션/새 참여자 필독

> 마지막 업데이트: 2026-03-18
> 이 파일은 프로젝트의 현재 상태를 정확히 반영합니다.

---

## 1. 프로젝트 목적

마인크래프트 Fabric 모드 (MC 1.21.4, Java 21, Gradle).
플레이어가 한국어(음성/채팅)로 AI 동료에게 명령하면, 동료가 실제 마인크래프트 세계에서 행동합니다.
**판매 가능한 수준의 완성도**를 목표로 합니다.

---

## 2. 팀 구조

| 역할 | 담당 | 소유권 |
|------|------|--------|
| **팀장 (Claude Opus)** | 설계/감독/검토/핵심 아키텍처/지시서 작성/통합 배선 | ActionRegistry, RegistryLexicon, CompanionBrain, 전체 설계 |
| **CODEX1** | 전투/대화/음성/감정/개성 | combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/* |
| **CODEX2** | 건축/채굴/수집/메모리 | build/*, gather/GatherController, memory/MemorySystem |
| **CODEX3** | 관찰/태스크/컨텍스트/건물검증/학습 | observation/*, task/*, dialogue/ContextResolver, build/validation |
| **CODEX4** | 농업/거래/동물/유틸리티/생존 | gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility* |

---

## 3. 전체 아키텍처 흐름

```
[플레이어 발화 (채팅 또는 음성)]
      │
      ├──► [경로 A: 규칙 기반 빠른 처리]
      │    KoreanTextNormalizer → 텍스트 정규화
      │    KoreanIntentHeuristics → 의도 파악 (RegistryLexicon + SlotExtractor)
      │    ActionRegistry → 32개 액션 중 하나로 라우팅
      │    Controller → 실제 게임 행동 실행
      │
      └──► [경로 B: LLM 기반 복잡한 처리 (API 키 있을 때)]
           AgentLoop → LLM(Claude/OpenAI)에 컨텍스트+25개 도구 전송
           → 도구 호출 실행 → 결과 피드백 → 반복 (최대 10턴)
           → 최종 텍스트 응답
```

### 경로 A: 규칙 기반 (AsyncDialogueOrchestrator)
- **KoreanIntentHeuristics**: 13단계 우선순위로 의도 분류
  1. 시스템 제어 (cancel, pause, standby)
  2. 탐색/이동 (explore, move_to, patrol)
  3. 관찰 (scan_area, inventory_report)
  4. 포탈/유틸 (portal, sleep, jukebox)
  5. 제작/제련 (craft, smelt)
  6. 농업 (harvest, plant, till)
  7. 동물 (shear, milk, breed)
  8. 전투 제어 (stop_combat, protect_player)
  9. 일반 전투 (attack_target)
  10. 채굴/수집 (chop_tree, gather, pickup_drops)
  11. 인벤토리/저장 (store, retrieve, give, equip)
  12. 건축 (place_utility, light_area, build_structure)
  13. 대화 (chat)

### 경로 B: LLM 기반 (AgentLoop)
- **AgentContextBuilder**: 동료 상태/인식/인벤토리/기억/관계 JSON 생성
- **ToolRegistry**: 25개 도구 (move_to, break_block, place_block, attack, speak, craft, etc.)
- API 키: `OPENAI_API_KEY` 또는 `CLAUDE_API_KEY` 환경변수

### ActionRegistry — 32개 등록 액션
```
Navigation: FOLLOW_PLAYER, GUARD_AREA, PATROL_AREA, LEAD_WAY, WAIT, OBSERVE_WORLD, EXPLORE_AREA, RECOVER_TO_SAFETY
Combat: COMBAT_SUPPORT
Tasks: GATHER_RESOURCE, CRAFT_RECIPE, SMELT_ITEMS, PREPARE_FARMLAND, PLANT_CROPS, HARVEST_RIPE_CROPS
Animals: FEED_ANIMALS, BREED_ANIMALS, SHEAR_SHEEP, MILK_COW
Trade: OPEN_VILLAGER_TRADE
Build: BUILD_STRUCTURE, DIG_TERRAIN
Inventory: DELIVER_ITEMS_TO_PLAYER, TAKE_ITEMS_FROM_PLAYER, STORE_ITEMS_IN_CONTAINER, RETRIEVE_ITEMS_FROM_CONTAINER, EQUIP_ITEM, DROP_ITEMS, SORT_INVENTORY
Utility: TOGGLE_BLOCK, RING_BELL, PLAY_JUKEBOX
```

---

## 4. CompanionBrain — 메인 틱 루프 (핵심 배선)

```java
CompanionBrain.tickServer(companion):
  1. 인식 캡처 (PerceptionSystem)
  2. 위험도 평가 (DangerAnalyzer, 스무딩 적용)
  3. 인벤토리 요약 갱신
  4. 월드 앵커 기억 (컨테이너/워크스테이션/농장/위험/드롭 POI)

  5. 핵심 컨트롤러 틱 (10개):
     plannerLoop → stuckRecovery → survival → guard → patrol → exploration
     → combat → gather → inventory → crafting → farming → animal → trade → utility
     → build → dig

  6. 유휴/작업 상태 관리:
     - FOLLOW/OBSERVE → idleBehavior + autonomousSuggestion + 피로 회복
     - 그 외 → 피로 누적 + 연속 작업 카운트

  7. 반응 시스템 (60개+):
     dangerResponse, headTracker, combatCallout, nightSafety, weatherReaction,
     dayNightReaction, playerHealthWatch, rareDiscovery, inventoryMonitor,
     creeperAlert, lavaAlert, hostileGroupDetector, mobSpawnPredictor,
     biomeChangeDetector, fireSpreadDetector, explosionDetector, portalDetector,
     villagerScanner, toolBreakPredictor, ownerActivityTracker, ...

  8. 감정 시스템 업데이트:
     healthEmotionTrigger (체력 → AFRAID/HAPPY)
     hostileDetectionTrigger (적 → ALERT/AFRAID)
     idleBoredTrigger (대기 → BORED)
     workFatigueTrigger (연속작업 → TIRED)
     emotionStabilizer (플레이어 근접 → CALM)
     confidenceTracker (연속 성공 → EXCITED)
     mistakeSimulator (연속 실패 → SAD)

  9. 감정 파티클 + 점프 + 이동속도 보정
```

### 감정 시스템 (EmotionState)
```
CALM(기본) → ALERT(적 감지) → AFRAID(적 3+/체력 30% 미만)
                             → EXCITED(태스크 완료/연속 성공)
          → BORED(6000틱 idle) → TIRED(600틱 연속작업)
          → HAPPY(체력 회복 80%+) → SAD(연속 실패)

감정→행동: AFRAID=속도 1.3배, TIRED=속도 0.8배, EXCITED=속도 1.1배
감정→파티클: HAPPY=HEART, ALERT=ANGRY_VILLAGER, EXCITED=HAPPY_VILLAGER, SAD=SPLASH, AFRAID=SMOKE
```

### 개성 시스템 (PersonalityType)
```
BRAVE: 전투 적극, 후퇴 임계 0.2, 최대 교전 3마리, 실수율 0.03
CAUTIOUS: 방어적, 후퇴 임계 0.5, 최대 교전 1마리, 실수율 0.01, 전투 진입 지연 60틱
CURIOUS: 탐색 많음, 균형 전투, 최대 교전 2마리
LOYAL: 플레이어 중심, 명령 지연 0.8배, 자동 보호 활성, 함께 있을 때 교전 2마리
```

---

## 5. 건축 시스템

### ProceduralHouseGenerator
```
SMALL_HUT (5x4x5) → CABIN (7x5x7) → HOUSE (9x6x9) → TOWER (5x10x5) → WALL (1x3x8) → FORT (15x8x15)
```

### 건축 파이프라인
```
BuildController.startBuild(template, companion)
  → ProceduralHouseGenerator.generate(template, origin, palette)
  → BuildOrientationDecider (방향)
  → DoorWindowPlanner (문/창문 배치)
  → RoofStyleGenerator (지붕 스타일)
  → StairPlanner (계단)
  → LightingPlanner (조명)
  → 블록 하나씩 설치 (tick마다)
```

### MaterialPalette: floor(바닥) + wall(벽) + roof(지붕) + accent(장식)

---

## 6. 음성 시스템

```
플레이어 V키 → 클라이언트 마이크 캡처 → PCM → 서버 전송
→ OpenAI STT (gpt-4o-transcribe, ko) → 텍스트 → NLU 처리
→ 응답 텍스트 → OpenAI TTS (gpt-4o-mini-tts, alloy, 1.2배속) → PCM → 클라이언트 재생
```

---

## 7. 메모리 시스템

- **MemorySystem**: MemoryEvent (최근 6개) + PointOfInterestMemory (5개 POI)
- **이벤트 타입**: COMBAT, GATHER, BUILD, PLAYER_ACTION, HAZARD, EVALUATION
- **POI 타입**: container, workstation, farm, hazard_edge, drop
- LLM 컨텍스트에 자동 포함

---

## 8. 관계 시스템

- trust/familiarity/cooperation (0~100)
- 레벨: 초면(0~20) → 지인(20~50) → 친구(50~80) → 친한_친구(80+)
- LLM 말투 조절에 활용

---

## 9. 자율 행동 레벨

```
Level 0: 플레이어 명령만 수행 (기본)
Level 1: idle 시 자연스러운 행동 (둘러보기, 걷기)
Level 2: 환경 반응 (위험 감지 → 회피, 아이템 → 보고)
Level 3: 자발적 제안 (밭 수확 가능, 상인 발견)
Level 4: 장기 목표 추구 (에메랄드 모으기, 집 개선)
```

---

## 10. 핵심 규칙

1. **하드코딩 금지**: 단어 목록은 반드시 RegistryLexicon에
2. **자연어 문자열 직접 삽입 금지**: status code만 사용
3. **RegistryLexicon 수정**: 팀장만 가능
4. **파일 소유권 침범 금지**: 각 코덱스는 자기 소유권만
5. **테스트 필수**: 빌드 통과 확인 후 작업
6. **새 subaction 추가 순서**: KoreanIntentHeuristics → ActionRegistry → Controller

---

## 11. 현재 프로젝트 규모 (2026-03-18)

| 항목 | 수치 |
|------|------|
| Java 소스 파일 | ~1,900개 |
| 테스트 | 3,062개 (94.1% 통과) |
| 실제 구현 파일 | ~526개 (41%) |
| 스텁 파일 (실체화 필요) | ~351개 (코덱스 품질 패치로 해결 예정) |
| 패키지 | 17개 주요 패키지 |
| 빌드 | `GRADLE_USER_HOME=.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon` ✅ |

---

## 12. 지시서 체계

### 코덱스 작업 순서:
1. **V1 메가지시서** (각 320개) — 기본 기능 구현 → 대부분 완료/진행중
2. **V2 메가지시서** (각 300개) — 고급 기능 확장 → coordination/MEGA_CODEX{1-4}_V2_MASTERPLAN.md
3. **품질 패치 지시서** (각 ~100개) — 스텁 실체화 + 테스트 수정 → coordination/QUALITY_CODEX{1-4}_MASTERPLAN.md

### 코덱스 프롬프트 위치:
```
MEGA-codex{1-4}-v2-prompt.txt      ← V2 실행용
QUALITY-codex{1-4}-prompt.txt      ← 품질 패치 실행용
```

---

## 13. 패키지 구조

```
dev.aicompanion.mod/
├── action/         ← ActionRegistry (32개 액션 라우팅)
├── agent/          ← AgentLoop, AgentSession, AgentContextBuilder, tool/* (25개 도구)
├── ai/             ← CompanionBrain (메인 틱), PerceptionSystem, DangerAnalyzer
│   ├── confidence/ ← ConfidenceTracker, ConfidenceBehavior
│   ├── emotion/    ← EmotionController, EmotionState, 5개 트리거, EmotionSpeedModifier, EmotionParticleSpawner
│   └── personality/← PersonalityType, PersonalityCombatBias, PersonalityEvolution, PersonalityRiskThreshold
├── behavior/       ← CompanionDirective, CompanionBehaviorSettings, AutonomyLevel
├── build/          ← BuildController, DigController, ProceduralHouseGenerator
│   ├── blueprint/  ← 건축 청사진
│   ├── interior/   ← 실내 장식 (가구, 조명, 침대)
│   ├── mining/     ← 채굴 최적화 (다이아, 네더라이트, 안전)
│   ├── multilevel/ ← 다층 건물 (계단, 발코니)
│   ├── style/      ← 건축 스타일 (Medieval, Modern, Cabin)
│   ├── validation/ ← 건축 품질 검증 (안전, 미관, 접근성)
│   └── ...         ← defense, demolition, evolution, exterior, repair, roof, supply, village
├── combat/         ← CombatController, CombatTargeting
│   └── strategy/   ← CombatAIIntegrator, AdaptiveCombatStyle, TeamCombatStrategy, EvasionStrategy
├── dialogue/       ← KoreanIntentHeuristics, ActionRegistry, ContextResolver, SlotExtractor
│   └── context/    ← ContextConfidenceScorer
├── entity/         ← CompanionEntity (메인 엔티티)
├── gather/         ← GatherController, InventoryController
│   ├── Farming*    ← 농업 시스템 (57개 파일)
│   ├── Animal*     ← 동물 시스템 (48개 파일)
│   ├── Trade*      ← 거래 시스템 (74개 파일)
│   └── Utility*    ← 유틸리티 시스템 (66개 파일)
├── learning/       ← 학습 엔진
├── memory/         ← MemorySystem, MemoryEvent, PointOfInterestMemory
├── observation/    ← ObservationReportHandler, 60개+ 디텍터/모니터/리포터
│   ├── autonomy/   ← 자율 행동 감지기
│   ├── hazard/     ← 위험 감지기
│   ├── scanner/    ← 환경 스캐너
│   ├── threat/     ← 위협 분석기
│   └── ...
├── relationship/   ← RelationshipState
├── task/           ← CompanionTask, 52개 서브패키지
│   ├── handler/    ← 도메인별 태스크 핸들러
│   ├── learning/   ← 학습 관련
│   ├── goal/       ← 장기 목표
│   └── ...
├── voice/          ← STT/TTS 시스템
└── ...
```

---

## 14. 데이터 흐름 예시

### "철광석 10개 캐줘"
```
KoreanIntentHeuristics.infer("철광석 10개 캐줘")
  → intent: mining_digging, subaction: mine_ore
  → slots: {item_type: "iron_ore", item_count: 10}
ActionRegistry.handle(intent)
  → DigController.startDig("iron_ore", 10, companion)
CompanionBrain.tickServer()
  → DigController.tick() 매 틱 실행
  → 블록 탐색 → 이동 → 파괴 → 피로 체크 → 감정 업데이트
  → "dig:progress:iron_ore:5/10"
  → "dig:complete:iron_ore:10"
```

### "집 지어"
```
KoreanIntentHeuristics.infer("집 지어")
  → intent: building, subaction: build_structure
  → slots: {structure_type: "house"}
ActionRegistry.handle(intent)
  → BuildController.startBuild(HOUSE, companion)
  → ProceduralHouseGenerator + BuildOrientationDecider + DoorWindowPlanner + RoofStyleGenerator
  → 블록 하나씩 설치 (tick마다, 피로/재료/환경 고려)
  → "build:progress:house:45/120"
  → "build:complete:house"
```

---

## 15. 빌드 설정

- **MC 버전**: 1.21.4
- **Yarn 매핑**: 1.21.4+build.8
- **Fabric Loader**: 0.16.10+
- **Java**: 21
- **Gradle**: 8.12.1

```bash
# 빌드 (테스트 제외)
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon

# 테스트 포함 빌드
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon

# 특정 패키지 테스트
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel --no-daemon
```

---

## 16. 알려진 문제 (2026-03-18 업데이트)

1. ~~**테스트 실패 298개**~~ → **전부 수정 완료. 3,354개 테스트 100% 통과.**
2. **스텁 파일 351개**: 품질 패치 지시서로 CODEX3,4 작업 중. CODEX1,2는 V2 완료 후 진행 예정.
3. **Codex 샌드박스**: Gradle 실행 불가 → 프롬프트에서 빌드 시도 제거, 팀장이 검증
4. **MC 1.21.4 API 변경**: 수정 완료 (Box.from→new Box, toShortString→수동 포맷, etc.)

## 17. 상용 출시까지 갭 분석

> 상세: `coordination/GAPS_AND_ROADMAP.md` 참조

### 현재 판정: 상용 출시 불가

### 치명적 문제 (CRITICAL) 4개
1. **엔티티 텍스처/모델 없음** — 동료가 렌더링 안 됨
2. **설정 GUI 없음** — 유저가 설정 변경 불가
3. **커스텀 렌더러 없음** — 다른 플레이어와 구분 불가
4. **죽음/부활 플로우 미완성** — DataChip 복원 불완전

### 높은 심각도 (HIGH) 7개
5. 성능: 매 틱 70개+ 시스템 실행 (TPS 급락 가능)
6. 스레드 안전성: AgentLoop 레이스 컨디션
7. 오프라인 음성 대안 없음 (API 필수)
8. 보스 전투 전략 없음 (엔드게임 미완성)
9. 멀티플레이어 로직 미구현
10. NLU 문맥 인식 부족
11. 입력 검증 없음 (보안 취약)

### 중간 심각도 (MEDIUM) 6개
12. 에러 핸들링 부족 (틱 루프 try-catch 없음)
13. 메모리 누수 가능성 (세션 맵 무한 성장)
14. NBT 역직렬화 안전성
15. 감정 시각 피드백 제한 (렌더러 없어서)
16. 튜토리얼/온보딩 없음
17. LLM 캐싱/스트리밍 없음

### 출시 로드맵
- **Phase A (MVP)**: 텍스처+렌더러+GUI+부활+성능+보안 → 60-120시간
- **Phase B (베타)**: 보스전투+NLU+에러핸들링+감정시각+튜토리얼 → 60-100시간
- **Phase C (폴리시)**: 오프라인음성+멀티플레이어+캐싱+안정성 → 50-100시간
