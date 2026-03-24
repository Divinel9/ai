# 팀장 지시서 — 설계/감독/검증 (코덱스 완료 후 실행)

## 역할
- 코딩 최소화, 설계/검증/조율 집중
- 코덱스 TODO 주석 처리 (ActionRegistry 연결 등)
- 최종 전체 빌드 검증

---

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기
2. 각 TASK_CODEX*.md 체크리스트 완료 여부 확인
3. 완료된 코덱스 작업부터 검증 → 다음 팀장 작업 진행

---

## 소유 파일
- `coordination/*`
- `src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java`
- `src/main/java/dev/aicompanion/mod/dialogue/SlotExtractor.java` (Phase 3 신규)
- `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java`

---

## 작업 목록

### [A] Phase 2 완료 검증 (코덱스 작업 완료 후 순서대로)
- [ ] CODEX1 완료 확인 → `./gradlew test --tests "dev.aicompanion.mod.combat.*"`
- [ ] CODEX2 완료 확인 → `./gradlew test --tests "dev.aicompanion.mod.build.Dig*"`
- [ ] CODEX3 완료 확인 → `./gradlew test --tests "dev.aicompanion.mod.build.Build*"`
- [ ] 전체 `./gradlew build --no-parallel` 통과

### [B] ActionRegistry — 코덱스 TODO 주석 처리
각 코덱스가 남긴 `// TODO(*→LEAD)` 주석을 찾아 연결:
- [ ] `PROTECT_PLAYER` 액션 등록 → CombatController protect_player 분기 호출
- [ ] `STOP_COMBAT` 액션 등록 → CombatController stop_combat 분기 호출
- [ ] `PICKUP_DROPS` 액션 등록 → GatherController pickup 호출
- [ ] `OBSERVE_WORLD` 확장 → ObservationReportHandler 서브액션 분기 연결
  - subaction "scan_area" → ObservationReportHandler.countEntities()
  - subaction "inventory_report" → reportInventory()
  - subaction "report_time_weather" → reportTimeWeather()
  - subaction "inspect_target" → inspectTarget()

### [C] RegistryLexicon 보완
- [ ] 방어구: 헬멧(helmet), 흉갑(chestplate), 레깅스(leggings), 부츠(boots)
- [ ] 음식: 빵(bread), 스테이크(steak), 당근(carrot), 사과(apple), 고기(meat)
- [ ] 포션: 회복(healing), 힘(strength), 속도(speed), 화염 저항(fire resistance)
- [ ] 공구: 양동이(bucket), 나침반(compass), 지도(map), 낚싯대(fishing rod)

### [D] SlotExtractor 구현 (Phase 3)
위치: `src/main/java/dev/aicompanion/mod/dialogue/SlotExtractor.java`

설계:
```
입력: 정규화된 텍스트
출력: SlotBundle { quantity, direction, entity_target, block_target, item_target, radius }
```

- [ ] `extractQuantity(String text)` → int
  - 숫자 패턴: "3개", "2개만" → 3, 2
  - 한국어 수사: "하나/한" → 1, "둘/두" → 2 ... "열" → 10
  - 모호 수량: "조금" → 4, "많이" → 16, "한 스택" → 64
  - 기존 KoreanIntentHeuristics.extractRequestedAmount() 로직 이전
- [ ] `extractDirection(String text)` → String
  - 앞/앞쪽/north/forward → "forward"
  - 뒤/뒤쪽/south/back → "back"
  - 왼/왼쪽/west/left → "left"
  - 오른/오른쪽/east/right → "right"
  - 위/위쪽/up → "up"
  - 아래/아래쪽/down → "down"
- [ ] `extractEntityTarget(String text)` → String
  - RegistryLexicon.resolveEntity() 위임
- [ ] `extractBlockTarget(String text)` → String
  - RegistryLexicon.resolveBlock() 위임
- [ ] `extractItemTarget(String text)` → String
  - RegistryLexicon.resolveItem() 위임
- [ ] `extractRadius(String text)` → int
  - "반경 N블록", "N칸 안", "주변" → N 또는 기본값 8

구현 완료 후:
- [ ] KoreanIntentHeuristics.extractRequestedAmount() → SlotExtractor.extractQuantity() 위임으로 교체
- [ ] 테스트: `SlotExtractorTest.java` 작성

### [E] NLU 골든셋 테스트 확장
- [ ] `src/test/resources/nlu_golden_set_kr.json` 확인
- [ ] 이번에 추가한 subaction들 커버리지 확인:
  - tunnel_forward, stairs_down, quarry, clear_area, chop_tree
  - protect_player, stop_combat, loot_after_combat
  - place_utility, light_area, bridge_gap, wall_or_fence
  - scan_area, inventory_report, report_time_weather
- [ ] 누락된 항목 json에 추가
- [ ] `NluGoldenSetTest` 실행하여 커버리지 확인

### [F] 최종 검증
- [ ] `./gradlew test --no-parallel` 전체 통과
- [ ] `./gradlew build --no-parallel` 통과
- [ ] STATE.md Phase 완료 표시 및 다음 단계 계획 업데이트

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```
