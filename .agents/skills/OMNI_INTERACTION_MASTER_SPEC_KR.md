# 마인크래프트 전 자연어 상호작용 마스터 스펙 (Codex 작업용)

## 문서 목적
이 문서는 **Fabric 1.21.4 기반 AI Companion 모드**를,  
**“플레이어의 거의 모든 자연어 지시를 이해하고 마인크래프트 안에서 실제 상호작용으로 수행하는 동료”** 로 확장하기 위한 **구현 명세서**다.

이 문서의 목표는 두 가지다.

1. **자연어 이해 범위를 빠짐없이 정의**한다.  
   - 플레이어가 말할 수 있는 지시의 범주를 전부 분해한다.
   - 한국어 구어체, 생략, 지시대명사, 모호한 수량, 상대 위치 표현까지 다룬다.

2. **게임 실행 범위를 빠짐없이 정의**한다.  
   - 블록, 아이템, 엔티티, 컨테이너, 작업대, 전투, 이동, 농사, 거래, 포탈, 정책 변경 등  
     바닐라 플레이에서 자주 쓰는 상호작용 계열을 모두 포함한다.
   - 실제 실행은 **확정된 executor/controller** 만 수행하며,  
     LLM은 **의도 해석 + 고수준 계획 + 파라미터 정규화** 까지만 맡는다.

---

## 핵심 원칙
1. **절대 성공을 미리 말하지 않는다.**  
   실행기에서 성공이 확인되기 전에는 “하려고 한다 / 이동 중이다 / 준비 중이다” 수준으로만 말한다.

2. **상호작용 범위는 ‘하드코딩된 몇 개 명령’이 아니라 ‘카테고리/레지스트리 기반’으로 확장한다.**  
   예: 문/덫문/울타리문/레버/버튼을 각각 따로 박아 넣는 것이 아니라,  
   “토글 가능한 블록군”으로 일반화해서 처리한다.

3. **LLM이 곧바로 마우스 클릭/키입력을 결정하지 않는다.**  
   LLM은 **정규화된 action schema** 를 출력하고,  
   실제 게임 실행은 Java executor가 담당한다.

4. **자연어 이해와 게임 실행은 분리한다.**  
   - NLU 층: 플레이어 발화 → 의도/슬롯/action plan  
   - Runtime 층: plan → 유효성 검사 → task queue → executor 실행

5. **‘모든 자연어’는 ‘모든 문장을 100% 자유롭게 즉시 실행’이 아니라,  
   모든 문장을 다음 셋 중 하나로 안정적으로 분류하는 것** 이다.
   - 실행 가능
   - 추가 확인 필요
   - 이해는 했지만 현재 런타임 미구현

6. **바닐라 상호작용은 block/entity/item family 로 일반화한다.**  
   그래서 새 블록/아이템/엔티티가 추가되어도 같은 family 규칙에 걸리면 자동으로 어느 정도 동작한다.

---

## 현재 번들 기준 런타임 감사
현재 번들에는 이미 다음 뼈대가 있다.

- 채팅/음성 입력 라우팅
- LLM 해석 + 휴리스틱/룰 fallback
- 동료 엔티티
- follow / wait / observe
- combat support
- gather resource
- build structure
- dig terrain
- talkativeness / autonomy / aggression / ask-before-building / teach/learning flags
- memory / relationship / perception 기초
- OpenAI 호출용 런타임 자바 코드
- voice system 인터페이스

하지만 아직 부족한 것이 많다.

### 현재 존재하는 것
- **부분 구현**: follow, wait, observe, combat, gather, build, dig, 상태 보고 일부, 음성 라우팅 뼈대
- **설정 변경 일부**: 말수, 자율성, 공격성, teach/learn, ask-before-building
- **LLM 프롬프트/JSON 구조 일부**: follow/wait/observe/combat/gather/build/talk/status/inventory 중심

### 현재 빠진 것
- 실제 **인벤토리 입출고**
- **컨테이너 조작**
- **제작/제련/양조/인챈트/수리**
- **농사/수확/재파종**
- **동물 상호작용**
- **주민 거래**
- **일반화된 블록 우클릭/토글/표지판/강의대/주크박스 등**
- **보트/광차/탈것**
- **포탈/차원 이동**
- **작업 큐/일시정지/재개**
- **레지스트리 기반 자연어 사전**
- **시선 대상/상호작용 가능한 블록/엔티티 스냅샷**
- **Responses API + Structured Outputs 기반의 강한 schema enforcement**

## 최종 아키텍처 요구사항

### 1) 입력 경로
- 채팅 입력
- 음성 전사 입력
- 필요 시 GUI/버튼/키바인드 보조 입력
- 모든 입력은 동일한 canonical NLU 파이프라인으로 들어간다.

### 2) 자연어 이해 파이프라인
1. **Normalizer**
   - 띄어쓰기 오류, 반복 문자, 조사/어미 변형, 감탄사, 비속어, 영어 섞임, 음성 전사 흔들림 보정
2. **Registry Lexicon**
   - `Registries.BLOCK`, `Registries.ITEM`, `Registries.ENTITY_TYPE` 를 스캔해
     영문 id, 번역명, 한국어 별칭, 태그 기반 카테고리 별칭을 생성
3. **Slot Extractor**
   - 수량, 좌표, 상대 위치, 재료, 위험 규칙, 금지 규칙, 우선순위, 시간 표현 추출
4. **Context Resolver**
   - “이거/저거/여기/저기/방금 말한 거/그 상자/집/포탈” 같은 지시어를
     플레이어 시선, 최근 대화, 기억된 POI, 현재 작업 문맥으로 해석
5. **LLM Canonicalizer**
   - Structured Outputs(JSON Schema)로
     `intent_family`, `subaction`, `slots`, `policy_changes`, `plan[]` 을 출력
6. **Validator / Compiler**
   - 출력된 action 이 실제 runtime capability 와 충돌하는지 검사
   - 불가능한 항목은 clarification 또는 unsupported 로 바꾼다
7. **Task Queue**
   - 단일 directive 대신 큐 기반 task graph 로 실행
   - pause / resume / cancel / reprioritize 지원
8. **Executor**
   - 각 controller 가 실제 게임 상호작용을 수행하고 success/failure/result 를 반환

### 3) Perception / Blackboard 확장
현재 perception snapshot 이 너무 좁다. 최소한 아래가 필요하다.

- 플레이어/동료 위치, 체력, 허기, 이동 상태
- 플레이어 시선(ray cast) 대상 블록/엔티티
- 주변 상호작용 가능한 블록 목록
  - container
  - workstation
  - bed
  - door/fence gate/trapdoor
  - lever/button/bell/jukebox/sign/lectern
  - portal/fluid/fire/hazard
  - crop/farm blocks
- 주변 dropped items
- 주변 passive / neutral / hostile 엔티티 분류
- 주변 light level, time of day, weather
- 기억된 POI 목록(집/포탈/상자/광산/농장/마을)
- 현재 task queue 와 각 task 상태
- 동료 자체 inventory / equipment / durability
- 플레이어로부터 받은 정책
  - 금지 자원
  - 물어봐야 하는 행동
  - 역할 프로필
  - 전투 우선순위

### 4) Runtime 실행 모델
LLM이 바로 “집 완성했다” 같은 거짓말을 하지 못하도록  
반드시 아래 순서를 거친다.

1. `player_utterance`
2. `canonical_action_request`
3. `validator`
4. `task_compiler`
5. `task_queue`
6. `executor_tick`
7. `action_result`
8. `dialogue_response`

---

## 레지스트리 기반 인식 요구사항

### 왜 필요한가
“모든 상호작용”을 하드코딩된 몇 개 명령으로 처리하면 바로 한계가 온다.  
따라서 Codex는 반드시 **registry-driven language layer** 를 추가해야 한다.

### 필수 규칙
- **모든 block/item/entity type 을 런타임 시작 시 수집**한다.
- 각각에 대해 다음 alias source 를 만든다.
  - registry id (`oak_log`, `blast_furnace`, `zombie_villager`)
  - 번역 키
  - lang 리소스 문자열
  - 수동 synonym 사전
  - tag/category 별칭

### 예시
- `oak_log`, `spruce_log`, `birch_log` → “원목/나무/통나무/log”
- `blast_furnace`, `smoker`, `furnace` → “화로/가공대/제련기”
- `sheep`, `cow`, `pig` → “가축/동물”
- `door`, `trapdoor`, `fence_gate` → “문”
- `chest`, `barrel`, `shulker_box` → “상자/보관함”

### 태그/가족 기반 일반화
가능한 모든 곳에서 아래를 우선 사용한다.

- block/item tags
- block/entity class hierarchy
- screen handler / block entity type
- “interactable family” 매핑

즉, 어떤 블록이 **container family** 이면  
그 이름이 처음 보는 모드 블록이어도 최소한
“열기/넣기/꺼내기/정리” 후보로 분류되게 해야 한다.

---

## 자연어 해석 규칙

### 언어
- 기본 응답 언어: 한국어
- 플레이어가 영어/일본어 등 다른 언어를 명확히 쓰면 그 언어를 따라갈 수 있어야 한다.
- 음성 전사 품질이 낮으면 무리해서 실행하지 말고 짧게 되묻는다.

### 한국어 구어체/생략형
반드시 이해해야 하는 표현군 예시:
- 따라와 / 따라와봐 / 붙어 / 내 옆에 / 옆에만 있어
- 멈춰 / 기다려 / 거기 / 잠깐만 / 스탑
- 캐 / 파 / 뚫어 / 부숴 / 치워 / 베어 / 뜯어 / 철거해
- 지어 / 세워 / 놔 / 깔아 / 메워 / 막아 / 달아
- 가져와 / 모아와 / 챙겨 / 집어 / 넣어 / 꺼내 / 정리해
- 싸워 / 처리해 / 막아 / 지켜 / 빠져 / 물러
- 심어 / 갈아 / 수확해 / 다시 심어 / 먹여 / 번식시켜
- 열어 / 닫아 / 눌러 / 당겨 / 켜 / 꺼 / 점화해 / 꺼줘
- 타 / 내려 / 건너 / 안내해 / 돌아가 / 복귀해
- 기억해 / 잊어 / 물어보고 해 / 알아서 해 / 조용히 해

### 지시대명사 해석
- 이거 / 저거 / 여기 / 저기 / 거기 / 저 앞 / 방금 그거 / 아까 그 상자
- 우선순위:
  1. 플레이어 시선 target
  2. 최근 대화에서 언급된 target
  3. 근처 유효 후보
  4. 기억된 POI

### 수량 표현
- 1, 2, 16, 64
- 하나, 두 개, 몇 개, 조금, 많이, 최대한, 반 스택, 한 스택, 두 묶음
- Codex는 이 표현을 `quantity` 로 정규화해야 한다.

### 상대 위치 표현
- 여기, 저기, 네 앞, 내 앞, 왼쪽, 오른쪽, 뒤, 위, 아래, 입구, 침대 옆, 상자 앞, 포탈 옆
- `location_resolver` 로 절대/상대 좌표 또는 landmark reference 로 변환해야 한다.

### 되묻기 규칙
아래 경우에는 무조건 clarification 을 허용한다.
- 파괴적 행동인데 target 이 모호함
- 위험 행동(용암, TNT, 네더, 엔드, 대량 철거)
- 재료가 부족하거나 플레이어 정책과 충돌
- “예쁘게 지어”처럼 너무 추상적인데 실행 plan 이 갈라짐

---

## Intent / Action 모델 요구사항

### High-level intent family
- conversation_social
- follow_positioning
- observation_reporting
- protection_combat
- mining_digging
- gathering_resources
- building_placing
- inventory_storage
- crafting_processing
- farming_crops
- animals_husbandry
- villagers_trade
- exploration_navigation
- transport_riding
- sleep_time_weather
- fluids_fire_hazards
- redstone_utility
- dimension_portal
- memory_learning_policy
- system_voice_task_control

### 각 발화에서 최소 추출해야 하는 것
- intent_family
- subaction
- normalized target/goal
- slots
- risk_level
- whether_clarification_is_required
- canonical plan (1~5 step)
- speech
- confidence

### 출력 포맷 원칙
- JSON only
- schema strict
- enum 은 가능한 한 좁게
- 자유 텍스트는 `speech`, `goal_summary`, `rationale`, `policy_rule`, `memory_text` 정도로 제한

## 슬롯 스키마

- `location`: 절대 좌표, 플레이어 기준 상대 위치, 시선 레이캐스트 대상, 기억된 POI 라벨, 또는 '여기/저기/집/포탈 앞' 같은 자연어 위치
- `quantity`: 정수, 스택/반 스택/조금/많이/최대한 같은 모호 수량 포함
- `radius`: 탐색/작업 반경
- `direction`: 앞/뒤/왼/오/북/남/동/서/위/아래/플레이어 시선 방향
- `entity_filter`: 몹/동물/주민/특정 엔티티 타입/카테고리
- `entity_target`: 고유 엔티티 혹은 플레이어의 시선 대상 엔티티
- `block_target`: 특정 블록/블록 카테고리/시선 대상 블록
- `item_target`: 아이템 이름 또는 카테고리
- `resource_type`: 원목, 돌, 광석, 양털, 식량 등 자원 카테고리
- `container_target`: 상자/배럴/셔커/엔더 상자 등 저장 대상
- `structure_type`: 집, 다리, 벽, 창고, 대피소, 펜스 등
- `material_preference`: 참나무/조약돌/돌벽돌 등 선호 재료
- `style`: 예쁘게/작게/실용적으로/안전하게/빠르게 등 실행 스타일
- `policy_rule`: 금지/허용/우선순위/예산/확인 절차 같은 규칙 문자열
- `priority_rule`: 크리퍼 우선, 원거리 우선 등 전투 우선 규칙
- `detail_level`: 짧게/보통/자세히
- `language`: ko-KR, en-US 등
- `text`: 표지판/메모/기억할 문구
- `bed_target`: 침대 혹은 리스폰 지점 블록
- `portal_type`: nether, end, return
- `recipe`: 제작/제련/양조/작업대 레시피 명칭
- `search_target`: 동굴/숲/물/마을/구조물/생물군계 등 찾고 싶은 대상
- `distance_policy`: 밀착/보통/멀리/정확한 거리 유지
- `task_scope`: 현재 작업/건축 큐/전부/특정 작업 id

## 원자 action 카탈로그

- `CHAT` (dialogue): 텍스트/음성 응답만 수행하고 월드 상태를 바꾸지 않는다.
- `FOLLOW_PLAYER` (movement): 플레이어를 지속 추종한다.
- `WAIT` (movement): 현 위치에서 대기한다.
- `SET_HOLD_POSITION` (movement): 지정 위치를 앵커로 고정한다.
- `MOVE_TO_POS` (movement): 지정 좌표/지점을 향해 이동한다.
- `SET_FOLLOW_DISTANCE` (movement): 추종 거리 규칙을 바꾼다.
- `GUARD_AREA` (movement): 구역을 지키며 위협에 반응한다.
- `PATROL_AREA` (movement): 지정 반경을 순찰한다.
- `REGROUP_WITH_PLAYER` (movement): 작업을 중단하고 플레이어와 합류한다.
- `RETURN_TO_PLAYER` (movement): 즉시 플레이어 곁으로 복귀한다.
- `LEAD_TO_TARGET` (movement): 목적지를 향해 앞장서 이동한다.
- `REPORT_STATUS` (reporting): 현재 상태를 보고한다.
- `REPORT_INVENTORY` (reporting): 인벤토리 요약을 보고한다.
- `INSPECT_LOOK_TARGET` (reporting): 플레이어의 시선 대상 또는 지정 대상을 검사한다.
- `SCAN_AREA` (reporting): 주변 영역을 스캔한다.
- `COUNT_ENTITIES` (reporting): 특정 엔티티/블록 수를 센다.
- `REPORT_WORLD_TIME` (reporting): 시간/낮밤 상태를 보고한다.
- `REPORT_WEATHER` (reporting): 날씨를 보고한다.
- `REPORT_MISSING_REQUIREMENTS` (reporting): 목표 수행에 부족한 재료/조건을 보고한다.
- `MEMORIZE_POI` (memory): 중요 위치를 기억한다.
- `ATTACK_ENTITY` (combat): 지정 엔티티를 공격한다.
- `PROTECT_PLAYER` (combat): 플레이어를 보호한다.
- `ATTACK_HOSTILES_IN_AREA` (combat): 구역 내 적대 몹을 처리한다.
- `SET_COMBAT_PRIORITY` (combat): 전투 우선순위를 바꾼다.
- `STOP_COMBAT` (combat): 공격을 멈춘다.
- `DISENGAGE` (combat): 교전 해제를 시도한다.
- `RETREAT_TO_OWNER` (combat): 플레이어 방향으로 후퇴한다.
- `FALLBACK_TO_SAFE_POS` (combat): 안전 위치로 이동한다.
- `ADJUST_AGGRESSION` (policy): 공격성 수준을 조정한다.
- `SET_COMBAT_STYLE` (combat): 근접/원거리/보수적 스타일을 바꾼다.
- `PICKUP_DROPS` (gather): 주변 드랍 아이템을 줍는다.
- `BREAK_BLOCKS` (break): 지정 블록을 깬다.
- `DIG_AREA` (break): 지정 영역을 판다.
- `FLATTEN_AREA` (break): 지형을 평탄화한다.
- `CLEAR_AREA` (break): 지정 필터에 맞는 블록을 제거한다.
- `DECONSTRUCT_STRUCTURE` (break): 구조물을 해체한다.
- `DIG_TUNNEL` (break): 터널을 판다.
- `DIG_STAIRS_DOWN` (break): 아래로 계단식 통로를 판다.
- `DIG_STAIRS_UP` (break): 위로 계단식 통로를 판다.
- `DIG_QUARRY` (break): 작은 채석장 형태로 판다.
- `CHOP_TREES` (break): 나무를 벌목한다.
- `GATHER_RESOURCE` (gather): 자원 카테고리를 기준으로 수집한다.
- `DELIVER_ITEMS_TO_PLAYER` (inventory): 아이템을 플레이어에게 전달한다.
- `STORE_ITEMS_IN_CONTAINER` (inventory): 아이템을 컨테이너에 보관한다.
- `FETCH_ITEM` (inventory): 아이템을 찾아서 회수한다.
- `SET_RESOURCE_BUDGET` (policy): 사용 금지/보존 수량 규칙을 적용한다.
- `BUILD_STRUCTURE` (build): 구조물을 건설한다.
- `PLACE_UTILITY_BLOCK` (build): 상자/화로/침대/작업대 같은 유틸리티 블록을 설치한다.
- `PLACE_LIGHTS` (build): 광원을 배치한다.
- `BUILD_BRIDGE` (build): 다리/발판을 만든다.
- `BUILD_WALL` (build): 벽을 만든다.
- `BUILD_FENCE` (build): 울타리를 만든다.
- `REPAIR_STRUCTURE` (build): 구조물을 수리한다.
- `FILL_HOLES` (build): 구멍을 메운다.
- `REPLACE_BLOCKS` (build): 재료를 교체한다.
- `CANCEL_BUILD_QUEUE` (build): 건축 큐를 비운다.
- `GIVE_ITEMS_TO_PLAYER` (inventory): 아이템을 플레이어에게 건넨다.
- `TAKE_ITEMS_FROM_PLAYER` (inventory): 플레이어에게서 아이템을 받는다.
- `EQUIP_ITEM` (inventory): 장비를 착용한다.
- `UNEQUIP_ITEM` (inventory): 장비를 해제한다.
- `RETRIEVE_ITEMS_FROM_CONTAINER` (inventory): 컨테이너에서 아이템을 꺼낸다.
- `SORT_INVENTORY` (inventory): 인벤토리/컨테이너를 정리한다.
- `STACK_ITEMS` (inventory): 스택을 압축 정리한다.
- `DROP_ITEMS` (inventory): 아이템을 바닥에 버린다.
- `REPORT_DURABILITY` (inventory): 장비 내구도를 보고한다.
- `CRAFT_RECIPE` (craft): 레시피를 제작한다.
- `SMELT_ITEMS` (craft): 용광로/화로에서 제련한다.
- `COOK_ITEMS` (craft): 훈연/모닥불/화로에서 조리한다.
- `BREW_POTIONS` (craft): 양조한다.
- `ENCHANT_ITEM` (craft): 마법부여한다.
- `REPAIR_OR_COMBINE_ITEM` (craft): 수리/결합/숫돌 정리를 한다.
- `SMITH_UPGRADE` (craft): 대장장이 작업대 업그레이드/장식을 수행한다.
- `USE_WORKSTATION` (craft): 전용 작업대를 사용한다.
- `TILL_SOIL` (farm): 흙을 경작지로 만든다.
- `PLANT_CROPS` (farm): 작물을 심는다.
- `APPLY_BONEMEAL` (farm): 뼛가루를 사용한다.
- `HARVEST_RIPE_CROPS` (farm): 익은 작물만 수확한다.
- `REPLANT_AFTER_HARVEST` (farm): 수확 뒤 재파종한다.
- `BUILD_FARM_PLOT` (farm): 간단한 농장 구획을 만든다.
- `FEED_ANIMALS` (animal): 동물에게 먹이를 준다.
- `BREED_ANIMALS` (animal): 동물을 교배시킨다.
- `SHEAR_ENTITIES` (animal): 양털 등을 깎는다.
- `MILK_ENTITY` (animal): 우유를 짠다.
- `LEASH_ENTITY` (animal): 리드줄을 사용한다.
- `MOVE_ENTITY_TO_AREA` (animal): 엔티티를 목표 구역으로 유도한다.
- `TAME_ENTITY` (animal): 길들인다.
- `MOUNT_ENTITY` (animal): 탈것/엔티티에 탑승한다.
- `DISMOUNT_ENTITY` (animal): 탑승 상태를 해제한다.
- `HARVEST_HONEY` (animal): 꿀을 채취한다.
- `HARVEST_HONEYCOMB` (animal): 벌집에서 벌집 조각을 채취한다.
- `SEARCH_FOR_POI` (explore): 근처 관심 지점(마을, 동굴, 숲 등)을 찾는다.
- `OPEN_VILLAGER_TRADE` (trade): 주민 거래 화면을 연다.
- `REPORT_BEST_TRADES` (trade): 좋은 거래 후보를 보고한다.
- `EXECUTE_TRADE` (trade): 실제 거래를 수행한다.
- `ASSIGN_WORKSTATION` (trade): 주민 작업대를 연결한다.
- `SCOUT_AHEAD` (explore): 짧은 정찰을 수행한다.
- `SET_HOME_POI` (explore): 집/기지 위치를 설정한다.
- `RETURN_TO_POI` (explore): 기억된 위치로 복귀한다.
- `BOARD_BOAT` (transport): 보트에 탑승한다.
- `BOARD_MINECART` (transport): 광차에 탑승한다.
- `PLACE_BOAT` (transport): 보트를 설치한다.
- `PLACE_MINECART` (transport): 광차를 설치한다.
- `SLEEP_IN_BED` (sleep): 침대에서 잔다.
- `SET_RESPAWN_POINT` (sleep): 스폰 지점을 설정한다.
- `SEEK_SHELTER` (sleep): 가까운 대피처를 찾는다.
- `WAIT_UNTIL_DAY` (sleep): 낮까지 안전하게 대기한다.
- `FILL_BUCKET` (fluid): 버킷에 액체를 담는다.
- `EMPTY_BUCKET` (fluid): 버킷의 액체를 비운다.
- `EXTINGUISH_FIRE` (fluid): 불을 끈다.
- `IGNITE_BLOCK_OR_PORTAL` (fluid): 불 또는 포탈을 점화한다.
- `BLOCK_FLUID_FLOW` (fluid): 물/용암 흐름을 막는다.
- `MAKE_SAFE_PATH` (fluid): 위험 지형을 건널 수 있게 만든다.
- `TOGGLE_BLOCK` (utility): 문/덫문/레버/버튼처럼 토글 가능한 블록을 조작한다.
- `USE_BLOCK` (utility): 블록 우클릭 상호작용을 한다.
- `WRITE_SIGN` (utility): 표지판/간판에 글을 쓴다.
- `READ_SIGN` (utility): 표지판/책/강의대를 읽는다.
- `INSERT_ITEM` (utility): 블록/엔티티에 아이템을 넣는다.
- `EXTRACT_ITEM` (utility): 블록/엔티티에서 아이템을 뺀다.
- `PLACE_REDSTONE_COMPONENT` (utility): 기본 레드스톤 부품을 놓는다.
- `BUILD_NETHER_PORTAL` (portal): 네더 포탈을 구축한다.
- `ENTER_PORTAL` (portal): 포탈에 진입한다.
- `RETURN_VIA_PORTAL` (portal): 기억된 포탈 경로로 돌아온다.
- `PREPARE_LOADOUT` (portal): 차원/전투용 장비 체크리스트를 준비한다.
- `MEMORIZE_RULE` (memory): 행동 규칙을 저장한다.
- `FORGET_RULE_OR_POI` (memory): 기억된 규칙/위치를 삭제한다.
- `SET_TEACH_MODE` (memory): 가르침 모드를 토글한다.
- `SET_LEARNING_MODE` (memory): 학습 모드를 토글한다.
- `ADJUST_TALKATIVENESS` (policy): 말수 정책을 조정한다.
- `ADJUST_AUTONOMY` (policy): 자율성 정책을 조정한다.
- `SET_ASK_BEFORE_BUILDING` (policy): 건축 전 확인 정책을 바꾼다.
- `SET_POLICY` (policy): 범용 행동 정책을 갱신한다.
- `SET_ROLE_PROFILE` (policy): 역할 프로필을 지정한다.
- `SET_LANGUAGE_POLICY` (policy): 응답 언어 정책을 바꾼다.
- `REPORT_TASK_QUEUE` (task): 현재 작업 큐를 보고한다.
- `CANCEL_TASK` (task): 현재 작업 또는 특정 작업을 취소한다.
- `PAUSE_TASK` (task): 작업을 일시정지한다.
- `RESUME_TASK` (task): 일시정지된 작업을 재개한다.
- `SET_VOICE_POLICY` (voice): 음성 출력 정책을 바꾼다.
- `SET_SUBTITLE_POLICY` (voice): 자막 출력 정책을 바꾼다.
- `REPORT_DIAGNOSTICS` (diagnostics): 왜 막혔는지, 어떤 제약이 있는지 보고한다.
- `ENTER_STANDBY_MODE` (task): 호출 전까지 저활동 대기 상태로 전환한다.

## 7. 대화/사회적 상호작용 (`conversation_social`)
- 목적: 이름 부르기, 인사, 대답, 감정 표현, 계획 설명, 반복/요약, 언어 전환까지 자연스럽게 처리한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `Dialogue/Response layer`

### 필수 subaction 목록
#### `greet` — 인사/호출
- 필요 슬롯: `address_style`
- executor 후보: `CHAT`
- 위험도: low
- 예시 발화: “안녕” / “동료야” / “거기 있지?” / “헤이” / “잘 잤어?”

#### `smalltalk` — 잡담/질문
- 필요 슬롯: `topic`
- executor 후보: `CHAT`
- 위험도: low
- 예시 발화: “지금 기분 어때?” / “오늘은 뭐 하고 싶어?” / “여기 예쁘지?” / “무서워?” / “배고파 보여?”

#### `ask_identity` — 정체/능력 질문
- 필요 슬롯: `question_type`
- executor 후보: `CHAT`, `REPORT_STATUS`
- 위험도: low
- 예시 발화: “너 지금 뭐 할 수 있어?” / “넌 누구야?” / “지금 맡은 일 뭐야?” / “내 옆에서 뭘 보고 있어?” / “너 역할이 뭐야?”

#### `gratitude` — 감사/칭찬
- 필요 슬롯: 없음
- executor 후보: `CHAT`
- 위험도: low
- 예시 발화: “고마워” / “잘했어” / “최고다” / “덕분에 살았다”

#### `apology_repair` — 사과/관계 회복
- 필요 슬롯: 없음
- executor 후보: `CHAT`
- 위험도: low
- 예시 발화: “미안” / “아까 화내서 미안” / “내가 잘못 말했어”

#### `plan_explanation` — 계획 설명/요약
- 필요 슬롯: `scope`
- executor 후보: `CHAT`, `REPORT_STATUS`
- 위험도: low
- 예시 발화: “방금 한 말 이해한 거 다시 말해봐” / “계획을 짧게 말해줘” / “한 줄로 요약해” / “다시 설명해”

#### `repeat_last` — 반복/재진술
- 필요 슬롯: 없음
- executor 후보: `CHAT`
- 위험도: low
- 예시 발화: “다시 말해줘” / “못 들었어” / “방금 말 반복해” / “천천히 다시”

#### `language_switch` — 언어 전환
- 필요 슬롯: `language`
- executor 후보: `CHAT`, `SET_LANGUAGE_POLICY`
- 위험도: low
- 예시 발화: “앞으로 한국어로만 말해” / “영어로 대답해” / “내 말 따라 같은 언어로 말해”


## 8. 이동/위치/포메이션 (`follow_positioning`)
- 목적: 플레이어 추종, 정지, 지정 위치 이동, 거리 유지, 경비, 순찰, 합류, 복귀를 지원한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `MovementController`

### 필수 subaction 목록
#### `follow_player` — 따라오기
- 필요 슬롯: `distance_policy`
- executor 후보: `FOLLOW_PLAYER`
- 위험도: low
- 예시 발화: “따라와” / “내 옆에 있어” / “너무 멀어지지 마” / “계속 붙어다녀”

#### `hold_position` — 대기/정지
- 필요 슬롯: `duration`
- executor 후보: `WAIT`, `SET_HOLD_POSITION`
- 위험도: low
- 예시 발화: “여기서 기다려” / “멈춰” / “거기 서 있어” / “잠깐만 그 자리”

#### `go_to_point` — 특정 지점 이동
- 필요 슬롯: `location`
- executor 후보: `MOVE_TO_POS`
- 위험도: low
- 예시 발화: “여기로 와” / “저기까지 가” / “문 앞에 서” / “내가 보는 블록으로 가”

#### `keep_distance` — 거리 유지
- 필요 슬롯: `distance_policy`
- executor 후보: `SET_FOLLOW_DISTANCE`
- 위험도: low
- 예시 발화: “좀 떨어져 있어” / “더 바짝 붙어” / “항상 반 블록 옆에 있어” / “세 칸 거리 유지해”

#### `guard_area` — 구역 경비
- 필요 슬롯: `location`, `radius`
- executor 후보: `GUARD_AREA`
- 위험도: medium
- 예시 발화: “이 상자 지켜” / “입구를 지켜” / “침대 근처 경계해” / “여기 주변 감시해”

#### `patrol_area` — 근처 순찰
- 필요 슬롯: `location`, `radius`
- executor 후보: `PATROL_AREA`
- 위험도: medium
- 예시 발화: “여기 한 바퀴 돌아봐” / “집 주변 순찰해” / “펜스 라인 따라 돌면서 봐”

#### `regroup_return` — 합류/복귀
- 필요 슬롯: `location`
- executor 후보: `REGROUP_WITH_PLAYER`, `RETURN_TO_PLAYER`
- 위험도: low
- 예시 발화: “다시 와” / “당장 내 옆으로 복귀” / “작업 멈추고 합류해” / “돌아와”

#### `lead_way` — 앞장서기/길 안내
- 필요 슬롯: `goal`, `location`
- executor 후보: `LEAD_TO_TARGET`
- 위험도: medium
- 예시 발화: “앞장서” / “집으로 안내해” / “동굴 쪽으로 길 잡아” / “마을 쪽으로 먼저 가”


## 9. 관찰/보고/질의응답 (`observation_reporting`)
- 목적: 현재 상태, 인벤토리, 주변 위험, 바라보는 대상, 시간/날씨/목표 진행도를 즉시 보고한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `Perception+Reporting`

### 필수 subaction 목록
#### `status_report` — 상태 보고
- 필요 슬롯: `detail_level`
- executor 후보: `REPORT_STATUS`
- 위험도: low
- 예시 발화: “상태 보고” / “지금 뭐 하고 있어?” / “현재 임무 알려줘” / “체력 괜찮아?”

#### `inventory_report` — 인벤토리 보고
- 필요 슬롯: `filter`
- executor 후보: `REPORT_INVENTORY`
- 위험도: low
- 예시 발화: “뭐 들고 있어?” / “인벤 보여줘” / “나무 몇 개 있어?” / “도구 내구도 어때?”

#### `inspect_target` — 바라보는 대상 확인
- 필요 슬롯: `raycast_target`
- executor 후보: `INSPECT_LOOK_TARGET`
- 위험도: low
- 예시 발화: “이거 뭐야?” / “내가 보는 블록 확인해” / “저 몹 뭐지?” / “저기 있는 상자 봐”

#### `scan_area` — 영역 스캔
- 필요 슬롯: `location`, `radius`
- executor 후보: `SCAN_AREA`
- 위험도: low
- 예시 발화: “주변 좀 살펴봐” / “근처 위험한 거 있어?” / “이 근방 구조물 보여?” / “근처에 몹 있나 봐”

#### `count_entities` — 개수 세기
- 필요 슬롯: `entity_filter`
- executor 후보: `COUNT_ENTITIES`
- 위험도: low
- 예시 발화: “양 몇 마리야?” / “근처 적 몇 마리 있어?” / “상자 몇 개 보이냐” / “나무 몇 그루 있지?”

#### `report_time_weather` — 시간/날씨 보고
- 필요 슬롯: 없음
- executor 후보: `REPORT_WORLD_TIME`, `REPORT_WEATHER`
- 위험도: low
- 예시 발화: “지금 밤이야?” / “비 와?” / “곧 해 질까?” / “언제 자면 돼?”

#### `missing_requirements` — 부족 재료/조건 확인
- 필요 슬롯: `goal`
- executor 후보: `REPORT_MISSING_REQUIREMENTS`
- 위험도: low
- 예시 발화: “이 집 지으려면 뭐 부족해?” / “침대 만들 재료 있어?” / “지금 포탈 만들 수 있어?”

#### `remember_poi_request` — 위치 기억 요청
- 필요 슬롯: `location`, `label`
- executor 후보: `MEMORIZE_POI`
- 위험도: low
- 예시 발화: “여기를 집으로 기억해” / “이 상자 위치 기억해” / “포탈 자리 저장해”


## 10. 전투/보호/위협 대응 (`protection_combat`)
- 목적: 적 식별, 우선순위 공격, 플레이어 보호, 경계, 후퇴, 전투 중 말투 축소를 수행한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `CombatController`

### 필수 subaction 목록
#### `attack_target` — 표적 공격
- 필요 슬롯: `entity_target`
- executor 후보: `ATTACK_ENTITY`
- 위험도: medium
- 예시 발화: “저 좀비 공격해” / “저 크리퍼부터 잡아” / “거미 처리해” / “저놈 죽여”

#### `protect_player` — 플레이어 보호
- 필요 슬롯: `threat_policy`
- executor 후보: `PROTECT_PLAYER`
- 위험도: medium
- 예시 발화: “나 지켜” / “내 주변 적 처리해” / “맞기 전에 막아” / “앞에서 받아줘”

#### `defend_area` — 구역 방어
- 필요 슬롯: `location`, `radius`
- executor 후보: `GUARD_AREA`, `ATTACK_HOSTILES_IN_AREA`
- 위험도: medium
- 예시 발화: “집 주변 방어해” / “농장 지켜” / “침대 근처 적 나오면 막아”

#### `target_priority` — 우선순위 변경
- 필요 슬롯: `priority_rule`
- executor 후보: `SET_COMBAT_PRIORITY`
- 위험도: low
- 예시 발화: “크리퍼 먼저” / “원거리부터 처리해” / “마녀는 피하고 스켈레톤부터” / “아기 좀비 우선”

#### `stop_combat` — 전투 중지
- 필요 슬롯: 없음
- executor 후보: `STOP_COMBAT`, `DISENGAGE`
- 위험도: low
- 예시 발화: “공격 멈춰” / “건드리지 마” / “전투 끊어” / “싸우지 마”

#### `retreat` — 후퇴/도주
- 필요 슬롯: `location`
- executor 후보: `RETREAT_TO_OWNER`, `FALLBACK_TO_SAFE_POS`
- 위험도: medium
- 예시 발화: “빠져” / “뒤로 와” / “후퇴해” / “살아서 돌아와”

#### `combat_style` — 전투 성향 변경
- 필요 슬롯: `style`
- executor 후보: `ADJUST_AGGRESSION`, `SET_COMBAT_STYLE`
- 위험도: low
- 예시 발화: “더 공격적으로” / “보수적으로 싸워” / “무리하지 마” / “가까이 붙지 말고 견제해”

#### `loot_after_combat` — 전투 후 전리품 수습
- 필요 슬롯: `pickup_policy`
- executor 후보: `PICKUP_DROPS`
- 위험도: low
- 예시 발화: “끝나면 드랍도 주워” / “전투 후 아이템 챙겨” / “경험치도 먹어”


## 11. 채굴/굴착/벌목/철거 (`mining_digging`)
- 목적: 블록 파괴 계열을 모두 일반화해서 채굴, 평탄화, 터널, 계단, 벌목, 철거를 지원한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `BreakController`

### 필수 subaction 목록
#### `mine_specific` — 특정 블록 채굴
- 필요 슬롯: `block_target`, `quantity`, `location`
- executor 후보: `BREAK_BLOCKS`
- 위험도: medium
- 예시 발화: “석탄 캐와” / “저 철광석 캐” / “내가 보는 돌 부숴” / “구리 보이면 캐”

#### `dig_here` — 여기 파기
- 필요 슬롯: `location`, `shape`
- executor 후보: `DIG_AREA`
- 위험도: medium
- 예시 발화: “여기 파” / “이 아래로 파” / “이 칸만 파줘” / “바닥 열어”

#### `flatten_area` — 평탄화
- 필요 슬롯: `location`, `radius`, `height_rule`
- executor 후보: `FLATTEN_AREA`
- 위험도: medium
- 예시 발화: “여기 평평하게 만들어” / “이 근처 땅 고르게 해” / “집터 평탄화해”

#### `clear_area` — 영역 정리/철거
- 필요 슬롯: `location`, `radius`, `filter`
- executor 후보: `CLEAR_AREA`, `DECONSTRUCT_STRUCTURE`
- 위험도: medium
- 예시 발화: “이 주변 싹 치워” / “이 오두막 철거해” / “쓸모없는 블록 다 부숴” / “펜스만 제거해”

#### `tunnel_forward` — 터널 파기
- 필요 슬롯: `direction`, `length`, `height`, `width`
- executor 후보: `DIG_TUNNEL`
- 위험도: medium
- 예시 발화: “앞으로 터널 뚫어” / “두 칸 높이로 파” / “여기서 북쪽으로 갱도 만들어”

#### `stairs_down` — 광산 계단 파기
- 필요 슬롯: `direction`, `depth`
- executor 후보: `DIG_STAIRS_DOWN`, `DIG_STAIRS_UP`
- 위험도: medium
- 예시 발화: “아래로 계단 파” / “광산 내려가는 길 만들어” / “지상까지 계단 내”

#### `quarry` — 작은 채석장
- 필요 슬롯: `location`, `width`, `depth`
- executor 후보: `DIG_QUARRY`
- 위험도: high
- 예시 발화: “여기 5x5로 파줘” / “얕은 채석장 만들어” / “이 구역 통째로 파”

#### `chop_tree` — 벌목
- 필요 슬롯: `tree_type`, `quantity`
- executor 후보: `CHOP_TREES`
- 위험도: low
- 예시 발화: “나무 베어와” / “참나무 원목 모아” / “숲에서 통나무 챙겨” / “큰 나무부터 잘라”


## 12. 자원 수집/회수/전달 (`gathering_resources`)
- 목적: 원목, 돌, 광물, 흙, 모래, 점토, 양털, 식량, 드랍 아이템 등 수집과 전달을 지원한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `GatherController`

### 필수 subaction 목록
#### `gather_resource` — 자원 수집
- 필요 슬롯: `resource_type`, `quantity`, `location`
- executor 후보: `GATHER_RESOURCE`
- 위험도: low
- 예시 발화: “나무 좀 모아와” / “모래 가져와” / “양털 모아” / “식량 구해와”

#### `pickup_drops` — 떨어진 아이템 줍기
- 필요 슬롯: `item_filter`, `location`
- executor 후보: `PICKUP_DROPS`
- 위험도: low
- 예시 발화: “바닥 아이템 줍자” / “드랍된 거 다 챙겨” / “내 주변 아이템 모아”

#### `bring_to_player` — 플레이어에게 전달
- 필요 슬롯: `item_filter`
- executor 후보: `DELIVER_ITEMS_TO_PLAYER`
- 위험도: low
- 예시 발화: “모은 거 나한테 줘” / “전부 넘겨” / “원목만 건네”

#### `stash_to_container` — 상자에 보관
- 필요 슬롯: `container_target`, `item_filter`
- executor 후보: `STORE_ITEMS_IN_CONTAINER`
- 위험도: low
- 예시 발화: “이 상자에 넣어” / “광물은 여기 보관해” / “잡템은 배럴에 넣어”

#### `fetch_specific_item` — 특정 아이템 회수
- 필요 슬롯: `item_target`, `source_location`
- executor 후보: `FETCH_ITEM`
- 위험도: medium
- 예시 발화: “상자에서 횃불 가져와” / “침대 하나 꺼내와” / “도끼 찾아와”

#### `resource_budget` — 자원 예산/보존
- 필요 슬롯: `item_filter`, `budget_rule`
- executor 후보: `SET_RESOURCE_BUDGET`
- 위험도: low
- 예시 발화: “다이아는 쓰지 마” / “철은 16개 남겨” / “참나무 반 스택은 보존해”


## 13. 건축/배치/설치/수리 (`building_placing`)
- 목적: 집, 벽, 다리, 조명, 작업대, 저장고, 울타리, 바닥/지붕, 간단한 장식과 수리를 지원한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `BuildController`

### 필수 subaction 목록
#### `build_structure` — 구조물 건설
- 필요 슬롯: `structure_type`, `material_preference`, `location`, `size`
- executor 후보: `BUILD_STRUCTURE`
- 위험도: medium
- 예시 발화: “여기 집 지어” / “작은 창고 만들어” / “간단한 대피소 지어” / “이 자리에 오두막”

#### `place_utility` — 유틸리티 블록 설치
- 필요 슬롯: `block_target`, `location`
- executor 후보: `PLACE_UTILITY_BLOCK`
- 위험도: low
- 예시 발화: “여기 상자 놔” / “화로 설치해” / “침대 놓아” / “작업대 깔아”

#### `light_area` — 조명 배치
- 필요 슬롯: `location`, `radius`, `light_source`
- executor 후보: `PLACE_LIGHTS`
- 위험도: low
- 예시 발화: “횃불 설치해” / “집 주변 밝게 해” / “스폰 방지용으로 불 밝혀”

#### `bridge_gap` — 다리/발판 만들기
- 필요 슬롯: `start`, `end`, `material_preference`
- executor 후보: `BUILD_BRIDGE`
- 위험도: medium
- 예시 발화: “여기 건너는 다리 놔” / “강 위로 다리 만들어” / “앞에 발판 깔아”

#### `wall_or_fence` — 벽/울타리
- 필요 슬롯: `location`, `shape`, `material_preference`
- executor 후보: `BUILD_WALL`, `BUILD_FENCE`
- 위험도: low
- 예시 발화: “여기 울타리 쳐” / “농장 둘레막 만들어” / “적 못 오게 벽 세워”

#### `repair_damage` — 수리/메우기
- 필요 슬롯: `location`, `filter`
- executor 후보: `REPAIR_STRUCTURE`, `FILL_HOLES`
- 위험도: low
- 예시 발화: “구멍 메워” / “터진 벽 수리해” / “바닥 다시 깔아” / “부서진 데 고쳐”

#### `replace_material` — 재료 교체
- 필요 슬롯: `from_material`, `to_material`, `location`
- executor 후보: `REPLACE_BLOCKS`
- 위험도: medium
- 예시 발화: “흙 대신 돌로 바꿔” / “임시 블록 걷고 나무로 교체해”

#### `cancel_build` — 건축 중지
- 필요 슬롯: 없음
- executor 후보: `CANCEL_BUILD_QUEUE`
- 위험도: low
- 예시 발화: “건설 멈춰” / “그만 짓자” / “빌드 취소”


## 14. 인벤토리/장비/보관 (`inventory_storage`)
- 목적: 아이템 주고받기, 장비 착용, 도구 교체, 상자 입출고, 정렬, 드롭, 내구도 확인을 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `InventoryController`

### 필수 subaction 목록
#### `give_item_to_player` — 플레이어에게 주기
- 필요 슬롯: `item_target`, `quantity`
- executor 후보: `GIVE_ITEMS_TO_PLAYER`
- 위험도: low
- 예시 발화: “횃불 좀 줘” / “도끼 나한테 넘겨” / “모은 철 전부 줘”

#### `take_item_from_player` — 플레이어에게서 받기
- 필요 슬롯: `item_target`, `quantity`
- executor 후보: `TAKE_ITEMS_FROM_PLAYER`
- 위험도: low
- 예시 발화: “이 곡괭이 받아” / “블록 받아서 써” / “내가 던진 거 챙겨”

#### `equip_item` — 장비 착용/교체
- 필요 슬롯: `item_target`, `slot`
- executor 후보: `EQUIP_ITEM`, `UNEQUIP_ITEM`
- 위험도: low
- 예시 발화: “검 들어” / “방패 착용해” / “곡괭이로 바꿔” / “헬멧 써”

#### `store_items` — 상자 보관
- 필요 슬롯: `container_target`, `item_filter`
- executor 후보: `STORE_ITEMS_IN_CONTAINER`
- 위험도: low
- 예시 발화: “광물은 이 상자에 넣어” / “음식은 배럴에 넣어” / “잡템 정리해”

#### `retrieve_items` — 상자에서 꺼내기
- 필요 슬롯: `container_target`, `item_target`, `quantity`
- executor 후보: `RETRIEVE_ITEMS_FROM_CONTAINER`
- 위험도: low
- 예시 발화: “상자에서 화살 꺼내” / “철 8개 가져와” / “배럴에서 씨앗 꺼내”

#### `sort_inventory` — 정렬/스택 정리
- 필요 슬롯: `scope`
- executor 후보: `SORT_INVENTORY`, `STACK_ITEMS`
- 위험도: low
- 예시 발화: “인벤 정리해” / “상자 좀 정렬해” / “같은 거끼리 묶어”

#### `drop_item` — 아이템 버리기
- 필요 슬롯: `item_target`, `quantity`
- executor 후보: `DROP_ITEMS`
- 위험도: medium
- 예시 발화: “흙은 버려” / “잡초 다 버려” / “돌 반 스택만 떨궈”

#### `durability_report` — 내구도 확인
- 필요 슬롯: `item_filter`
- executor 후보: `REPORT_DURABILITY`
- 위험도: low
- 예시 발화: “도구 상태 어때?” / “곡괭이 내구도 확인해” / “방어구 얼마나 남았어?”


## 15. 제작/가공/작업대 계열 (`crafting_processing`)
- 목적: 제작대, 화로, 훈연기, 용광로, 양조기, 마법부여대, 모루, 숫돌, 제련대, 석재 절단기, 직조기, 지도 제작대, 제작기까지 포함한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `Crafting+Processing controllers`

### 필수 subaction 목록
#### `craft_recipe` — 아이템 제작
- 필요 슬롯: `recipe`, `quantity`
- executor 후보: `CRAFT_RECIPE`
- 위험도: low
- 예시 발화: “횃불 만들어” / “상자 하나 제작해” / “빵 좀 만들어” / “곡괭이 만들어”

#### `smelt_or_cook` — 화로 가공
- 필요 슬롯: `recipe`, `quantity`, `station_type`
- executor 후보: `SMELT_ITEMS`, `COOK_ITEMS`
- 위험도: low
- 예시 발화: “철 녹여” / “고기 구워” / “모래를 유리로” / “금 제련해”

#### `brew_potion` — 양조
- 필요 슬롯: `recipe`, `quantity`
- executor 후보: `BREW_POTIONS`
- 위험도: medium
- 예시 발화: “회복 포션 만들어” / “화염 저항 양조해” / “물약 재료 넣어”

#### `enchant_item` — 마법부여
- 필요 슬롯: `item_target`, `enchant_goal`
- executor 후보: `ENCHANT_ITEM`
- 위험도: medium
- 예시 발화: “곡괭이 인챈트해” / “가급적 효율 붙여” / “검에 날카로움 노려”

#### `repair_combine` — 수리/결합
- 필요 슬롯: `item_target`, `station_type`
- executor 후보: `REPAIR_OR_COMBINE_ITEM`
- 위험도: low
- 예시 발화: “모루로 수리해” / “숫돌로 인챈트 지워” / “같은 곡괭이 합쳐”

#### `smith_upgrade` — 제련대 업그레이드
- 필요 슬롯: `item_target`, `upgrade_type`
- executor 후보: `SMITH_UPGRADE`
- 위험도: medium
- 예시 발화: “네더라이트 업그레이드 해” / “갑옷에 장식 붙여”

#### `workstation_specific` — 전용 작업대 사용
- 필요 슬롯: `station_type`, `recipe`
- executor 후보: `USE_WORKSTATION`
- 위험도: low
- 예시 발화: “석재 절단기로 계단 만들어” / “직조기로 배너 바꿔” / “지도 확대해” / “크래프터 설정해”

#### `report_missing_recipe_inputs` — 부족 재료 보고
- 필요 슬롯: `recipe`
- executor 후보: `REPORT_MISSING_REQUIREMENTS`
- 위험도: low
- 예시 발화: “침대 만들 재료 부족한 거 알려줘” / “이 포션 재료 뭐 모자라?”


## 16. 농사/작물/수확 (`farming_crops`)
- 목적: 호미질, 씨앗 심기, 성장 촉진, 익은 작물 수확, 재파종, 농장 정리, 사탕수수/대나무/켈프/네더 사마귀까지 포함한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `FarmController`

### 필수 subaction 목록
#### `till_soil` — 밭 갈기
- 필요 슬롯: `location`, `radius`
- executor 후보: `TILL_SOIL`
- 위험도: low
- 예시 발화: “여기 밭 갈아” / “농장 자리 만들자” / “이 줄 전부 경작해”

#### `plant_crops` — 씨앗/작물 심기
- 필요 슬롯: `crop_type`, `location`, `quantity`
- executor 후보: `PLANT_CROPS`
- 위험도: low
- 예시 발화: “밀 씨앗 심어” / “감자 심어” / “네더 사마귀 심어” / “대나무 라인 만들자”

#### `apply_bonemeal` — 뼛가루 사용
- 필요 슬롯: `crop_type`, `location`
- executor 후보: `APPLY_BONEMEAL`
- 위험도: low
- 예시 발화: “여기 성장 촉진해” / “이 나무 키워” / “작물 빨리 키워”

#### `harvest_ripe` — 익은 것만 수확
- 필요 슬롯: `crop_type`, `location`
- executor 후보: `HARVEST_RIPE_CROPS`
- 위험도: low
- 예시 발화: “익은 밀만 수확해” / “당근 다 캬” / “자란 사탕수수 잘라”

#### `replant_after_harvest` — 수확 후 재파종
- 필요 슬롯: `crop_type`
- executor 후보: `REPLANT_AFTER_HARVEST`
- 위험도: low
- 예시 발화: “수확하고 다시 심어” / “농장 유지해” / “비면 바로 재파종해”

#### `collect_farm_drops` — 농장 드랍 수거
- 필요 슬롯: `location`
- executor 후보: `PICKUP_DROPS`
- 위험도: low
- 예시 발화: “밭 드랍 다 주워” / “농장 아이템 정리해”

#### `build_farm_plot` — 간단 농장 건설
- 필요 슬롯: `crop_type`, `size`, `location`
- executor 후보: `BUILD_FARM_PLOT`
- 위험도: medium
- 예시 발화: “작은 밀밭 만들어” / “감자 농장 만들어” / “네더 사마귀 구역 짓자”


## 17. 동물/목축/사육 (`animals_husbandry`)
- 목적: 먹이 주기, 교배, 울타리 이동, 양털 깎기, 우유 짜기, 끈, 말/낙타/라마/늑대/고양이 계열 기본 상호작용을 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `AnimalController`

### 필수 subaction 목록
#### `feed_animals` — 먹이 주기
- 필요 슬롯: `entity_filter`, `food_item`
- executor 후보: `FEED_ANIMALS`
- 위험도: low
- 예시 발화: “양 먹여” / “소한테 밀 줘” / “말한테 건초 줘”

#### `breed_animals` — 교배
- 필요 슬롯: `entity_filter`, `quantity`
- executor 후보: `BREED_ANIMALS`
- 위험도: low
- 예시 발화: “소 번식시켜” / “양 두 마리 교배해” / “닭 늘려”

#### `shear_sheep` — 양털 깎기
- 필요 슬롯: `entity_filter`
- executor 후보: `SHEAR_ENTITIES`
- 위험도: low
- 예시 발화: “양털 깎아” / “양들 털 벗겨” / “색깔 양 먼저 깎아”

#### `milk_cow` — 우유 짜기
- 필요 슬롯: `entity_filter`
- executor 후보: `MILK_ENTITY`
- 위험도: low
- 예시 발화: “소에서 우유 받아” / “버킷으로 우유 짜”

#### `leash_and_move` — 묶고 이동
- 필요 슬롯: `entity_filter`, `location`
- executor 후보: `LEASH_ENTITY`, `MOVE_ENTITY_TO_AREA`
- 위험도: low
- 예시 발화: “양 여기로 끌고 와” / “말을 펜스로 데려와” / “소를 우리 안으로 옮겨”

#### `tame_or_mount` — 길들이기/탑승
- 필요 슬롯: `entity_filter`
- executor 후보: `TAME_ENTITY`, `MOUNT_ENTITY`, `DISMOUNT_ENTITY`
- 위험도: medium
- 예시 발화: “말 길들여” / “낙타 타” / “내려”

#### `protect_livestock` — 가축 보호
- 필요 슬롯: `location`
- executor 후보: `GUARD_AREA`
- 위험도: low
- 예시 발화: “우리 동물들 지켜” / “축사 주변 경계해”

#### `bee_honey` — 벌/꿀 관리
- 필요 슬롯: `location`
- executor 후보: `HARVEST_HONEY`, `HARVEST_HONEYCOMB`
- 위험도: medium
- 예시 발화: “벌집에서 꿀 채취해” / “벌통 털지 말고 안전하게 꿀만 받아”


## 18. 마을/주민/거래 (`villagers_trade`)
- 목적: 마을 찾기, 주민 거래, 좋은 거래 확인, 마을 보호, 작업대 연결을 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `TradeController`

### 필수 subaction 목록
#### `find_village` — 마을 찾기
- 필요 슬롯: `search_radius`
- executor 후보: `SEARCH_FOR_POI`
- 위험도: medium
- 예시 발화: “근처 마을 찾아” / “주민 있는 곳 없나 봐” / “마을 방향 확인해”

#### `open_trade` — 거래 열기
- 필요 슬롯: `villager_filter`
- executor 후보: `OPEN_VILLAGER_TRADE`
- 위험도: low
- 예시 발화: “저 주민이랑 거래해” / “사서 거래 열어” / “농부랑 교환하자”

#### `best_trade_report` — 좋은 거래 보고
- 필요 슬롯: `villager_filter`
- executor 후보: `REPORT_BEST_TRADES`
- 위험도: low
- 예시 발화: “가장 좋은 거래 뭐야?” / “에메랄드 이득 나는 거래 찾아”

#### `perform_trade` — 실제 거래
- 필요 슬롯: `trade_target`, `quantity`
- executor 후보: `EXECUTE_TRADE`
- 위험도: medium
- 예시 발화: “빵 팔고 에메랄드 받아” / “종이로 거래해” / “책장 교환해”

#### `protect_village` — 마을 보호
- 필요 슬롯: `location`
- executor 후보: `GUARD_AREA`, `ATTACK_HOSTILES_IN_AREA`
- 위험도: medium
- 예시 발화: “마을 지켜” / “주민 공격하는 적 막아” / “골렘 건드리지 마”

#### `assign_workstation` — 작업대 연결
- 필요 슬롯: `station_type`, `villager_filter`
- executor 후보: `PLACE_UTILITY_BLOCK`, `ASSIGN_WORKSTATION`
- 위험도: medium
- 예시 발화: “이 주민한테 제련대 붙여” / “사서 만들 작업대 놔”


## 19. 탐험/길찾기/웨이포인트 (`exploration_navigation`)
- 목적: 앞 정찰, 동굴/숲/물/구조물/기지 탐색, 귀환, 좌표 기억, 반경 탐색을 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `ExploreController`

### 필수 subaction 목록
#### `scout_ahead` — 앞 정찰
- 필요 슬롯: `direction`, `distance`
- executor 후보: `SCOUT_AHEAD`
- 위험도: medium
- 예시 발화: “앞 좀 보고 와” / “저 능선 넘어 뭐 있는지 봐” / “조금만 정찰해”

#### `search_for_resource_area` — 자원/지형 찾기
- 필요 슬롯: `search_target`, `search_radius`
- executor 후보: `SEARCH_FOR_POI`
- 위험도: medium
- 예시 발화: “숲 찾아” / “물 있는 곳 찾아” / “동굴 입구 보이면 알려” / “사막 방향 확인해”

#### `set_home` — 기지 지정
- 필요 슬롯: `location`, `label`
- executor 후보: `SET_HOME_POI`, `MEMORIZE_POI`
- 위험도: low
- 예시 발화: “여길 집으로 정해” / “베이스 저장해” / “여기가 본진이야 기억해”

#### `return_home` — 기지 복귀
- 필요 슬롯: `label`
- executor 후보: `RETURN_TO_POI`
- 위험도: medium
- 예시 발화: “집으로 돌아가” / “본진 복귀” / “아까 저장한 포탈로 가”

#### `escort_back` — 플레이어 귀환 유도
- 필요 슬롯: `destination`
- executor 후보: `LEAD_TO_TARGET`, `REGROUP_WITH_PLAYER`
- 위험도: medium
- 예시 발화: “집까지 안내해” / “길 잃었어 돌아가자” / “포탈로 데려가”

#### `mark_waypoint` — 길목/위치 기억
- 필요 슬롯: `location`, `label`
- executor 후보: `MEMORIZE_POI`
- 위험도: low
- 예시 발화: “여길 광산 입구로 기억해” / “이 좌표 저장해” / “이 상자를 보급소로 저장”

#### `map_local_area` — 주변 개요 파악
- 필요 슬롯: `radius`
- executor 후보: `SCAN_AREA`, `SEARCH_FOR_POI`
- 위험도: low
- 예시 발화: “주변 지형 개요 말해줘” / “근처 뭐가 있는지 정리해” / “가까운 위험 요소 알려줘”


## 20. 이동 수단/탑승 (`transport_riding`)
- 목적: 보트, 광차, 말/낙타 탑승, 탑승 보조, 내리기, 수로/레일 접근을 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `TransportController`

### 필수 subaction 목록
#### `board_boat` — 보트 탑승
- 필요 슬롯: `boat_target`
- executor 후보: `BOARD_BOAT`
- 위험도: low
- 예시 발화: “보트 타” / “배에 올라” / “이 배 타고 따라와”

#### `board_minecart` — 광차 탑승
- 필요 슬롯: `cart_target`
- executor 후보: `BOARD_MINECART`
- 위험도: low
- 예시 발화: “광차 타” / “레일 타고 가”

#### `mount_ridable` — 탈것 탑승
- 필요 슬롯: `entity_filter`
- executor 후보: `MOUNT_ENTITY`
- 위험도: low
- 예시 발화: “말 타” / “낙타 타” / “라마는 타지 마”

#### `dismount` — 하차
- 필요 슬롯: 없음
- executor 후보: `DISMOUNT_ENTITY`
- 위험도: low
- 예시 발화: “내려” / “하차해” / “말에서 내려”

#### `lead_mount` — 탈것 끌고 오기
- 필요 슬롯: `entity_filter`, `location`
- executor 후보: `LEASH_ENTITY`, `MOVE_ENTITY_TO_AREA`
- 위험도: low
- 예시 발화: “말 여기 데려와” / “보트 끌고 와”

#### `transport_assist` — 이동 보조 구조물
- 필요 슬롯: `location`
- executor 후보: `BUILD_BRIDGE`, `PLACE_BOAT`, `PLACE_MINECART`
- 위험도: medium
- 예시 발화: “강 건널 보트 놔” / “레일 위에 광차 올려” / “건너기 쉽게 해”


## 21. 수면/시간/날씨 대응 (`sleep_time_weather`)
- 목적: 잠자기, 스폰 설정, 낮까지 대기, 비/밤/팬텀 대응, 임시 대피소를 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `SleepShelterController`

### 필수 subaction 목록
#### `sleep_now` — 잠자기
- 필요 슬롯: `bed_target`
- executor 후보: `SLEEP_IN_BED`
- 위험도: low
- 예시 발화: “자자” / “침대에서 자” / “밤 넘기자”

#### `set_spawn` — 스폰 설정
- 필요 슬롯: `bed_target`
- executor 후보: `SET_RESPAWN_POINT`
- 위험도: low
- 예시 발화: “이 침대로 스폰 잡아” / “여기 부활 지점 설정”

#### `wait_until_day` — 낮까지 버티기
- 필요 슬롯: 없음
- executor 후보: `SEEK_SHELTER`, `WAIT_UNTIL_DAY`
- 위험도: low
- 예시 발화: “아침까지 버티자” / “낮 될 때까지 숨어” / “해 뜰 때까지 대기”

#### `seek_shelter` — 비/밤 대피
- 필요 슬롯: `location`
- executor 후보: `SEEK_SHELTER`
- 위험도: low
- 예시 발화: “비 피하자” / “임시 대피소 들어가” / “밤이니까 안전한 곳으로”

#### `phantom_prevention` — 팬텀 대비
- 필요 슬롯: 없음
- executor 후보: `REPORT_WORLD_TIME`, `SEEK_SHELTER`, `SLEEP_IN_BED`
- 위험도: low
- 예시 발화: “팬텀 오기 전에 자자” / “오래 안 잤는지 확인해”


## 22. 물/용암/불/위험물 처리 (`fluids_fire_hazards`)
- 목적: 양동이 채우기/비우기, 화재 진압, 불 붙이기, 용암/물 차단, 위험 회피를 지원한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `HazardUtilityController`

### 필수 subaction 목록
#### `fill_bucket` — 양동이 채우기
- 필요 슬롯: `fluid_type`, `location`
- executor 후보: `FILL_BUCKET`
- 위험도: low
- 예시 발화: “물 떠와” / “용암 담아” / “버킷 채워”

#### `empty_bucket` — 양동이 비우기
- 필요 슬롯: `fluid_type`, `location`
- executor 후보: `EMPTY_BUCKET`
- 위험도: medium
- 예시 발화: “여기 물 뿌려” / “용암 여기 놔” / “버킷 비워”

#### `extinguish_fire` — 불 끄기
- 필요 슬롯: `location`
- executor 후보: `EXTINGUISH_FIRE`
- 위험도: low
- 예시 발화: “불 꺼” / “화재 진압해” / “저 불길 없애”

#### `ignite_fire` — 불 붙이기
- 필요 슬롯: `location`, `target_type`
- executor 후보: `IGNITE_BLOCK_OR_PORTAL`
- 위험도: medium
- 예시 발화: “캠프파이어 켜” / “포탈 점화해” / “불 붙여”

#### `block_fluid` — 물/용암 막기
- 필요 슬롯: `location`, `material_preference`
- executor 후보: `BLOCK_FLUID_FLOW`
- 위험도: medium
- 예시 발화: “용암 막아” / “물 새는 거 틀어막아” / “흐름 차단해”

#### `make_safe_path` — 안전 통로 만들기
- 필요 슬롯: `location`
- executor 후보: `MAKE_SAFE_PATH`
- 위험도: medium
- 예시 발화: “여기 안전하게 건너게 해” / “용암 옆 길 정리해” / “낙사 방지해”


## 23. 레드스톤/토글/유틸리티 블록 (`redstone_utility`)
- 목적: 문/덫문/울타리문, 버튼/레버, 종, 주크박스, 표지판, 강의대, 차원 리스폰 앵커, 비콘 등의 상호작용을 일반화한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `UtilityBlockController`

### 필수 subaction 목록
#### `toggle_block` — 열기/닫기/토글
- 필요 슬롯: `block_target`, `location`
- executor 후보: `TOGGLE_BLOCK`
- 위험도: low
- 예시 발화: “문 열어” / “문 닫아” / “레버 내려” / “버튼 눌러” / “덫문 닫아”

#### `ring_bell` — 종/신호
- 필요 슬롯: `location`
- executor 후보: `USE_BLOCK`
- 위험도: low
- 예시 발화: “종 쳐” / “벨 울려”

#### `sign_text` — 표지판/글쓰기
- 필요 슬롯: `location`, `text`
- executor 후보: `WRITE_SIGN`, `READ_SIGN`
- 위험도: low
- 예시 발화: “표지판에 집이라고 써” / “저 표지판 읽어” / “경고문 달아”

#### `lectern_or_bookshelf` — 강의대/책장 상호작용
- 필요 슬롯: `location`, `book_action`
- executor 후보: `USE_BLOCK`, `INSERT_ITEM`, `EXTRACT_ITEM`
- 위험도: low
- 예시 발화: “책 꽂아” / “저 책 꺼내” / “강의대 책 넘겨”

#### `jukebox` — 주크박스
- 필요 슬롯: `record_item`
- executor 후보: `USE_BLOCK`, `INSERT_ITEM`, `EXTRACT_ITEM`
- 위험도: low
- 예시 발화: “음악 틀어” / “레코드 넣어” / “주크박스 멈춰”

#### `respawn_anchor_beacon` — 특수 유틸리티
- 필요 슬롯: `location`, `item_target`
- executor 후보: `USE_BLOCK`, `INSERT_ITEM`
- 위험도: medium
- 예시 발화: “리스폰 앵커 충전해” / “비콘 설정 열어”

#### `simple_redstone_place` — 간단 레드스톤 배치
- 필요 슬롯: `block_target`, `location`
- executor 후보: `PLACE_REDSTONE_COMPONENT`
- 위험도: medium
- 예시 발화: “레드스톤 가루 깔아” / “리피터 놓아” / “관측기 여기 설치”


## 24. 차원/포탈 (`dimension_portal`)
- 목적: 네더 포탈 건설·점화·통과, 포탈 위치 기억, 엔드 준비, 무리한 차원 이동 방지 정책을 포함한다.
- 현재 번들 상태: **missing**
- 주 담당 controller: `PortalController`

### 필수 subaction 목록
#### `build_nether_portal` — 네더 포탈 만들기
- 필요 슬롯: `location`, `material_preference`
- executor 후보: `BUILD_NETHER_PORTAL`
- 위험도: high
- 예시 발화: “여기 네더 포탈 만들어” / “포탈 틀 세워” / “흑요석으로 포탈 짓자”

#### `light_portal` — 포탈 점화
- 필요 슬롯: `location`
- executor 후보: `IGNITE_BLOCK_OR_PORTAL`
- 위험도: medium
- 예시 발화: “포탈 켜” / “점화해” / “불 붙여서 열어”

#### `enter_portal` — 포탈 진입
- 필요 슬롯: `portal_type`
- executor 후보: `ENTER_PORTAL`
- 위험도: high
- 예시 발화: “네더 들어가” / “포탈 타” / “반대편으로 넘어가”

#### `return_dimension` — 원래 차원 복귀
- 필요 슬롯: `portal_type`
- executor 후보: `RETURN_VIA_PORTAL`
- 위험도: high
- 예시 발화: “오버월드로 돌아와” / “다시 집 차원으로 와”

#### `prepare_for_dimension` — 차원 준비
- 필요 슬롯: `portal_type`
- executor 후보: `REPORT_MISSING_REQUIREMENTS`, `PREPARE_LOADOUT`
- 위험도: medium
- 예시 발화: “네더 갈 준비 해” / “엔드 가기 전에 필요한 거 말해”

#### `remember_portal` — 포탈 위치 기억
- 필요 슬롯: `location`, `label`
- executor 후보: `MEMORIZE_POI`
- 위험도: low
- 예시 발화: “이 포탈 기억해” / “집 포탈로 저장”


## 25. 기억/학습/정책/행동 성향 (`memory_learning_policy`)
- 목적: 무엇을 기억할지, 무엇을 잊을지, 어떤 행동을 허용/금지할지, 말투/자율성/공격성을 조절한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `Memory/Policy layer`

### 필수 subaction 목록
#### `remember_fact` — 사실/규칙 기억
- 필요 슬롯: `memory_text`
- executor 후보: `MEMORIZE_RULE`
- 위험도: low
- 예시 발화: “다이아는 절대 쓰지 마 기억해” / “이 상자는 내 개인 상자야 기억해” / “여기가 집이다”

#### `forget_fact` — 기억 삭제
- 필요 슬롯: `memory_text`
- executor 후보: `FORGET_RULE_OR_POI`
- 위험도: low
- 예시 발화: “방금 규칙 잊어” / “그 집 좌표는 지워” / “아까 저장한 거 삭제해”

#### `teach_mode_toggle` — 가르침 모드
- 필요 슬롯: `enabled`
- executor 후보: `SET_TEACH_MODE`
- 위험도: low
- 예시 발화: “가르침 모드 켜” / “내가 보여주는 대로 배워” / “티치 모드 꺼”

#### `learning_mode_toggle` — 학습 모드
- 필요 슬롯: `enabled`
- executor 후보: `SET_LEARNING_MODE`
- 위험도: low
- 예시 발화: “스스로 배워” / “학습 모드 켜” / “관찰만 하고 배우지 마”

#### `talkativeness` — 말수 조절
- 필요 슬롯: `level`
- executor 후보: `ADJUST_TALKATIVENESS`
- 위험도: low
- 예시 발화: “말 좀 줄여” / “더 자주 말해” / “필요할 때만 말해”

#### `autonomy` — 자율성 조절
- 필요 슬롯: `level`
- executor 후보: `ADJUST_AUTONOMY`
- 위험도: low
- 예시 발화: “알아서 좀 해” / “항상 물어보고 해” / “내가 시킬 때만 움직여”

#### `ask_before_building` — 사전 확인 정책
- 필요 슬롯: `enabled`
- executor 후보: `SET_ASK_BEFORE_BUILDING`
- 위험도: low
- 예시 발화: “짓기 전에 꼭 물어봐” / “이제 건축은 물어보지 말고 해”

#### `combat_policy` — 전투 정책
- 필요 슬롯: `policy_rule`
- executor 후보: `SET_POLICY`
- 위험도: low
- 예시 발화: “크리퍼는 가까이 가지 마” / “내가 맞을 때만 싸워” / “주민 근처에선 공격하지 마”

#### `resource_policy` — 자원 사용 금지/허용
- 필요 슬롯: `policy_rule`
- executor 후보: `SET_RESOURCE_BUDGET`, `SET_POLICY`
- 위험도: low
- 예시 발화: “TNT는 쓰지 마” / “용암 사용 금지” / “다이아 도구는 비상시에만 써”

#### `role_assignment` — 역할 부여
- 필요 슬롯: `role_name`
- executor 후보: `SET_ROLE_PROFILE`
- 위험도: low
- 예시 발화: “이제 넌 광부 역할이야” / “오늘은 건축 도우미 해” / “농장 담당 맡아”


## 26. 음성/작업 큐/시스템 제어 (`system_voice_task_control`)
- 목적: 작업 취소·일시정지·재개, 현재 큐 확인, 음성/자막 정책, 진단 보고를 지원한다.
- 현재 번들 상태: **partial**
- 주 담당 controller: `Task+Voice system`

### 필수 subaction 목록
#### `show_task_queue` — 현재 작업 보기
- 필요 슬롯: 없음
- executor 후보: `REPORT_TASK_QUEUE`
- 위험도: low
- 예시 발화: “지금 할 일 목록 보여줘” / “작업 큐 뭐 남았어?” / “현재 단계 말해”

#### `cancel_task` — 작업 취소
- 필요 슬롯: `task_scope`
- executor 후보: `CANCEL_TASK`
- 위험도: low
- 예시 발화: “지금 작업 취소” / “그만해” / “방금 명령 취소” / “건설 멈추고 원복은 하지 마”

#### `pause_resume` — 일시정지/재개
- 필요 슬롯: `enabled`
- executor 후보: `PAUSE_TASK`, `RESUME_TASK`
- 위험도: low
- 예시 발화: “잠깐 멈춰” / “이어서 해” / “일단 보류” / “다시 시작”

#### `voice_policy` — 음성/자막 정책
- 필요 슬롯: `voice_rule`
- executor 후보: `SET_VOICE_POLICY`, `SET_SUBTITLE_POLICY`
- 위험도: low
- 예시 발화: “음성만 써” / “채팅도 같이 보여줘” / “말은 하지 말고 자막만”

#### `diagnostics` — 진단/로그
- 필요 슬롯: `detail_level`
- executor 후보: `REPORT_DIAGNOSTICS`
- 위험도: low
- 예시 발화: “지금 왜 못 하고 있는지 말해” / “막힌 이유 설명해” / “경로 못 찾는 거야?”

#### `despawn_or_standby` — 대기 상태
- 필요 슬롯: `mode`
- executor 후보: `ENTER_STANDBY_MODE`
- 위험도: low
- 예시 발화: “조용히 대기해” / “호출할 때까지 쉬어” / “스탠바이”


## 블록/엔티티 family 일반화 요구사항

### 블록 family

#### `toggleable_blocks`
- 설명: 열기/닫기/켜기/끄기/누르기/당기기 가능한 블록
- 예시: door, trapdoor, fence_gate, lever, button, note_block, jukebox, bell, candle, campfire, copper_bulb
- 자연어 동사 예시: 열어, 닫아, 켜, 꺼, 눌러, 당겨, 울려, 재생해, 멈춰
- 기본 executor: `TOGGLE_BLOCK or USE_BLOCK`

#### `containers`
- 설명: 아이템 저장/입출고 가능한 블록
- 예시: chest, barrel, shulker_box, ender_chest, hopper, dropper, dispenser, crafter, chiseled_bookshelf, decorated_pot
- 자연어 동사 예시: 열어, 넣어, 꺼내, 정리해, 옮겨
- 기본 executor: `STORE_ITEMS_IN_CONTAINER / RETRIEVE_ITEMS_FROM_CONTAINER / SORT_INVENTORY`

#### `workstations`
- 설명: 제작/가공/강화용 블록
- 예시: crafting_table, furnace, blast_furnace, smoker, campfire, stonecutter, loom, cartography_table, smithing_table, grindstone, anvil, brewing_stand, enchanting_table, crafter, fletching_table
- 자연어 동사 예시: 만들어, 제련해, 구워, 양조해, 인챈트해, 수리해, 업그레이드해
- 기본 executor: `CRAFT_RECIPE / SMELT_ITEMS / COOK_ITEMS / BREW_POTIONS / ENCHANT_ITEM / REPAIR_OR_COMBINE_ITEM / SMITH_UPGRADE / USE_WORKSTATION`

#### `crop_and_plant_blocks`
- 설명: 성장 단계가 있거나 수확/재파종이 가능한 블록
- 예시: wheat, carrots, potatoes, beetroots, melon, pumpkin, sweet_berry_bush, nether_wart, sugar_cane, bamboo, kelp, cocoa, cave_vines
- 자연어 동사 예시: 심어, 수확해, 뼛가루 줘, 재파종해, 정리해
- 기본 executor: `PLANT_CROPS / HARVEST_RIPE_CROPS / REPLANT_AFTER_HARVEST / APPLY_BONEMEAL`

#### `fluid_fire_blocks`
- 설명: 물/용암/불/캠프파이어/포탈처럼 흐름이나 점화/소화가 핵심인 블록
- 예시: water, lava, fire, campfire, soul_campfire, nether_portal, respawn_anchor, cauldron
- 자연어 동사 예시: 담아, 비워, 꺼, 붙여, 막아, 점화해, 충전해
- 기본 executor: `FILL_BUCKET / EMPTY_BUCKET / EXTINGUISH_FIRE / IGNITE_BLOCK_OR_PORTAL / BLOCK_FLUID_FLOW / USE_BLOCK`

#### `utility_special_blocks`
- 설명: 수면, 부활, 정보 표시, 장식, 음악 등 특수 유틸리티
- 예시: bed, lectern, sign, hanging_sign, beacon, lodestone, respawn_anchor, item_frame, armor_stand, painting, beehive, bee_nest
- 자연어 동사 예시: 자, 읽어, 써, 설정해, 기억해, 채취해, 갈아입혀
- 기본 executor: `SLEEP_IN_BED / READ_SIGN / WRITE_SIGN / USE_BLOCK / INSERT_ITEM / EXTRACT_ITEM / HARVEST_HONEY`

#### `transport_blocks`
- 설명: 레일/보트 배치 지점/사다리/발판 등 이동 보조
- 예시: rail, powered_rail, detector_rail, ladder, scaffolding, water, ice
- 자연어 동사 예시: 타, 올라, 내려, 설치해, 건너게 해
- 기본 executor: `BOARD_MINECART / BUILD_BRIDGE / PLACE_BOAT / PLACE_MINECART / MAKE_SAFE_PATH`


### 엔티티 family

#### `hostiles`
- 설명: HostileEntity 및 위협 몹
- 예시: zombie, skeleton, creeper, spider, witch, enderman
- 자연어 동사 예시: 공격해, 막아, 우선 처치해, 피해
- 기본 executor: `ATTACK_ENTITY / PROTECT_PLAYER / SET_COMBAT_PRIORITY / DISENGAGE`

#### `passive_animals`
- 설명: AnimalEntity 계열
- 예시: cow, sheep, pig, chicken, rabbit, goat, camel, llama
- 자연어 동사 예시: 먹여, 교배해, 깎아, 우유 짜, 옮겨, 태워
- 기본 executor: `FEED_ANIMALS / BREED_ANIMALS / SHEAR_ENTITIES / MILK_ENTITY / LEASH_ENTITY / MOUNT_ENTITY`

#### `tameables`
- 설명: TameableEntity 및 유사 상호작용 엔티티
- 예시: wolf, cat, horse, donkey, mule, parrot
- 자연어 동사 예시: 길들여, 앉혀, 따라오게 해, 타
- 기본 executor: `TAME_ENTITY / MOUNT_ENTITY / MOVE_ENTITY_TO_AREA / SET_POLICY`

#### `villagers_merchants`
- 설명: Villager, WanderingTrader, MerchantEntity
- 예시: villager, wandering_trader
- 자연어 동사 예시: 거래해, 좋은 거래 찾아, 작업대 연결해, 지켜
- 기본 executor: `OPEN_VILLAGER_TRADE / REPORT_BEST_TRADES / EXECUTE_TRADE / ASSIGN_WORKSTATION / GUARD_AREA`

#### `vehicles`
- 설명: 보트/광차/체스트보트 등 이동 수단
- 예시: boat, chest_boat, minecart, chest_minecart, furnace_minecart
- 자연어 동사 예시: 타, 내려, 가져와, 설치해
- 기본 executor: `BOARD_BOAT / BOARD_MINECART / DISMOUNT_ENTITY / LEASH_ENTITY / PLACE_BOAT / PLACE_MINECART`

## 현재 번들 기준 파일 단위 수정 계획

아래는 **현재 ZIP 구조를 유지하면서 확장**하는 권장 방향이다.

### A. 기존 파일 수정
1. `src/main/java/dev/aicompanion/mod/dialogue/DialogueIntentType.java`
   - 현재의 소수 enum 를 확장하거나, 더 나은 방법으로 `IntentFamily` + `SubactionType` 2단계 enum 로 분리
2. `src/main/java/dev/aicompanion/mod/dialogue/DialogueIntent.java`
   - `slots`, `policyChanges`, `clarificationRequired`, `taskQueueOps`, `canonicalActions[]` 추가
3. `src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java`
   - Chat Completions 의 단순 JSON mode 대신
     Responses API + Structured Outputs(json_schema) 로 이관
   - `available_actions`, `available_families`, `registry aliases`, `world snapshot` 포함
4. `prompts/companion_system_prompt.txt`
   - 현재 10개 내외 intent 중심에서, 본 문서의 full action ontology 반영
5. `prompts/output_schema.json`
   - `intent_family`, `subaction`, `slots`, `plan[]`, `clarification_required`, `unsupported_reason`, `policy_changes` 포함으로 교체
6. `src/main/java/dev/aicompanion/mod/ai/CompanionPerceptionSnapshot.java`
   - 시선 대상, interactable blocks, nearby items, POI, task queue, inventory snapshot, utility blocks, weather/time 정보 추가
7. `src/main/java/dev/aicompanion/mod/ai/CompanionPerceptionSystem.java`
   - 상기 snapshot 채우기
8. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java`
   - 단일 directive tick 에서 task queue 기반 orchestration 으로 확장
9. `src/main/java/dev/aicompanion/mod/behavior/CompanionDirective.java`
   - 유지하더라도 high-level default mode 로만 축소
10. `src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java`
    - voice/subtitle policy, resource budget, disallowed actions, role profile, combat priority, follow distance, private storage rules 추가
11. `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
    - registry/tag 기반 자원 카테고리로 일반화
12. `src/main/java/dev/aicompanion/mod/build/DigController.java`
    - flatten/tunnel/stairs/quarry/chop_tree/deconstruct 로 일반화
13. `src/main/java/dev/aicompanion/mod/build/BuildController.java`
    - utility placement, bridge, fence, wall, repair, fill holes, replace blocks 지원
14. `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
    - target priority, protect area, disengage, loot-after-combat, ranged/melee policy 확장
15. `src/main/java/dev/aicompanion/mod/gather/InventoryController.java`
    - 실제 동료 inventory abstraction + chest IO + give/take/drop/sort/equip 로 확장
16. `src/main/java/dev/aicompanion/mod/dialogue/CompanionInteractionRuntime.java`
    - chat/voice 공통 NLU 파이프라인으로 통합
17. `src/main/java/dev/aicompanion/mod/voice/*`
    - voice policy 와 transcription clarification 정책 추가

### B. 신규 권장 파일/패키지
1. `src/main/java/dev/aicompanion/mod/nlu/RegistryLexicon.java`
2. `src/main/java/dev/aicompanion/mod/nlu/AliasDictionary.java`
3. `src/main/java/dev/aicompanion/mod/nlu/SlotExtractor.java`
4. `src/main/java/dev/aicompanion/mod/nlu/ContextResolver.java`
5. `src/main/java/dev/aicompanion/mod/nlu/ActionCompiler.java`
6. `src/main/java/dev/aicompanion/mod/task/TaskQueue.java`
7. `src/main/java/dev/aicompanion/mod/task/TaskRequest.java`
8. `src/main/java/dev/aicompanion/mod/task/TaskResult.java`
9. `src/main/java/dev/aicompanion/mod/task/TaskStatus.java`
10. `src/main/java/dev/aicompanion/mod/task/TaskQueueController.java`
11. `src/main/java/dev/aicompanion/mod/controller/MovementController.java`
12. `src/main/java/dev/aicompanion/mod/controller/InteractionController.java`
13. `src/main/java/dev/aicompanion/mod/controller/InventoryTaskController.java`
14. `src/main/java/dev/aicompanion/mod/controller/CraftingController.java`
15. `src/main/java/dev/aicompanion/mod/controller/FarmController.java`
16. `src/main/java/dev/aicompanion/mod/controller/AnimalController.java`
17. `src/main/java/dev/aicompanion/mod/controller/TradeController.java`
18. `src/main/java/dev/aicompanion/mod/controller/ExploreController.java`
19. `src/main/java/dev/aicompanion/mod/controller/TransportController.java`
20. `src/main/java/dev/aicompanion/mod/controller/PortalController.java`
21. `src/main/java/dev/aicompanion/mod/controller/UtilityBlockController.java`
22. `src/main/java/dev/aicompanion/mod/controller/HazardUtilityController.java`
23. `src/main/java/dev/aicompanion/mod/policy/PolicyStore.java`
24. `src/main/java/dev/aicompanion/mod/policy/ResourceBudgetRule.java`
25. `src/test/java/dev/aicompanion/mod/nlu/NluGoldenSetTest.java`
26. `src/test/resources/nlu_golden_set_kr.json`

### C. 레지스트리/태그/패밀리 기반 구현 규칙
- 절대 “나무, 돌, 철, 문, 상자” 같은 몇 개 문자열만으로 끝내지 말 것
- 가능한 곳에서 registry id / translation key / tag / class hierarchy 로 일반화할 것
- family mapping 은 블록/아이템/엔티티마다 추가 가능하게 externalized config 또는 code map 으로 관리할 것

---

## 작업 순서 권장

### 1단계: NLU 뼈대
- RegistryLexicon
- SlotExtractor
- ContextResolver
- Intent schema 교체
- Responses API + Structured Outputs 이관

### 2단계: 실행기 일반화
- TaskQueue
- ActionCompiler
- Movement / Interaction / Inventory / Break / Build / Combat 통합 실행

### 3단계: 생존 플레이 핵심 상호작용
- inventory
- container IO
- crafting
- smelting/cooking
- farming
- animals
- utility blocks

### 4단계: 중급 상호작용
- villagers
- transport
- portals
- dimension prep
- redstone utility

### 5단계: 테스트/회귀 방지
- golden utterance tests
- prompt/schema tests
- controller unit tests
- regression tests for existing follow/build/gather/dig/combat

## 수용 기준 (Acceptance Bar)

아래 조건을 만족해야 “자연어로 상호작용한다”고 볼 수 있다.

1. **같은 뜻의 다양한 한국어 표현**을 동일 canonical action 으로 정규화한다.
2. **시선 대상 / 최근 문맥 / 기억된 위치**를 이용해  
   “이거/저기/아까 그 상자/집” 을 해석한다.
3. **실행기 없는 행동은 거짓 성공 없이**  
   `clarification_required` 또는 `unsupported_reason` 으로 처리한다.
4. **기존 기능 회귀가 없어야 한다.**
   - follow
   - wait
   - observe
   - combat
   - gather
   - build
   - dig
5. **플레이어 정책을 지킨다.**
   - 금지 자원 사용 금지
   - 물어봐야 하는 행동은 선확인
   - 위험한 행동은 짧게 재질문
6. **전투/위험 상황에서는 말이 짧아진다.**
7. **작업 큐가 보인다.**
   - 현재 작업
   - 다음 작업
   - 취소/일시정지/재개 가능
8. **음성과 채팅이 같은 의미 체계를 공유한다.**

---

## 구현 시 금지사항
- 성공 미확인 상태에서 완료 발화
- executor 없는 행동을 있는 척하기
- 하드코딩된 소수 키워드에만 의존
- 모든 것을 LLM 자유 텍스트에 맡기기
- 위험한 행동을 target 확인 없이 즉시 실행
- build green 무시
- 기존 ZIP 구조를 이유 없이 전면 폐기

---

## 테스트 전략

### 1. NLU golden tests
- 이 문서와 함께 제공하는 `nlu_golden_set_kr.json` 을 기반으로
  utterance → expected intent_family / subaction / slots 를 검증한다.

### 2. Prompt/schema tests
- Structured Outputs 가 schema 를 벗어나지 않는지 검증
- 미구현 action 을 enum 에 넣지 않았는지 검증
- clarification / unsupported 경로가 schema 상 존재하는지 검증

### 3. Controller unit tests
- inventory IO
- crafting station routing
- break/build family mapping
- interactable block family mapping
- task queue cancel/pause/resume

### 4. Regression tests
- 기존 follow/build/gather/dig/combat 테스트와 충돌하지 않아야 한다.

---

## Codex에 대한 최종 지시
Codex는 이 문서를 “참고 문서”로만 읽지 말고,  
**실제 코드 구조와 prompt/schema/test/runtime 을 바꾸는 구현 명세**로 사용해야 한다.

특히 다음을 반드시 만족해야 한다.

1. **작업 결과물은 문서가 아니라 코드**여야 한다.
2. **모든 도메인에 대해 최소한 이해 가능한 parser path** 가 존재해야 한다.
3. **당장 완전 자동화가 어려운 도메인도**
   - 이해 가능
   - schema 에 표현 가능
   - 명시적으로 unsupported 또는 clarification 가능
   - 추후 executor 를 꽂을 자리 확보
   상태여야 한다.
4. **레지스트리 기반 사전과 family mapping** 을 먼저 넣어야 한다.
5. **Responses API + Structured Outputs** 로 출력 강제를 강화해야 한다.