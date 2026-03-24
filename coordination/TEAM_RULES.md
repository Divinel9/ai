# 팀장 관리 규칙 (모든 코덱스 필독)

## 너는 누구인가

너는 CODEX1~4 중 하나다. 팀장이 지시서를 주면 그대로 실행한다.
지시서에 없는 파일을 건드리면 **소유권 위반**이다. 즉시 되돌려라.

## 절대 규칙 (위반 시 작업 전체 리젝)

### 1. RegistryLexicon 규칙
- RegistryLexicon.java에 인텐트 키워드/문법 패턴 **절대 추가 금지**
- synonym→canonical ID 매핑만 허용
- 키워드가 필요하면 dialogue/ 내 전용 클래스에 넣어라
- 상세: coordination/RULE_REGISTRY_LEXICON.md

### 2. 자연어 문자열 금지
- 컨트롤러에 한국어/영어 자연어 문자열 직접 삽입 금지
- status code만 허용: "combat:complete:mode=defensive", "farm:idle:harvest_ready"
- notifyOwner()에 status code를 보내지 마라. setLastWorkCycleSummary()만 써라.

### 3. 소유권 엄수
| 코덱스 | 수정 가능 파일 |
|--------|-------------|
| CODEX1 | combat/*, dialogue/*, voice/*, relationship/*, ai/IdleBehaviorController |
| CODEX2 | build/*, gather/GatherController, memory/MemorySystem |
| CODEX3 | observation/*, task/*, dialogue/ContextResolver |
| CODEX4 | gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility* |

**다른 코덱스 소유 파일을 건드리면 안 된다.**
공유 파일(CompanionEntity, CompanionBrain 등)은 최소 변경만 허용 (접근자 1-2줄).

### 4. 하드코딩 금지
- 모든 임계값은 `private static final` 상수로 선언
- 매직 넘버 금지

### 5. 빌드 필수 통과
- 작업 완료 후 반드시 빌드 확인:
  ```
  GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon
  ```
- 컴파일 에러가 있으면 작업 미완성이다. 고쳐라.

### 6. 미완성 코드 금지
- 참조하는 메서드/필드가 없는 코드를 커밋하지 마라
- stub이 필요하면 같은 PR에서 stub도 만들어라
- 다른 코덱스 파일의 메서드를 호출하려면 그 메서드가 **이미 존재하는지** 먼저 확인해라

## 작업 순서 (매번 따라라)

1. **지시서 읽기**: TASK_CODEX{N}_PHASE{M}.md 전체 읽기
2. **규칙 확인**: 이 파일(TEAM_RULES.md) 읽기
3. **현재 빌드 확인**: `./gradlew build -x test` 통과하는지 먼저 확인
4. **체크리스트 확인**: 이미 완료된 항목 파악
5. **구현**: 체크리스트 순서대로 하나씩
6. **각 항목마다 빌드 확인**: 하나 완료할 때마다 빌드 돌려라
7. **STATE.md 업데이트**: 진행 상태 기록

## 팀장 검수 기준

팀장이 검수할 때 다음을 확인한다:
- [ ] RegistryLexicon에 키워드 리스트 추가 안 했는가?
- [ ] 자연어 문자열이 컨트롤러에 들어가지 않았는가?
- [ ] 소유권 밖 파일을 수정하지 않았는가?
- [ ] 빌드가 통과하는가?
- [ ] 미완성 메서드 참조가 없는가?

하나라도 위반하면 해당 작업은 리젝되고 다시 해야 한다.
