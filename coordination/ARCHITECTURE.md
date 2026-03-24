# ARCHITECTURE — 전체 아키텍처 설계도

## 프로젝트 개요

MC 1.21.4 Fabric Mod. 플레이어가 한국어 채팅/음성으로 NPC 동료에게 명령하면,
동료가 실제 마인크래프트 세계에서 행동(채굴/건축/전투/농업 등)합니다.

## 두 개의 대화 경로 (Dual-Path)

```
플레이어 채팅 입력
        │
        ├──► [AgentLoop] ─── LLM API (Claude / OpenAI) ──► Tool 실행 ──► 결과 피드백 ──► 반복
        │         AgentContextBuilder (JSON 컨텍스트 생성)
        │         ToolRegistry (25개 도구: MoveToTool, BreakBlockTool, ...)
        │
        └──► [AsyncDialogueOrchestrator]
                  │
                  ├── KoreanIntentHeuristics (한국어 NLU 휴리스틱)
                  │       └── SlotExtractor (수량/방향/엔티티 파싱)
                  │
                  ├── ContextResolver (위치 표현 해석)
                  │
                  └── ActionRegistry (인텐트 → 컨트롤러 메서드 호출)
                              │
                              ├── CombatController (전투)
                              ├── DigController (채굴/굴착)
                              ├── BuildController (건축)
                              ├── GatherController (수집)
                              ├── FarmingTaskController (농업)
                              ├── AnimalTaskController (동물)
                              ├── TradeTaskController (거래)
                              └── UtilityTaskController (유틸)
```

## AgentLoop 상세

**파일**: `agent/AgentLoop.java`

1. `handleInput(companion, player, message)` 호출
2. `AgentContextBuilder.build()` → JSON 컨텍스트 생성 (동료 상태 + 인식 + 인벤토리 + 기억 + 관계)
3. LLM에 시스템 프롬프트 + 도구 목록 + 컨텍스트 전송
4. LLM 응답에서 `tool_use` 블록 파싱
5. 서버 틱에서 도구 실행 (`tick()` 메서드)
6. 결과를 LLM에 피드백 → 2단계로 반복 (최대 10 턴)
7. 최종 텍스트 응답 → 플레이어에게 전송

**세션 상태**: `AgentSession` (IDLE/WAITING_LLM/EXECUTING/DONE)

**설정**: `LlmProviderConfig`, `ClaudeRuntimeConfig`, `OpenAiRuntimeConfig`

## AgentContextBuilder JSON 구조

```json
{
  "player_name": "Steve",
  "companion_name": "동료",
  "player_message": "광석 캐줘",
  "world_time_ticks": 6000,
  "time_of_day": "낮",
  "companion_pos": "100, 64, 200",
  "player_pos": "102, 64, 200",
  "distance_to_player": 2,
  "companion_status": {
    "health": 20, "max_health": 20, "health_pct": 100,
    "current_directive": "FOLLOW_PLAYER",
    "companion_inventory": []
  },
  "perception": {
    "nearby_hostile_count": 0, "nearby_passive_count": 3,
    "nearby_hazard_blocks": 0, "is_dangerous": false,
    "is_night": false, "weather": "clear",
    "owner_distance": 2.0,
    "nearby_entities": [...], "nearby_interactable_blocks": [...]
  },
  "player_inventory": {"items": [...], "empty_slots": 20, "is_full": false},
  "memory": {
    "recent_events": [...],
    "known_locations": [{"kind": "home", "label": "집", "pos": "0, 64, 0"}]
  },
  "relationship": {
    "trust": 50.0, "familiarity": 30.0, "cooperation": 40.0,
    "relationship_level": "지인"
  },
  "last_result": "[이전 응답] 철광석 5개 캐서 인벤에 넣었어요"
}
```

## ToolRegistry — 25개 도구

| 도구 | 기능 |
|------|------|
| `move_to` | 위치로 이동 |
| `break_block` | 블록 파괴 |
| `place_block` | 블록 설치 |
| `find_block` | 블록 탐색 |
| `find_entity` | 엔티티 탐색 |
| `attack` | 공격 |
| `speak` | 플레이어에게 말하기 |
| `get_inventory` | 인벤토리 조회 |
| `pick_up_item` | 아이템 줍기 |
| `craft` | 제작 |
| `smelt` | 제련 |
| `equip` | 장착 |
| `store_items` | 상자에 저장 |
| `retrieve_items` | 상자에서 꺼내기 |
| `till_soil` | 밭 갈기 |
| `plant_crop` | 작물 심기 |
| `harvest_crop` | 수확 |
| `feed_animal` | 동물 먹이기 |
| `breed_animal` | 교배 |
| `open_trade` | 거래 |
| `remember_location` | 위치 기억 |
| `recall_location` | 위치 회상 |
| `set_follow_mode` | 추적 모드 설정 |
| `wait` | 대기 |
| `report_status` | 상태 보고 |

## KoreanIntentHeuristics 분기 구조

`infer(normalized, original)` → `Optional<DialogueIntent>`

우선순위 순으로 확인 (앞에 있을수록 우선):
1. 시스템 제어 (cancel_task, pause, standby, ...)
2. 탐색/이동 (explore, move_to, patrol, ...)
3. 관찰 (scan_area, inventory_report, ...)
4. 포탈/유틸 (portal, sleep, jukebox, ...)
5. 제작/제련 (craft, smelt)
6. 농업 (harvest, plant, till)
7. 동물 (shear, milk, breed)
8. 전투 제어 (stop_combat, protect_player, combat_priority, combat_style, loot_after_combat)
9. 일반 전투 (attack_target)
10. 채굴/수집 (chop_tree, gather, pickup_drops)
11. 인벤토리/저장 (store, retrieve, give, equip)
12. 건축 (place_utility, light_area, build_structure)
13. 대화 (chat)

## 메모리 시스템

- `MemorySystem`: 최근 이벤트 (MemoryEvent) + POI 기억 (PointOfInterestMemory)
- `MemoryEvent`: 타입(COMBAT/GATHER/BUILD/...), 요약, 게임시간
- `PointOfInterestMemory`: kind, label, position, 목격 횟수/시간
- 최근 6개 이벤트 + 5개 POI가 LLM 컨텍스트에 포함됨

## 관계 시스템

- `RelationshipState`: trust (0~100), familiarity (0~100), cooperation (0~100)
- 상호작용마다 점수 증가
- 레이블: 초면(0~20) / 지인(20~50) / 친구(50~80) / 친한_친구(80+)
- LLM이 말투 조절에 활용

## 패키지 구조

```
dev.aicompanion.mod/
├── agent/          ← AgentLoop, AgentSession, AgentContextBuilder, tool/*
├── ai/             ← CompanionBrain (메인 틱), CompanionPerceptionSnapshot
├── behavior/       ← CompanionBehaviorSettings, CompanionDirective, AutonomyLevel
├── build/          ← DigController, BuildController
├── combat/         ← CombatController, CombatTargeting
├── crafting/       ← CraftingController
├── dialogue/       ← KoreanIntentHeuristics, ActionRegistry, ContextResolver,
│                      AsyncDialogueOrchestrator, SlotExtractor, RegistryLexicon, ...
├── entity/         ← CompanionEntity (메인 엔티티)
├── gather/         ← GatherController, FarmingTaskController, AnimalTaskController,
│                      TradeTaskController, UtilityTaskController, InventoryController
├── memory/         ← MemorySystem, MemoryEvent, PointOfInterestMemory
├── observation/    ← ObservationReportHandler
├── relationship/   ← RelationshipState
└── task/           ← CompanionTask
```

## 데이터 흐름 (채굴 예시)

```
플레이어: "철광석 10개 캐줘"
    │
    ▼
KoreanIntentHeuristics.infer()
    → intent: "mining_digging", subaction: "mine_ore", slots: {item_type:"iron_ore", item_count:10}
    │
    ▼
ActionRegistry.handle()
    → DigController.startDig("iron_ore", 10, companion)
    │
    ▼
CompanionBrain.tick()
    → DigController.tick() 매 틱 실행
    → 블록 탐색 → 이동 → 파괴 → 진행도 보고
    │
    ▼
플레이어: "[동료] 철광석 5/10 진행했어요."
플레이어: "[동료] 철광석 10개 채굴 완료했어요."
```

## AI 자율성 설계 (Autonomy Design)

### 자율 행동 레벨
- Level 0: 플레이어 명령만 수행 (현재 기본)
- Level 1: idle 시 자연스러운 행동 (둘러보기, 걷기)
- Level 2: 환경 반응 (위험 감지 → 회피, 아이템 발견 → 보고)
- Level 3: 자발적 제안 (밭 수확 가능, 상인 발견 등)
- Level 4: 장기 목표 추구 (에메랄드 모으기, 집 개선 등)

### 감정 상태 시스템 (EmotionState)
- CALM: 기본 상태, 느긋한 행동
- ALERT: 야간/적 근처, 경계 강화
- EXCITED: 목표 달성/희귀 발견, 적극적 행동
- TIRED: 장시간 작업 후, 느린 이동
- AFRAID: 강한 적/저체력, 회피 우선

### 행동 변칙성 (Behavioral Variance)
- 모든 행동 타이밍에 ±30% 랜덤 변동
- 같은 명령에 대해 약간 다른 경로 선택
- 가끔 실수 (잘못된 블록 채굴 → 즉시 수정)
- 개성 시스템: 용감함/신중함/호기심 중 1개 부여

### Status Code 체계 (확장)
- observation: → 환경 감지 이벤트
- emotion: → 감정 상태 변화
- autonomy: → 자율 행동 결정
- task: → 태스크 관련 이벤트

## 음성 시스템 (Voice System)

### 경로
플레이어 V키 → 클라이언트 마이크 캡처 → PCM 오디오 → 서버 전송
→ OpenAI STT (gpt-4o-transcribe, ko) → 텍스트 → NLU 처리
→ 응답 텍스트 → OpenAI TTS (gpt-4o-mini-tts, alloy) → PCM 오디오
→ 클라이언트 재생

### 설정
- STT: 한국어(ko), confidence 임계값 0.6
- TTS: alloy 목소리, 1.2배속, 최대 72자
- 중복 응답 억제: 1.6초 이내 동일 텍스트

### 초기화
AiCompanionMod.buildVoiceSystem():
- OPENAI_API_KEY 환경변수 존재 → 실제 STT/TTS provider
- 없으면 → NoOp (음성 비활성)

## 건축 시스템 (Build System)

### ProceduralHouseGenerator
StructureTemplate enum에 따라 절차적 건물 생성:
- SMALL_HUT (5x4x5): 소형 오두막
- CABIN (7x5x7): 통나무집, 피라미드 지붕
- HOUSE (9x6x9): 일반 집, 삼각형 지붕
- TOWER (5x10x5): 망루/탑
- WALL (1x3x8): 울타리/벽
- FORT (15x8x15): 요새

### MaterialPalette
- floor: 바닥 (planks/stone)
- wall: 벽 (cobblestone/logs)
- roof: 지붕 (stairs/slabs)
- accent: 장식 (glass_pane/fence)

## 인간형 행동 설계 (Human-like Behavior)

### 구현 가능 항목 (서버 사이드)

**감정 시스템 (EmotionState)**
- enum: CALM / ALERT / EXCITED / TIRED / AFRAID / HAPPY / SAD / BORED
- 전이 규칙: 적 감지→ALERT, 목표달성→EXCITED, 300초idle→BORED, 체력<30%→AFRAID
- 감정 지속시간: EXCITED=60초, AFRAID=30초, TIRED=120초
- 감정→행동: TIRED=이동속도0.8x, AFRAID=플레이어근처도주, BORED=탐색시작
- 감정→대화톤: HAPPY=밝은, SAD=침울, BORED=귀찮은
- 감정→파티클: HAPPY=HEART, ALERT=ANGRY_VILLAGER, EXCITED=HAPPY_VILLAGER

**개성 시스템 (PersonalityType)**
- enum: BRAVE / CAUTIOUS / CURIOUS / LOYAL
- 소환 시 랜덤 부여, NBT 직렬화
- BRAVE: 전투적극, 위험무시, 빠른결정
- CAUTIOUS: 방어적, 위험회피, 확인요청많음
- CURIOUS: 탐색많음, 새블록관심, 질문많음
- LOYAL: 플레이어중심, trust빠름, 명령우선

**의도적 실수 시스템**
- 2% 확률 잘못된 블록 채굴 → 즉시 "앗" + 수정
- 처음 보는 몹 조우 시 1-3초 망설임
- 장시간 작업 후 실수 확률 증가 (피로)
- 실수 후 같은 실수 반복 확률 감소 (학습)

**피로 시뮬레이션**
- 연속 작업 600틱(30초) 이상 → TIRED 전이
- TIRED: 이동속도 0.8x, 작업속도 0.9x
- 플레이어 근처 60초 대기 → CALM 복귀
- 피로도 NBT 직렬화

**자신감 시스템**
- float 0.0~1.0, 초기값 0.5
- 성공 → +0.05 (최대 1.0)
- 실패 → -0.1 (최소 0.0)
- 높은 자신감: 빠른 행동, 적극적 제안
- 낮은 자신감: 확인 요청, 느린 결정

**자율 행동 레벨 (확장)**
- Level 2: 위험 자동 회피 (적→후퇴, 용암→우회)
- Level 3: 자발적 제안 ("밭에 익은 거 있어요", "저기 상인 보여요")
- Level 4: 장기 목표 추구 (에메랄드 모으기, 집 개선)

### 구현 가능 항목 (클라이언트 포함)

**감정 파티클**
- MC 기본 ParticleEffect 사용: HEART, ANGRY_VILLAGER, HAPPY_VILLAGER
- 서버에서 ServerWorld.spawnParticles() 호출

**장비 렌더링**
- CompanionEntity.getEquippedStack(EquipmentSlot) 오버라이드
- 바닐라 BipedEntityRenderer가 자동 렌더

**커스텀 스킨**
- textures/entity/companion.png 리소스 추가
- CompanionEntityRenderer에서 getTexture() 오버라이드

**이름태그 감정 색상**
- getDisplayName() → Formatting.RED(위험)/GREEN(좋음)/YELLOW(경계)

**말할 때 고개 끄덕임**
- TTS 재생 플래그 → pitch ±5도 주기적 변경 (10틱 주기)

## 빌드 설정

- **MC 버전**: 1.21.4
- **Yarn 매핑**: 1.21.4+build.8
- **Fabric Loader**: 0.16.10+
- **Java**: 21
- **Gradle 캐시**: `/home/hyebi/ai/.gradle-user-home`

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```
