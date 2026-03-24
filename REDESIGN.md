# AI 컴패니언 모드 재설계

## 핵심 원칙
- LLM은 "다음에 뭘 할지"만 결정 (플래너)
- 실제 움직이기/캐기/놓기/때리기는 실행기(Executor)가 매 틱 처리
- LLM은 매 틱 호출 안 함. 스킬 완료/실패/방해 때만 호출
- LLM에 보이는 건 20~40개 툴뿐. 기존 Java 파일 2000개는 LLM에 안 보임.

## 아키텍처

```
플레이어 입력 ("나무 캐줘")
    ↓
[LLM 플래너] — 비동기, 0.5~2초
    ↓
{"skill": "mine_block", "args": {"block": "oak_log", "count": 8}}
    ↓
[스킬 실행기] — 매 틱, 동기
    ↓
  pathfind → navigate → mine → collect → 완료
    ↓
완료/실패/방해 이벤트 → [LLM 플래너] 다시 호출
```

## 스킬 목록 (20~40개)

### 이동 (5개)
- goto(x, y, z) — 좌표로 이동
- follow(entity) — 엔티티 따라가기
- stay() — 현재 위치 대기
- explore(direction) — 방향으로 탐험
- flee(entity) — 엔티티로부터 도망

### 수집 (5개)
- mine_block(block, count) — 특정 블록 채굴
- chop_tree(count) — 나무 벌목
- pickup_items(radius) — 주변 아이템 줍기
- fish() — 낚시
- harvest_crops() — 작물 수확

### 전투 (4개)
- attack(entity) — 엔티티 공격
- defend(entity) — 엔티티 보호
- retreat() — 후퇴
- equip_best_weapon() — 최적 무기 장착

### 건축 (4개)
- build_structure(type, origin) — 구조물 건축
- place_block(block, pos) — 블록 배치
- dig_area(size, pos) — 영역 굴착
- light_area(pos, radius) — 영역 조명

### 제작 (3개)
- craft(item, count) — 아이템 제작
- smelt(item, count) — 아이템 제련
- repair(item) — 아이템 수리

### 인벤토리 (3개)
- store(item, container) — 상자에 보관
- take(item, container) — 상자에서 꺼내기
- eat(food) — 음식 먹기

### 동물 (3개)
- feed(entity, food) — 먹이주기
- breed(entity_type) — 번식
- shear(entity) — 양털깎기

### 거래 (2개)
- trade(villager, item) — 거래
- find_villager(profession) — 주민 찾기

### 관찰 (3개)
- scan_area(radius) — 주변 스캔
- check_inventory() — 인벤토리 확인
- report_status() — 상태 보고

### 소통 (2개)
- say(message) — 채팅 메시지
- emote(type) — 감정 표현

## 스킬 실행기 구조

```java
public class SkillExecutor {
    private Skill currentSkill;  // 현재 실행 중인 스킬

    // 매 틱 호출
    void tick(CompanionEntity companion) {
        if (currentSkill == null) return;

        SkillResult result = currentSkill.tick(companion);

        switch (result.status()) {
            case RUNNING -> {} // 계속 진행
            case SUCCESS -> onSkillComplete(companion, result);
            case FAILED -> onSkillFailed(companion, result);
            case INTERRUPTED -> onSkillInterrupted(companion, result);
        }
    }

    // 스킬 완료 → LLM에 다음 스킬 요청
    void onSkillComplete(companion, result) {
        requestNextSkill(companion, "completed: " + result.summary());
    }
}
```

## 각 스킬 예시

```java
public class MineBlockSkill implements Skill {
    private final String blockType;
    private final int targetCount;
    private int minedCount;
    private BlockPos currentTarget;

    SkillResult tick(CompanionEntity companion) {
        // 1. 타겟 없으면 찾기
        if (currentTarget == null) {
            currentTarget = findNearestBlock(companion, blockType);
            if (currentTarget == null) return SkillResult.failed("block_not_found");
        }

        // 2. 타겟까지 이동
        if (companion.squaredDistanceTo(currentTarget) > 4.0) {
            companion.getNavigation().startMovingTo(currentTarget, 1.0);
            return SkillResult.running("navigating");
        }

        // 3. 채굴
        companion.getWorld().breakBlock(currentTarget, true, companion);
        minedCount++;
        currentTarget = null;

        // 4. 목표 달성 확인
        if (minedCount >= targetCount) {
            return SkillResult.success("mined " + minedCount);
        }
        return SkillResult.running("mining " + minedCount + "/" + targetCount);
    }
}
```

## LLM 플래너 입력 (최소 state JSON)

```json
{
    "pos": [100, 64, -20],
    "health": 18.0,
    "hunger": 16,
    "inventory_summary": "oak_log:4, stone_pickaxe:1, bread:3",
    "nearby_blocks": "oak_log:12, stone:45, iron_ore:3",
    "nearby_entities": "zombie:2(dist=15), cow:3(dist=8)",
    "current_skill": "mine_block(oak_log, 8) → 4/8 done",
    "last_event": "skill_complete: mine_block",
    "time": "night",
    "weather": "clear",
    "biome": "plains"
}
```

## LLM 플래너 출력

```json
{
    "skill": "mine_block",
    "args": {"block": "oak_log", "count": 8},
    "speech": "나무 더 캐러 갈게!",
    "reason": "player asked for wood"
}
```

## 리플랜 트리거
- 스킬 완료 (SUCCESS)
- 스킬 실패 (FAILED: block_not_found, tool_broken, inventory_full)
- 방해 (INTERRUPTED: hostile_nearby, health_low, player_command)
- 타임아웃 (스킬이 60초 이상 진행)
- 플레이어 새 명령

## 틱 예산
- 스킬 실행: ~1ms
- 긴급 반사 (용암/낙하/적): ~1ms
- 경로 탐색: ~2ms
- 기타: ~2ms
- 총: ~6ms (8ms 예산 안에)
- LLM 호출: 비동기, 틱 밖에서

## 기존 2000개 파일과의 관계
- 유용한 것만 스킬 내부에서 참조 (PathfindingEngine, InventoryController 등)
- 나머지는 제거하지 않되, 틱 루프에서 호출하지 않음
- 랜덤 50개 분석 결과: A(직접 유용, Minecraft API 호출 있음) 8개(16%), B(나중 유용, 분석/학습 로직) 12개(24%), C(안 씀, 상태 코드 문자열만 반환) 30개(60%)
- 전체 2000개는 미분석. 스킬 구현 과정에서 필요한 것을 그때그때 확인

## 설계 원칙 (이 세션의 교훈)
- 파일 수 늘리기 금지. 스킬 20~40개로 끝.
- 엔진(CompanionBrain) 크기 키우기 금지. 스킬 실행기 호출만.
- 하드코딩 금지. 의도 파악은 LLM만.
- 틱 스레드에서 LLM 호출 금지. 반드시 비동기.
- 작업 전 ARCHITECTURE.md 먼저 읽기.
- 인게임 테스트 없이 "완료" 판단 금지.

## 기존 코드 활용
- ARCHITECTURE.md에 이미 AgentLoop + ToolRegistry(25개 도구) 구조가 설계돼있었음
- agent/AgentLoop.java, agent/tool/impl/*.java 등 관련 코드가 존재
- 새 스킬 실행기를 먼저 완성한 뒤, 기존 코드에서 가져올 게 있는지 확인. 기존 코드에 끌려가지 않기 위함.

## 멀티스텝 계획 예시

"동굴에서 다이아, 철, 석탄 모아와" 같은 복합 명령:
```json
{
    "plan": [
        {"skill": "equip_best_weapon"},
        {"skill": "goto_cave"},
        {"skill": "mine_block", "args": {"block": "diamond_ore", "count": 64}},
        {"skill": "mine_block", "args": {"block": "iron_ore", "count": 64}},
        {"skill": "mine_block", "args": {"block": "coal_ore", "count": 64}}
    ],
    "done_when": "inventory_full",
    "replan_on": ["health_low", "inventory_full", "tool_broken"]
}
```
도중에 상황 바뀌면 LLM이 계획 수정.

## 성능 목표
- 틱: 8ms 이하
- LLM 첫 토큰: 1초 이내
- LLM 전체 응답: 2~4초
- 반복 명령: 캐시로 즉시
- 모델: gpt-4.1-nano (스트리밍)
- max_completion_tokens: 48
- 프롬프트: 1KB 이하

## 구현 순서
1. 새 브랜치 생성 (skill-executor)
2. 설계도(ARCHITECTURE.md) 먼저 읽기
3. 기존 AgentLoop + ToolRegistry 코드 확인
4. SkillExecutor 구현 (매 틱, 현재 스킬 실행)
5. 핵심 스킬 5개 먼저 (goto, mine_block, attack, place_block, follow)
6. LLM 플래너 연결 (비동기, 스킬 완료/실패 시 호출)
7. 인게임 테스트 (따라와, 나무 캐, 집 지어, 좀비 잡아)
8. 나머지 스킬 15~35개 추가
9. 기존 파일 중 유용한 것 파악 후 스킬 내부 부품으로 연결 (전체 분석 필요)
