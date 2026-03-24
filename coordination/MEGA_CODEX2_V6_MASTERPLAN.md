# CODEX2 메가 지시서 V6 — Voyager 초월 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code 우선.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: build/*, gather/GatherController, memory/MemorySystem
6. 하드코딩 금지 — `RegistryLexicon.matchesX()` + `ResponseTemplateLoader.get()` 사용.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V6 핵심 원칙
- **스킬 라이브러리**: build/gather 능력을 실행 가능한 스킬 단위로 저장하고 재사용한다.
- **자동 커리큘럼**: 현재 성공률, 실패 검증, 사용 빈도 기반으로 다음 학습 목표를 자동 선택한다.
- **자기 검증**: 실행 후 성공/실패와 검증 결과를 기록하고 실패 압력을 학습 우선순위에 반영한다.
- **코드 자동 생성**: 학습된 행동을 실행 코드 초안 형태로 저장하고 안전성 검증 후 승급/롤백한다.
- **세션 지속성**: skill library, curriculum, codegen draft를 NBT에 저장하고 복원한다.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 스킬 라이브러리 — 건축/채굴 스킬
- [x] B-051 ~ B-090: 자동 커리큘럼 — 건축/채굴
- [x] C-091 ~ C-130: 자기 검증 — 건축/채굴
- [x] D-131 ~ D-160: 코드 자동 생성 — 건축/채굴
- [x] E-161 ~ E-180: 메모리 기반 스킬 최적화
- [x] F-181 ~ F-200: 스킬 공유/내보내기

---

## A. 스킬 라이브러리 — 건축/채굴 스킬 (001-050)

### 001. BuildSkillLibrary — 코어 클래스 생성
- **파일**: build/skill/BuildSkillLibrary.java
- **작업**: 건축/채굴 스킬 저장/검색/실행 중앙 관리. Map<String, BuildSkill> skillMap. registerSkill(), getSkill(), executeSkill() 메서드. 싱글턴 패턴.
- **상수**: `MAX_BUILD_SKILLS = 500`
- **의존**: 없음

### 002. BuildSkill — 건축 스킬 인터페이스
- **파일**: build/skill/BuildSkill.java
- **작업**: String getName(), String getDescription(), BuildSkillCategory getCategory(), boolean execute(CompanionEntity, BuildSkillContext), int getVersion(). 건축/채굴 행동 단위 인터페이스.
- **상수**: 없음
- **의존**: 없음

### 003. BuildSkillCategory — 건축 스킬 분류 enum
- **파일**: build/skill/BuildSkillCategory.java
- **작업**: enum — HOUSE, BRIDGE, TOWER, WALL, FARM_STRUCTURE, BRANCH_MINE, STAIRCASE_MINE, OPEN_PIT, COMPOSITE, UTILITY. 각 카테고리별 설명.
- **상수**: 없음
- **의존**: 없음

### 004. BuildSkillContext — 건축 스킬 실행 컨텍스트
- **파일**: build/skill/BuildSkillContext.java
- **작업**: 실행 정보 번들. 목표 위치, 크기(width/height/depth), 자재 목록, 바이옴 정보, 파라미터 Map<String, Object>. 불변 객체.
- **상수**: 없음
- **의존**: 없음

### 005. BuildSkillResult — 건축 스킬 실행 결과
- **파일**: build/skill/BuildSkillResult.java
- **작업**: record — boolean success, String statusCode, long executionTimeMs, int blocksPlaced, int blocksMined, Map<String, Object> output. 실패 시 failureReason.
- **상수**: 없음
- **의존**: 없음

### 006. AbstractBuildSkill — 건축 스킬 공통 구현
- **파일**: build/skill/AbstractBuildSkill.java
- **작업**: BuildSkill 구현. name, description, category, version 필드 + getter. execute()는 abstract. preValidate()로 자재 확인, postValidate()로 결과 검증 훅 제공.
- **상수**: 없음
- **의존**: 002

### 007. BuildSkillLibrary — registerSkill() 구현
- **파일**: build/skill/BuildSkillLibrary.java
- **작업**: 스킬 등록. 이름 중복 시 버전 비교 → 높은 버전만 등록. 카테고리별 인덱스에도 추가. 등록 이벤트 로깅.
- **상수**: 없음
- **의존**: 001, 002

### 008. BuildSkillLibrary — searchByCategory()
- **파일**: build/skill/BuildSkillLibrary.java
- **작업**: 카테고리별 스킬 검색. List<BuildSkill> searchByCategory(BuildSkillCategory). 성공률 기준 정렬 옵션.
- **상수**: 없음
- **의존**: 001, 003

### 009. BuildSkillLibrary — searchByName()
- **파일**: build/skill/BuildSkillLibrary.java
- **작업**: 이름 부분일치 검색. 대소문자 무시. List<BuildSkill> searchByName(String query).
- **상수**: 없음
- **의존**: 001

### 010. BuildSkillLibrary — executeSkill()
- **파일**: build/skill/BuildSkillLibrary.java
- **작업**: 스킬 실행 진입점. preValidate → execute → postValidate → BuildSkillResult 반환. 실행 시간 측정. 실패 시 자동 로깅.
- **상수**: `EXECUTION_TIMEOUT_MS = 30000`
- **의존**: 001, 005

### 011. HouseSkill — 기본 집 건축 스킬
- **파일**: build/skill/building/HouseSkill.java
- **작업**: 5x5x4 기본 오크 나무집 건축. 벽→바닥→지붕→문→횃불 순서. BuildController 연동.
- **상수**: `DEFAULT_SIZE = 5`
- **의존**: 006

### 012. BridgeSkill — 다리 건축 스킬
- **파일**: build/skill/building/BridgeSkill.java
- **작업**: 두 지점 사이 다리 건설. 길이 자동 계산. 난간 포함. 물/용암 위 통과 지원. 자재: 조약돌/오크판자.
- **상수**: `MAX_BRIDGE_LENGTH = 32`
- **의존**: 006

### 013. TowerSkill — 탑 건축 스킬
- **파일**: build/skill/building/TowerSkill.java
- **작업**: 원형/사각 탑 건축. 층수 파라미터. 각 층 바닥+벽+사다리. 꼭대기 관측대.
- **상수**: `MAX_FLOORS = 5`, `DEFAULT_RADIUS = 3`
- **의존**: 006

### 014. WallSkill — 방벽 건축 스킬
- **파일**: build/skill/building/WallSkill.java
- **작업**: 직선/사각 방벽 건축. 높이/두께 파라미터. 흉벽(battlements) 옵션. 게이트 위치 지정 가능.
- **상수**: `DEFAULT_WALL_HEIGHT = 4`, `MAX_WALL_LENGTH = 64`
- **의존**: 006

### 015. FenceSkill — 울타리 건축 스킬
- **파일**: build/skill/building/FenceSkill.java
- **작업**: 영역 둘레 울타리 건설. 울타리 게이트 자동 배치. 자재: 오크 울타리/네더 벽돌 울타리.
- **상수**: `MAX_PERIMETER = 128`
- **의존**: 006

### 016. BranchMineSkill — 가지 채굴 스킬
- **파일**: build/skill/mining/BranchMineSkill.java
- **작업**: 중앙 통로 + 좌우 가지 패턴. Y레벨 자동 선택(다이아: -59, 철: 16). 가지 간격 2블록. 횃불 자동 배치.
- **상수**: `BRANCH_SPACING = 2`, `BRANCH_LENGTH = 16`
- **의존**: 006

### 017. StaircaseMineSkill — 계단식 채굴 스킬
- **파일**: build/skill/mining/StaircaseMineSkill.java
- **작업**: 1x2 계단식 하강 채굴. 목표 Y레벨까지 자동 하강. 횃불 5블록 간격.
- **상수**: `DEFAULT_TARGET_Y = -59`
- **의존**: 006

### 018. OpenPitMineSkill — 노천 채굴 스킬
- **파일**: build/skill/mining/OpenPitMineSkill.java
- **작업**: 지표면에서 넓은 영역 하강 채굴. 나선형 경사로 포함. 단계별 깊이 증가.
- **상수**: `PIT_RADIUS = 8`, `RAMP_WIDTH = 2`
- **의존**: 006

### 019. StripMineSkill — 스트립 채굴 스킬
- **파일**: build/skill/mining/StripMineSkill.java
- **작업**: 긴 직선 터널 채굴. 1x2 통로. 특정 광물 탐지 시 확장 채굴. 안전 기둥 유지.
- **상수**: `TUNNEL_LENGTH = 64`, `PILLAR_SPACING = 8`
- **의존**: 006

### 020. SkillSuccessTracker — 스킬 성공률 추적
- **파일**: build/skill/SkillSuccessTracker.java
- **작업**: 스킬별 실행 횟수, 성공/실패 카운트, 평균 실행 시간, 최근 10회 결과. updateResult(), getSuccessRate(), getRecentResults().
- **상수**: `RECENT_WINDOW = 10`
- **의존**: 005

### 021. SkillVersionManager — 스킬 버전 관리
- **파일**: build/skill/SkillVersionManager.java
- **작업**: 스킬 업데이트 시 버전 증가. 이전 버전 보관(최대 3개). 롤백 지원. 버전 비교 로직.
- **상수**: `MAX_VERSIONS_KEPT = 3`
- **의존**: 001

### 022. SkillParameterValidator — 스킬 파라미터 검증
- **파일**: build/skill/SkillParameterValidator.java
- **작업**: 스킬 실행 전 파라미터 유효성 검증. 크기 범위, 자재 존재 여부, 위치 유효성. ValidationResult 반환.
- **상수**: 없음
- **의존**: 004

### 023. TwoStoryHouseSkill — 2층 집 건축
- **파일**: build/skill/building/TwoStoryHouseSkill.java
- **작업**: 7x7x8 2층 오크 나무집. 1층: 벽+문+창, 2층: 벽+창+발코니. 내부 계단. HouseSkill 확장.
- **상수**: `FLOOR_HEIGHT = 4`
- **의존**: 011

### 024. ShelterSkill — 긴급 대피소 건축
- **파일**: build/skill/building/ShelterSkill.java
- **작업**: 3x3x3 최소 대피소. 흙/조약돌 사용. 문+횃불. 30초 내 완성 목표. 야간 긴급용.
- **상수**: `MAX_BUILD_TIME_MS = 30000`
- **의존**: 006

### 025. FarmStructureSkill — 농장 구조물 건축
- **파일**: build/skill/building/FarmStructureSkill.java
- **작업**: 밭+수로+울타리 일체형 농장 건축. 9x9 단위. 중앙 수원. 자동 경작지 변환.
- **상수**: `FARM_UNIT_SIZE = 9`
- **의존**: 006

### 026. StorageRoomSkill — 창고 건축
- **파일**: build/skill/building/StorageRoomSkill.java
- **작업**: 상자 배열 창고 건축. 카테고리별 구역 분리. 표지판 자동 배치. 내부 조명.
- **상수**: `DEFAULT_CHEST_ROWS = 4`
- **의존**: 006

### 027. WatchtowerSkill — 감시탑 건축
- **파일**: build/skill/building/WatchtowerSkill.java
- **작업**: TowerSkill 기반 감시탑. 꼭대기 넓은 플랫폼. 흉벽+횃불+사다리. 주변 시야 확보.
- **상수**: `PLATFORM_SIZE = 5`
- **의존**: 013

### 028. GateSkill — 성문 건축
- **파일**: build/skill/building/GateSkill.java
- **작업**: 방벽에 연결되는 성문. 2블록 폭 통로. 상부 아치. 레드스톤 문 옵션.
- **상수**: `GATE_WIDTH = 2`, `GATE_HEIGHT = 3`
- **의존**: 014

### 029. CompositeSkill — 복합 스킬 실행기
- **파일**: build/skill/CompositeSkill.java
- **작업**: 여러 BuildSkill을 순차 실행하는 복합 스킬. 스킬 리스트 + 실행 순서. 하나 실패 시 롤백/계속 옵션.
- **상수**: `MAX_SUB_SKILLS = 10`
- **의존**: 002, 006

### 030. FortressSkill — 요새 복합 건축
- **파일**: build/skill/building/FortressSkill.java
- **작업**: CompositeSkill로 구현. 방벽+성문+감시탑4개+내부 건물. 단계별 건설.
- **상수**: `DEFAULT_FORTRESS_SIZE = 32`
- **의존**: 029, 014, 028, 027

### 031. VeinMineSkill — 광맥 추적 채굴
- **파일**: build/skill/mining/VeinMineSkill.java
- **작업**: 광맥 발견 시 인접 블록 탐색하며 연결된 광물 모두 채굴. BFS 탐색. 최대 64블록.
- **상수**: `MAX_VEIN_BLOCKS = 64`
- **의존**: 006

### 032. CaveMineSkill — 동굴 탐사 채굴
- **파일**: build/skill/mining/CaveMineSkill.java
- **작업**: 동굴 진입 후 광물 탐지+채굴. 벽면 스캔. 횃불 배치. 입구 마킹. 복귀 경로 기록.
- **상수**: `MAX_CAVE_DEPTH = 128`
- **의존**: 006

### 033. DeepslateMineSkill — 딥슬레이트 채굴
- **파일**: build/skill/mining/DeepslateMineSkill.java
- **작업**: Y-0 이하 딥슬레이트 지역 전용 채굴. 다이아몬드/레드스톤 최적 Y레벨. 채굴 속도 보정(딥슬레이트 경도).
- **상수**: `DEEPSLATE_Y_START = 0`, `DIAMOND_OPTIMAL_Y = -59`
- **의존**: 006

### 034. NetherMineSkill — 네더 채굴
- **파일**: build/skill/mining/NetherMineSkill.java
- **작업**: 네더 환경 채굴. 고대 잔해 탐색(Y=15). 용암 회피. 네더랙/흑요석 처리. 안전 경로 확보.
- **상수**: `ANCIENT_DEBRIS_Y = 15`, `LAVA_SAFE_DISTANCE = 2`
- **의존**: 006

### 035. SkillNbtSerializer — 스킬 NBT 직렬화
- **파일**: build/skill/SkillNbtSerializer.java
- **작업**: BuildSkillLibrary 전체를 CompoundTag로 직렬화/역직렬화. 스킬 이름, 카테고리, 버전, 성공률 데이터 포함.
- **상수**: `NBT_KEY_SKILLS = "build_skills"`
- **의존**: 001, 020

### 036. SkillNbtSerializer — 성공률 데이터 직렬화
- **파일**: build/skill/SkillNbtSerializer.java
- **작업**: SkillSuccessTracker 데이터를 NBT로 저장/복원. 실행 횟수, 성공률, 최근 결과 리스트.
- **상수**: `NBT_KEY_TRACKER = "skill_tracker"`
- **의존**: 035, 020

### 037. MaterialCalculator — 자재 계산기
- **파일**: build/skill/MaterialCalculator.java
- **작업**: 건축 스킬 실행 전 필요 자재 목록 계산. 인벤토리 비교. 부족 자재 리스트 반환. 대체 자재 제안.
- **상수**: 없음
- **의존**: 004

### 038. MaterialSubstituter — 자재 대체
- **파일**: build/skill/MaterialSubstituter.java
- **작업**: 지정 자재 부족 시 대체 자재 자동 선택. 오크→자작나무, 조약돌→석재 등. 우선순위 테이블.
- **상수**: 없음
- **의존**: 037

### 039. SkillDifficultyRater — 스킬 난이도 평가
- **파일**: build/skill/SkillDifficultyRater.java
- **작업**: 스킬별 난이도 1-10 산출. 블록 수, 자재 종류, 높이, 복잡도 기반. 커리큘럼에서 활용.
- **상수**: `MAX_DIFFICULTY = 10`
- **의존**: 002

### 040. SkillExecutionLogger — 스킬 실행 로그
- **파일**: build/skill/SkillExecutionLogger.java
- **작업**: 스킬 실행 시작/종료/결과를 상세 로깅. 타임스탬프, 파라미터, 결과 코드. MemorySystem 연동 준비.
- **상수**: `MAX_LOG_ENTRIES = 200`
- **의존**: 005

### 041. RoofStyleSkill — 지붕 스타일 스킬
- **파일**: build/skill/building/RoofStyleSkill.java
- **작업**: 건물 위 지붕 생성. 스타일: FLAT, GABLE, HIP, PYRAMID. 건물 크기에 맞게 자동 조절. 자재 선택.
- **상수**: 없음
- **의존**: 006

### 042. InteriorSkill — 내부 인테리어 스킬
- **파일**: build/skill/building/InteriorSkill.java
- **작업**: 건물 내부 가구 배치. 침대, 작업대, 화로, 상자. 방 크기 기반 자동 레이아웃.
- **상수**: 없음
- **의존**: 006

### 043. LightingSkill — 조명 배치 스킬
- **파일**: build/skill/building/LightingSkill.java
- **작업**: 건물 내/외부 조명 최적 배치. 몬스터 스폰 방지 광원 간격 계산. 횃불/랜턴/글로우스톤.
- **상수**: `SAFE_LIGHT_LEVEL = 8`, `TORCH_SPACING = 6`
- **의존**: 006

### 044. FoundationSkill — 기초 공사 스킬
- **파일**: build/skill/building/FoundationSkill.java
- **작업**: 건축 전 지면 평탄화 + 기초 블록 배치. 경사지 대응. 물/용암 위 기초.
- **상수**: `MAX_LEVEL_DIFF = 3`
- **의존**: 006

### 045. WindowSkill — 창문 배치 스킬
- **파일**: build/skill/building/WindowSkill.java
- **작업**: 벽면에 유리판/유리 창문 자동 배치. 벽 길이 기준 균등 간격. 스타일: SINGLE, DOUBLE, TALL.
- **상수**: `MIN_WALL_LENGTH_FOR_WINDOW = 4`
- **의존**: 006

### 046. SafetyPillarSkill — 안전 기둥 스킬
- **파일**: build/skill/mining/SafetyPillarSkill.java
- **작업**: 채굴 중 천장 붕괴 방지 기둥 배치. 간격 자동 계산. 자재: 조약돌/원목.
- **상수**: `PILLAR_INTERVAL = 8`
- **의존**: 006

### 047. TorchPlacementSkill — 횃불 배치 스킬
- **파일**: build/skill/mining/TorchPlacementSkill.java
- **작업**: 채굴 통로 횃불 최적 배치. 몹 스폰 방지 간격. 벽면/바닥 선택. 재고 확인.
- **상수**: `TORCH_INTERVAL = 8`
- **의존**: 006

### 048. WaterDrainSkill — 배수 스킬
- **파일**: build/skill/mining/WaterDrainSkill.java
- **작업**: 채굴 중 물 차오름 대응. 스펀지/버킷 사용. 임시 벽 설치. 배수로 건설.
- **상수**: 없음
- **의존**: 006

### 049. LavaSafetySkill — 용암 안전 스킬
- **파일**: build/skill/mining/LavaSafetySkill.java
- **작업**: 용암 인접 감지 시 안전 조치. 물 버킷 변환. 우회 경로 생성. 차단벽 설치.
- **상수**: `LAVA_DETECT_RANGE = 3`
- **의존**: 006

### 050. SkillLibraryReport — 스킬 라이브러리 보고서
- **파일**: build/skill/SkillLibraryReport.java
- **작업**: 등록 스킬 수, 카테고리별 분포, 상위/하위 성공률 스킬, 최근 실행 이력 요약 리포트 생성.
- **상수**: `TOP_N = 5`
- **의존**: 001, 020

---

## B. 자동 커리큘럼 — 건축/채굴 (051-090)

### 051. BuildCurriculum — 건축 커리큘럼 코어
- **파일**: build/curriculum/BuildCurriculum.java
- **작업**: 건축 학습 순서 관리. 현재 레벨, 완료 스킬 목록, 다음 목표 자동 선택. getCurrentLevel(), getNextGoal(), markCompleted().
- **상수**: `MAX_LEVEL = 10`
- **의존**: 001, 039

### 052. MineCurriculum — 채굴 커리큘럼 코어
- **파일**: build/curriculum/MineCurriculum.java
- **작업**: 채굴 학습 순서 관리. 표면→동굴→딥슬레이트→네더 진행. 레벨별 필요 성공률 설정.
- **상수**: `PROMOTION_SUCCESS_RATE = 0.7`
- **의존**: 001, 039

### 053. CurriculumStage — 커리큘럼 단계 정의
- **파일**: build/curriculum/CurriculumStage.java
- **작업**: record — String name, int level, List<String> requiredSkills, List<String> unlockSkills, double requiredSuccessRate. 단계별 전이 조건.
- **상수**: 없음
- **의존**: 없음

### 054. BuildCurriculumStages — 건축 단계 정의
- **파일**: build/curriculum/BuildCurriculumStages.java
- **작업**: 건축 커리큘럼 단계: 대피소→오두막→기본집→2층집→농장구조물→감시탑→방벽→성문→요새→성. 각 단계 조건.
- **상수**: 없음
- **의존**: 053

### 055. MineCurriculumStages — 채굴 단계 정의
- **파일**: build/curriculum/MineCurriculumStages.java
- **작업**: 채굴 단계: 표면채굴→계단하강→가지채굴→광맥추적→동굴탐사→딥슬레이트→네더. 각 단계 조건.
- **상수**: 없음
- **의존**: 053

### 056. CurriculumProgressTracker — 진행도 추적
- **파일**: build/curriculum/CurriculumProgressTracker.java
- **작업**: 각 단계별 진행도(0-100%). 필요 스킬 성공률 집계. 승급 조건 충족 여부 판단.
- **상수**: 없음
- **의존**: 053, 020

### 057. CurriculumGoalSelector — 다음 목표 선택기
- **파일**: build/curriculum/CurriculumGoalSelector.java
- **작업**: 현재 레벨 + 성공률 + 실패 이력 기반 다음 학습 목표 선택. 너무 어려운 것 회피, 너무 쉬운 것 건너뛰기.
- **상수**: `MIN_CHALLENGE_RATE = 0.3`, `MAX_CHALLENGE_RATE = 0.8`
- **의존**: 051, 052, 056

### 058. CurriculumNbtSerializer — 커리큘럼 NBT 저장
- **파일**: build/curriculum/CurriculumNbtSerializer.java
- **작업**: BuildCurriculum + MineCurriculum 상태를 CompoundTag로 저장/복원. 현재 레벨, 완료 스킬, 진행도.
- **상수**: `NBT_KEY_CURRICULUM = "build_curriculum"`
- **의존**: 051, 052

### 059. BuildCurriculum — 오두막 단계 로직
- **파일**: build/curriculum/BuildCurriculum.java
- **작업**: 레벨 1: ShelterSkill 3회 성공 → 오두막 단계 승급. 흙/나무 자재만 허용.
- **상수**: `HUT_REQUIRED_SUCCESSES = 3`
- **의존**: 051, 024

### 060. BuildCurriculum — 기본집 단계 로직
- **파일**: build/curriculum/BuildCurriculum.java
- **작업**: 레벨 2: HouseSkill 성공률 60% 이상 + 지붕 포함 → 기본집 단계 완료.
- **상수**: `HOUSE_REQUIRED_RATE = 0.6`
- **의존**: 051, 011

### 061. BuildCurriculum — 2층집 단계 로직
- **파일**: build/curriculum/BuildCurriculum.java
- **작업**: 레벨 3: TwoStoryHouseSkill 성공률 50% 이상. 내부 계단+가구 포함 필수.
- **상수**: `TWO_STORY_REQUIRED_RATE = 0.5`
- **의존**: 051, 023

### 062. BuildCurriculum — 요새 단계 로직
- **파일**: build/curriculum/BuildCurriculum.java
- **작업**: 레벨 7: FortressSkill 단계. 방벽+감시탑+성문 개별 70% 이상 선행 필요.
- **상수**: `FORTRESS_PREREQ_RATE = 0.7`
- **의존**: 051, 030

### 063. MineCurriculum — 표면 채굴 단계
- **파일**: build/curriculum/MineCurriculum.java
- **작업**: 레벨 1: 표면 노출 광물(석탄, 철) 채굴. StripMineSkill 3회 성공 시 승급.
- **상수**: `SURFACE_REQUIRED_SUCCESSES = 3`
- **의존**: 052, 019

### 064. MineCurriculum — 동굴 탐사 단계
- **파일**: build/curriculum/MineCurriculum.java
- **작업**: 레벨 3: CaveMineSkill 활성화. 동굴 진입/복귀 성공률 50% 이상 시 승급.
- **상수**: `CAVE_REQUIRED_RATE = 0.5`
- **의존**: 052, 032

### 065. MineCurriculum — 딥슬레이트 단계
- **파일**: build/curriculum/MineCurriculum.java
- **작업**: 레벨 5: DeepslateMineSkill. 다이아몬드 1개 이상 채굴 성공 시 승급.
- **상수**: `DEEPSLATE_DIAMOND_REQUIRED = 1`
- **의존**: 052, 033

### 066. MineCurriculum — 네더 단계
- **파일**: build/curriculum/MineCurriculum.java
- **작업**: 레벨 6: NetherMineSkill. 고대 잔해 탐색 시도. 용암 회피 성공률 80% 이상.
- **상수**: `NETHER_LAVA_SAFE_RATE = 0.8`
- **의존**: 052, 034

### 067. BiomeAdjuster — 바이옴별 커리큘럼 조정
- **파일**: build/curriculum/BiomeAdjuster.java
- **작업**: 바이옴에 따라 커리큘럼 파라미터 조정. 사막: 사암 우선, 눈: 이글루 스킬 추가, 정글: 나무집 우선.
- **상수**: 없음
- **의존**: 051, 052

### 068. BiomeAdjuster — 사막 바이옴 조정
- **파일**: build/curriculum/BiomeAdjuster.java
- **작업**: 사막: 자재→사암/적사암, 지붕→평지붕, 농장→선인장, 채굴→모래 주의.
- **상수**: 없음
- **의존**: 067

### 069. BiomeAdjuster — 눈 바이옴 조정
- **파일**: build/curriculum/BiomeAdjuster.java
- **작업**: 눈: 자재→가문비나무/빙하, 지붕→급경사, 내부→화로 필수, 채굴→빙하층 주의.
- **상수**: 없음
- **의존**: 067

### 070. BiomeAdjuster — 정글 바이옴 조정
- **파일**: build/curriculum/BiomeAdjuster.java
- **작업**: 정글: 나무 위 건축 옵션, 자재→정글나무, 채굴→덤불 제거 선행.
- **상수**: 없음
- **의존**: 067

### 071. BiomeAdjuster — 네더 바이옴 조정
- **파일**: build/curriculum/BiomeAdjuster.java
- **작업**: 네더: 자재→네더벽돌/흑요석, 용암 회피 필수, 가스트 방어 고려.
- **상수**: 없음
- **의존**: 067

### 072. CurriculumFeedbackProcessor — 피드백 반영
- **파일**: build/curriculum/CurriculumFeedbackProcessor.java
- **작업**: 플레이어 피드백(좋아요/싫어요) 수집 → 커리큘럼 우선순위 조정. 선호 스킬 우선 학습.
- **상수**: `FEEDBACK_WEIGHT = 0.3`
- **의존**: 051, 052

### 073. CurriculumFeedbackProcessor — 실패 압력 반영
- **파일**: build/curriculum/CurriculumFeedbackProcessor.java
- **작업**: 연속 실패 시 난이도 하향 조정. 3회 연속 실패 → 이전 단계 복습. 성공 시 빠른 복귀.
- **상수**: `MAX_CONSECUTIVE_FAILURES = 3`
- **의존**: 072

### 074. CurriculumScheduler — 학습 스케줄러
- **파일**: build/curriculum/CurriculumScheduler.java
- **작업**: 시간/상황 기반 학습 스케줄. 낮: 건축 우선, 밤: 채굴 우선. 위험도 고려.
- **상수**: 없음
- **의존**: 051, 052

### 075. CurriculumReport — 커리큘럼 보고서
- **파일**: build/curriculum/CurriculumReport.java
- **작업**: 현재 건축/채굴 레벨, 다음 목표, 진행도 %, 최근 성과 요약. 텍스트 보고서 생성.
- **상수**: 없음
- **의존**: 051, 052, 056

### 076. SkillPrerequisiteChecker — 선행 조건 확인
- **파일**: build/curriculum/SkillPrerequisiteChecker.java
- **작업**: 스킬 실행 전 선행 스킬 완료 여부 확인. 미충족 선행 스킬 리스트 반환.
- **상수**: 없음
- **의존**: 053

### 077. CurriculumEventEmitter — 커리큘럼 이벤트
- **파일**: build/curriculum/CurriculumEventEmitter.java
- **작업**: 단계 승급/강등/목표 변경 시 이벤트 발행. 로그 + 메모리 시스템 기록용.
- **상수**: 없음
- **의존**: 051, 052

### 078. ResourceAwareCurriculum — 자원 기반 커리큘럼
- **파일**: build/curriculum/ResourceAwareCurriculum.java
- **작업**: 현재 인벤토리 자원 기반 실행 가능한 스킬만 목표로 제안. 자원 부족 시 채굴 목표 선행.
- **상수**: 없음
- **의존**: 051, 037

### 079. DifficultyScaler — 난이도 자동 조절
- **파일**: build/curriculum/DifficultyScaler.java
- **작업**: 전체 성공률 기반 난이도 파라미터 자동 조절. 성공률 높으면 크기/복잡도 증가, 낮으면 감소.
- **상수**: `SCALE_UP_THRESHOLD = 0.8`, `SCALE_DOWN_THRESHOLD = 0.3`
- **의존**: 020

### 080. CurriculumMilestones — 마일스톤 정의
- **파일**: build/curriculum/CurriculumMilestones.java
- **작업**: 주요 달성 목표. "첫 번째 집", "첫 다이아몬드", "요새 완성" 등. 달성 시 이벤트 발행.
- **상수**: 없음
- **의존**: 077

### 081. BuildStylePreference — 건축 스타일 선호도
- **파일**: build/curriculum/BuildStylePreference.java
- **작업**: 플레이어가 선호하는 건축 스타일 학습. 자재/크기/형태 선호도 프로필. 커리큘럼 목표에 반영.
- **상수**: 없음
- **의존**: 072

### 082. MineTargetPreference — 채굴 목표 선호도
- **파일**: build/curriculum/MineTargetPreference.java
- **작업**: 플레이어가 원하는 광물 우선순위 학습. 다이아몬드 vs 철 vs 레드스톤. 채굴 스킬 목표에 반영.
- **상수**: 없음
- **의존**: 072

### 083. CurriculumDependencyGraph — 의존 그래프
- **파일**: build/curriculum/CurriculumDependencyGraph.java
- **작업**: 스킬 간 의존 관계 DAG 구축. 위상 정렬로 학습 순서 결정. 순환 의존 감지.
- **상수**: 없음
- **의존**: 053

### 084. ParallelGoalManager — 병렬 목표 관리
- **파일**: build/curriculum/ParallelGoalManager.java
- **작업**: 건축+채굴 동시 목표 관리. 우선순위 큐. 상황별 목표 전환 (자재 부족 → 채굴 목표 활성화).
- **상수**: `MAX_PARALLEL_GOALS = 3`
- **의존**: 051, 052

### 085. CurriculumResetHandler — 커리큘럼 초기화
- **파일**: build/curriculum/CurriculumResetHandler.java
- **작업**: 월드 변경/플레이어 요청 시 커리큘럼 초기화. 부분 초기화(건축만/채굴만) 지원.
- **상수**: 없음
- **의존**: 051, 052

### 086. AdaptivePacingController — 적응형 학습 속도
- **파일**: build/curriculum/AdaptivePacingController.java
- **작업**: 학습 속도 자동 조절. 빠른 성공 → 가속, 느린 진행 → 추가 연습 단계 삽입.
- **상수**: `FAST_LEARNER_THRESHOLD = 0.9`, `SLOW_LEARNER_THRESHOLD = 0.3`
- **의존**: 056

### 087. CurriculumHistory — 학습 이력 관리
- **파일**: build/curriculum/CurriculumHistory.java
- **작업**: 과거 커리큘럼 진행 이력 저장. 단계별 소요 시간, 시도 횟수. 세션 간 비교.
- **상수**: `MAX_HISTORY_ENTRIES = 100`
- **의존**: 051, 052

### 088. SeasonalCurriculum — 계절/시간 기반 목표
- **파일**: build/curriculum/SeasonalCurriculum.java
- **작업**: 게임 시간/날씨 기반 목표 조정. 비 올 때 실내 건축, 밤에 조명 스킬 우선.
- **상수**: 없음
- **의존**: 074

### 089. CurriculumExporter — 커리큘럼 상태 내보내기
- **파일**: build/curriculum/CurriculumExporter.java
- **작업**: 현재 커리큘럼 상태를 JSON 형태로 내보내기. 레벨, 진행도, 완료 스킬 포함.
- **상수**: 없음
- **의존**: 051, 052

### 090. CurriculumIntegrationTest — 통합 검증
- **파일**: build/curriculum/CurriculumIntegrationTest.java
- **작업**: 커리큘럼 전체 흐름 테스트. 대피소→요새까지 자동 진행 시뮬레이션. 단계 전이 검증.
- **상수**: 없음
- **의존**: 051-089

---

## C. 자기 검증 — 건축/채굴 (091-130)

### 091. BuildValidator — 건축 검증 코어
- **파일**: build/verify/BuildValidator.java
- **작업**: 건축 결과 종합 검증. 완성도/안전성/미관 점수 산출. validate(BuildSkillResult, BuildSkillContext) → ValidationReport.
- **상수**: `PASS_THRESHOLD = 0.6`
- **의존**: 005

### 092. CompletenessChecker — 건축 완성도 검증
- **파일**: build/verify/CompletenessChecker.java
- **작업**: 설계 대비 실제 배치 블록 비율. 누락 블록 위치 리스트. 완성도 0-100%.
- **상수**: `COMPLETE_THRESHOLD = 0.95`
- **의존**: 091

### 093. StructuralSafetyChecker — 구조 안전성 검증
- **파일**: build/verify/StructuralSafetyChecker.java
- **작업**: 건물 안전성 점검. 지붕 유무, 문 유무, 조명 여부, 몬스터 진입 가능 틈. 안전 점수 0-100.
- **상수**: `MIN_SAFE_LIGHT = 8`
- **의존**: 091

### 094. AestheticScorer — 건축 미관 점수
- **파일**: build/verify/AestheticScorer.java
- **작업**: 자재 다양성, 대칭성, 비례, 디테일(창문/발코니). 미관 점수 0-100.
- **상수**: 없음
- **의존**: 091

### 095. MineGoalChecker — 채굴 목표 달성 검증
- **파일**: build/verify/MineGoalChecker.java
- **작업**: 채굴 목표 대비 결과 검증. 목표 광물 수량, 도달 Y레벨, 통로 길이. 달성률 0-100%.
- **상수**: 없음
- **의존**: 005

### 096. MiningEfficiencyChecker — 채굴 효율 검증
- **파일**: build/verify/MiningEfficiencyChecker.java
- **작업**: 채굴 블록 대비 광물 획득 비율. 도구 내구도 소모. 시간 대비 효율. 효율 점수 산출.
- **상수**: `MIN_EFFICIENCY = 0.05`
- **의존**: 095

### 097. MiningSafetyChecker — 채굴 안전 검증
- **파일**: build/verify/MiningSafetyChecker.java
- **작업**: 채굴 중 사망/대미지/위험 상황 발생 여부. 횃불 배치 적절성. 안전 점수 산출.
- **상수**: 없음
- **의존**: 095

### 098. ValidationReport — 검증 보고서
- **파일**: build/verify/ValidationReport.java
- **작업**: record — double completeness, double safety, double aesthetics, double efficiency, List<String> issues, boolean passed. 종합 판정.
- **상수**: 없음
- **의존**: 없음

### 099. FailureAnalyzer — 실패 원인 분석
- **파일**: build/verify/FailureAnalyzer.java
- **작업**: 건축/채굴 실패 시 원인 분류. 자재 부족, 위치 부적절, 몬스터 방해, 도구 파손 등. FailureCategory enum.
- **상수**: 없음
- **의존**: 098

### 100. FailureCategory — 실패 분류 enum
- **파일**: build/verify/FailureCategory.java
- **작업**: enum — MATERIAL_SHORTAGE, BAD_LOCATION, MOB_INTERFERENCE, TOOL_BROKEN, LAVA_DAMAGE, FALL_DAMAGE, TIMEOUT, STRUCTURAL_COLLAPSE, UNKNOWN.
- **상수**: 없음
- **의존**: 없음

### 101. AutoRetryController — 자동 재시도
- **파일**: build/verify/AutoRetryController.java
- **작업**: 실패 분석 결과 기반 자동 재시도. 최대 3회. 재시도 시 실패 원인 대응 파라미터 조정.
- **상수**: `MAX_RETRIES = 3`
- **의존**: 099

### 102. RetryStrategySelector — 재시도 전략 선택
- **파일**: build/verify/RetryStrategySelector.java
- **작업**: 실패 유형별 재시도 전략. 자재 부족→수집 선행, 위치 부적절→위치 변경, 몬스터→무기 준비.
- **상수**: 없음
- **의존**: 100, 101

### 103. BuildCompletionVerifier — 건축 완료 상세 검증
- **파일**: build/verify/BuildCompletionVerifier.java
- **작업**: 건물 구성요소별 상세 검증. 벽 4면, 바닥, 지붕, 문, 내부 가구 각각 완료 여부.
- **상수**: 없음
- **의존**: 092

### 104. RoofVerifier — 지붕 검증
- **파일**: build/verify/RoofVerifier.java
- **작업**: 지붕 존재 여부, 비 차단 여부, 스타일 일관성 확인. 빈 공간 탐지.
- **상수**: 없음
- **의존**: 092

### 105. WallIntegrityVerifier — 벽 무결성 검증
- **파일**: build/verify/WallIntegrityVerifier.java
- **작업**: 벽에 의도치 않은 빈 공간(1블록 이상) 탐지. 문/창문은 허용. 몬스터 진입 틈 감지.
- **상수**: 없음
- **의존**: 093

### 106. LightingVerifier — 조명 검증
- **파일**: build/verify/LightingVerifier.java
- **작업**: 건물 내부 광원 레벨 검사. 어두운 영역(레벨 < 8) 위치 리스트. 몹 스폰 가능 지점.
- **상수**: `DARK_THRESHOLD = 7`
- **의존**: 093

### 107. DoorVerifier — 출입구 검증
- **파일**: build/verify/DoorVerifier.java
- **작업**: 문 존재 여부, 올바른 방향, 열림/닫힘 상태 확인. 출입 가능 여부 테스트.
- **상수**: 없음
- **의존**: 093

### 108. MiningPathVerifier — 채굴 경로 검증
- **파일**: build/verify/MiningPathVerifier.java
- **작업**: 채굴 통로 연결성 검증. 막다른 길 감지. 입구에서 모든 지점 도달 가능 여부.
- **상수**: 없음
- **의존**: 095

### 109. MiningDepthVerifier — 채굴 깊이 검증
- **파일**: build/verify/MiningDepthVerifier.java
- **작업**: 목표 Y레벨 도달 여부. 최저/최고 채굴 Y값 기록. 목표 대비 편차.
- **상수**: 없음
- **의존**: 095

### 110. MiningTorchVerifier — 채굴 조명 검증
- **파일**: build/verify/MiningTorchVerifier.java
- **작업**: 채굴 통로 횃불 배치 적절성. 어두운 구간 길이. 몹 스폰 위험 구간.
- **상수**: `MAX_DARK_SEGMENT = 4`
- **의존**: 097

### 111. OreYieldVerifier — 광물 수확량 검증
- **파일**: build/verify/OreYieldVerifier.java
- **작업**: 채굴 세션 광물 획득량 vs 예상치 비교. 광물 종류별 카운트. 효율 평가.
- **상수**: 없음
- **의존**: 096

### 112. SymmetryChecker — 대칭성 검사
- **파일**: build/verify/SymmetryChecker.java
- **작업**: 건물 좌우/전후 대칭성 점수. 비대칭 위치 리스트. 의도적 비대칭 허용 옵션.
- **상수**: 없음
- **의존**: 094

### 113. ProportionChecker — 비례 검사
- **파일**: build/verify/ProportionChecker.java
- **작업**: 건물 폭:높이:깊이 비례 점수. 극단적 비율(너무 길거나 높은) 감지. 황금비 근접도.
- **상수**: `GOLDEN_RATIO = 1.618`
- **의존**: 094

### 114. MaterialDiversityChecker — 자재 다양성 검사
- **파일**: build/verify/MaterialDiversityChecker.java
- **작업**: 사용 자재 종류 수. 단일 자재 비율 90% 초과 시 감점. 조화로운 조합 보너스.
- **상수**: `MONO_MATERIAL_THRESHOLD = 0.9`
- **의존**: 094

### 115. DetailChecker — 디테일 검사
- **파일**: build/verify/DetailChecker.java
- **작업**: 장식 요소 점수. 계단 블록 사용, 반블록, 트랩도어, 화분, 배너 등 디테일 탐지.
- **상수**: 없음
- **의존**: 094

### 116. VerificationResultRecorder — 검증 결과 기록
- **파일**: build/verify/VerificationResultRecorder.java
- **작업**: 모든 검증 결과를 시계열로 기록. 스킬별/카테고리별 집계. MemorySystem 저장 준비.
- **상수**: `MAX_RECORDS = 500`
- **의존**: 098

### 117. VerificationNbtSerializer — 검증 결과 NBT 저장
- **파일**: build/verify/VerificationNbtSerializer.java
- **작업**: VerificationResultRecorder 데이터를 CompoundTag로 직렬화/복원.
- **상수**: `NBT_KEY_VERIFY = "build_verify"`
- **의존**: 116

### 118. TrendAnalyzer — 성과 추세 분석
- **파일**: build/verify/TrendAnalyzer.java
- **작업**: 최근 N회 검증 결과의 추세(상승/하강/정체) 판단. 이동 평균 계산. 커리큘럼에 피드백.
- **상수**: `TREND_WINDOW = 10`
- **의존**: 116

### 119. WeaknessIdentifier — 약점 식별기
- **파일**: build/verify/WeaknessIdentifier.java
- **작업**: 반복 실패 패턴 분석. "지붕 항상 미완성", "횃불 부족" 등 구체적 약점 식별.
- **상수**: `MIN_PATTERN_COUNT = 3`
- **의존**: 116, 099

### 120. StrengthIdentifier — 강점 식별기
- **파일**: build/verify/StrengthIdentifier.java
- **작업**: 반복 성공 패턴 분석. 특정 스킬/카테고리 높은 성공률 식별. 커리큘럼 가속에 활용.
- **상수**: `STRENGTH_THRESHOLD = 0.85`
- **의존**: 116

### 121. ComparisonVerifier — 이전 결과 비교
- **파일**: build/verify/ComparisonVerifier.java
- **작업**: 동일 스킬 이전/현재 실행 결과 비교. 개선/악화 판단. diff 리스트 생성.
- **상수**: 없음
- **의존**: 116

### 122. AutoFixSuggester — 자동 수정 제안
- **파일**: build/verify/AutoFixSuggester.java
- **작업**: 검증 실패 항목에 대한 구체적 수정 제안. "블록 (x,y,z)에 오크 판자 배치 필요" 형태.
- **상수**: 없음
- **의존**: 099

### 123. AutoFixExecutor — 자동 수정 실행
- **파일**: build/verify/AutoFixExecutor.java
- **작업**: AutoFixSuggester 제안을 실제 실행. 누락 블록 배치, 추가 횃불 배치. 부분 수정 지원.
- **상수**: `MAX_AUTO_FIX_BLOCKS = 20`
- **의존**: 122

### 124. GatherVerifier — 수집 작업 검증
- **파일**: build/verify/GatherVerifier.java
- **작업**: GatherController 작업 결과 검증. 목표 아이템 수량 달성 여부. 소요 시간 평가.
- **상수**: 없음
- **의존**: 098

### 125. BuildSiteVerifier — 건축 부지 사전 검증
- **파일**: build/verify/BuildSiteVerifier.java
- **작업**: 건축 전 부지 적합성 검증. 평탄도, 물/용암 유무, 기존 구조물 충돌. 적합도 점수.
- **상수**: `MIN_FLAT_RATIO = 0.7`
- **의존**: 091

### 126. PostBuildIntegrityCheck — 건축 후 무결성 검사
- **파일**: build/verify/PostBuildIntegrityCheck.java
- **작업**: 건축 완료 후 시간 경과 뒤 재검사. 크리퍼 폭발/엔더맨 등으로 인한 손상 탐지.
- **상수**: `RECHECK_DELAY_TICKS = 200`
- **의존**: 092

### 127. VerificationReport — 상세 검증 보고서 생성
- **파일**: build/verify/VerificationReport.java
- **작업**: 검증 결과를 읽기 쉬운 텍스트 보고서로 변환. 항목별 점수, 이슈 목록, 개선 제안 포함.
- **상수**: 없음
- **의존**: 098

### 128. VerificationThresholdConfig — 검증 임계값 설정
- **파일**: build/verify/VerificationThresholdConfig.java
- **작업**: 각 검증 항목의 통과/실패 임계값 설정. 커리큘럼 레벨에 따라 동적 조절.
- **상수**: 없음
- **의존**: 091

### 129. VerificationEventEmitter — 검증 이벤트 발행
- **파일**: build/verify/VerificationEventEmitter.java
- **작업**: 검증 완료/통과/실패 시 이벤트 발행. 커리큘럼, 로거, 메모리 시스템에 알림.
- **상수**: 없음
- **의존**: 098

### 130. VerificationIntegrationTest — 검증 통합 테스트
- **파일**: build/verify/VerificationIntegrationTest.java
- **작업**: 건축→검증→실패분석→재시도→재검증 전체 흐름 테스트. 각 검증기 연동 확인.
- **상수**: 없음
- **의존**: 091-129

---

## D. 코드 자동 생성 — 건축/채굴 (131-160)

### 131. BuildCodeGenerator — 코드 생성 코어
- **파일**: build/codegen/BuildCodeGenerator.java
- **작업**: LLM에게 건축/채굴 패턴 코드 생성 요청. 프롬프트 구성, 응답 파싱, 유효성 검증. generate(String description) → CodeDraft.
- **상수**: `MAX_PROMPT_LENGTH = 2000`
- **의존**: 없음

### 132. CodeDraft — 코드 초안 객체
- **파일**: build/codegen/CodeDraft.java
- **작업**: record — String code, String description, String category, int version, boolean validated, long createdAt. 코드 초안 단위.
- **상수**: 없음
- **의존**: 없음

### 133. CodeDraftStore — 코드 초안 저장소
- **파일**: build/codegen/CodeDraftStore.java
- **작업**: 코드 초안 저장/검색/삭제. Map<String, CodeDraft>. 카테고리별 인덱스.
- **상수**: `MAX_DRAFTS = 200`
- **의존**: 132

### 134. BuildPromptBuilder — 건축 프롬프트 구성
- **파일**: build/codegen/BuildPromptBuilder.java
- **작업**: LLM 건축 코드 생성용 프롬프트. 건물 설명, 크기, 자재, 스타일 포함. 기존 스킬 참조.
- **상수**: 없음
- **의존**: 131

### 135. MinePromptBuilder — 채굴 프롬프트 구성
- **파일**: build/codegen/MinePromptBuilder.java
- **작업**: LLM 채굴 패턴 생성용 프롬프트. 목표 광물, Y레벨, 위험 요소, 기존 패턴 참조.
- **상수**: 없음
- **의존**: 131

### 136. CodeValidator — 코드 유효성 검증
- **파일**: build/codegen/CodeValidator.java
- **작업**: 생성 코드 안전성 검증. 금지 API 호출 탐지, 무한 루프 감지, 블록 범위 제한. 위험 코드 거부.
- **상수**: `MAX_BLOCK_OPS = 10000`
- **의존**: 132

### 137. CodeSanitizer — 코드 정제
- **파일**: build/codegen/CodeSanitizer.java
- **작업**: 생성 코드에서 위험 요소 제거/대체. float→double 변환, 금지 메서드 제거, 범위 제한 삽입.
- **상수**: 없음
- **의존**: 136

### 138. CodeExecutor — 코드 실행기
- **파일**: build/codegen/CodeExecutor.java
- **작업**: 검증 통과 코드 실행. 타임아웃 설정. 실행 결과 수집. 예외 포착.
- **상수**: `EXECUTION_TIMEOUT_MS = 60000`
- **의존**: 136

### 139. CodePromotionManager — 코드 승급 관리
- **파일**: build/codegen/CodePromotionManager.java
- **작업**: 실행 성공 코드 → 정식 스킬로 승급. 3회 연속 성공 시 자동 승급. 실패 시 롤백.
- **상수**: `PROMOTION_THRESHOLD = 3`
- **의존**: 138, 001

### 140. CodeRollbackManager — 코드 롤백
- **파일**: build/codegen/CodeRollbackManager.java
- **작업**: 승급 스킬 실패 시 이전 버전 롤백. 코드 초안 상태로 강등. 롤백 이유 기록.
- **상수**: 없음
- **의존**: 139

### 141. FreeformBuildGenerator — 자유형 건축 생성
- **파일**: build/codegen/FreeformBuildGenerator.java
- **작업**: "예쁜 분수대" 같은 자유 설명 → LLM이 블록 배치 리스트 생성. 좌표+블록 타입 리스트 반환.
- **상수**: `MAX_FREEFORM_BLOCKS = 500`
- **의존**: 134

### 142. PatternLibrary — 건축 패턴 라이브러리
- **파일**: build/codegen/PatternLibrary.java
- **작업**: 재사용 가능한 건축 패턴 저장. 벽 패턴, 바닥 패턴, 장식 패턴. 패턴 조합으로 건물 생성.
- **상수**: `MAX_PATTERNS = 100`
- **의존**: 133

### 143. WallPatternGenerator — 벽 패턴 생성
- **파일**: build/codegen/WallPatternGenerator.java
- **작업**: LLM에게 벽 디자인 패턴 생성 요청. 창문 위치, 장식 블록, 기둥 배치 등.
- **상수**: 없음
- **의존**: 142

### 144. FloorPatternGenerator — 바닥 패턴 생성
- **파일**: build/codegen/FloorPatternGenerator.java
- **작업**: 바닥 타일 패턴 생성. 체크무늬, 테두리, 카펫 배치. 방 크기에 맞게 조절.
- **상수**: 없음
- **의존**: 142

### 145. RoofPatternGenerator — 지붕 패턴 생성
- **파일**: build/codegen/RoofPatternGenerator.java
- **작업**: 지붕 형태 코드 생성. 박공, 모임지붕, 평지붕, 돔. 건물 크기 기반 자동 조절.
- **상수**: 없음
- **의존**: 142

### 146. MinePatternGenerator — 채굴 패턴 생성
- **파일**: build/codegen/MinePatternGenerator.java
- **작업**: 새로운 채굴 패턴 LLM 생성. 포크 패턴, 나선 패턴, 격자 패턴 등.
- **상수**: 없음
- **의존**: 135

### 147. CodeDraftNbtSerializer — 코드 초안 NBT 저장
- **파일**: build/codegen/CodeDraftNbtSerializer.java
- **작업**: CodeDraftStore 전체를 CompoundTag로 직렬화/복원. 코드 문자열, 메타데이터 포함.
- **상수**: `NBT_KEY_CODEGEN = "build_codegen"`
- **의존**: 133

### 148. PromptTemplateManager — 프롬프트 템플릿
- **파일**: build/codegen/PromptTemplateManager.java
- **작업**: 건축/채굴 코드 생성용 프롬프트 템플릿 관리. 바이옴별, 난이도별 템플릿. 변수 치환.
- **상수**: 없음
- **의존**: 134, 135

### 149. CodeCostEstimator — 코드 생성 비용 추정
- **파일**: build/codegen/CodeCostEstimator.java
- **작업**: LLM 호출 비용 추정. 토큰 수 예측. gpt-4o-mini 우선 사용. 복잡한 요청만 gpt-4o.
- **상수**: `MINI_TOKEN_LIMIT = 500`
- **의존**: 131

### 150. CodeQualityScorer — 코드 품질 점수
- **파일**: build/codegen/CodeQualityScorer.java
- **작업**: 생성 코드 품질 평가. 블록 다양성, 대칭성, 구조적 안정성 점수. 저품질 코드 재생성 요청.
- **상수**: `MIN_QUALITY = 0.5`
- **의존**: 136

### 151. CodeIterator — 코드 반복 개선
- **파일**: build/codegen/CodeIterator.java
- **작업**: 생성 코드 실행 결과 + 검증 피드백 → LLM에 재생성 요청. 최대 3회 반복 개선.
- **상수**: `MAX_ITERATIONS = 3`
- **의존**: 131, 136

### 152. BuildBlueprint — 건축 블루프린트
- **파일**: build/codegen/BuildBlueprint.java
- **작업**: 건축 코드를 블루프린트(3D 블록 배열)로 변환. BlockPos→BlockState 맵. 회전/반전 지원.
- **상수**: 없음
- **의존**: 132

### 153. BlueprintRenderer — 블루프린트 렌더링
- **파일**: build/codegen/BlueprintRenderer.java
- **작업**: BuildBlueprint를 실제 월드에 배치하는 실행기. 단계별 배치(기초→벽→지붕). BuildController 연동.
- **상수**: `BLOCKS_PER_TICK = 5`
- **의존**: 152

### 154. BlueprintRotator — 블루프린트 회전
- **파일**: build/codegen/BlueprintRotator.java
- **작업**: 블루프린트 90/180/270도 회전. 방향 블록(문, 계단) 자동 회전 보정.
- **상수**: 없음
- **의존**: 152

### 155. BlueprintMirror — 블루프린트 반전
- **파일**: build/codegen/BlueprintMirror.java
- **작업**: 블루프린트 좌우/전후 반전. 방향 블록 자동 보정.
- **상수**: 없음
- **의존**: 152

### 156. CodeGenReport — 코드 생성 보고서
- **파일**: build/codegen/CodeGenReport.java
- **작업**: 생성 시도 수, 성공률, 승급 수, 롤백 수, 평균 품질 점수 보고서.
- **상수**: 없음
- **의존**: 133, 139

### 157. CodeGenCacheManager — 코드 생성 캐시
- **파일**: build/codegen/CodeGenCacheManager.java
- **작업**: 유사 요청에 대한 이전 생성 코드 캐싱. 설명 유사도 비교. 캐시 히트 시 LLM 호출 절약.
- **상수**: `CACHE_SIZE = 50`
- **의존**: 133

### 158. CodeGenRateLimiter — 코드 생성 속도 제한
- **파일**: build/codegen/CodeGenRateLimiter.java
- **작업**: LLM 호출 빈도 제한. 분당 최대 N회. 버스트 방지. 큐잉 지원.
- **상수**: `MAX_CALLS_PER_MINUTE = 10`
- **의존**: 131

### 159. CodeGenEventEmitter — 코드 생성 이벤트
- **파일**: build/codegen/CodeGenEventEmitter.java
- **작업**: 코드 생성/검증/승급/롤백 이벤트 발행. 모니터링 및 로깅용.
- **상수**: 없음
- **의존**: 131

### 160. CodeGenIntegrationTest — 코드 생성 통합 테스트
- **파일**: build/codegen/CodeGenIntegrationTest.java
- **작업**: 프롬프트→생성→검증→실행→승급 전체 흐름 테스트. 건축/채굴 각각.
- **상수**: 없음
- **의존**: 131-159

---

## E. 메모리 기반 스킬 최적화 (161-180)

### 161. SkillMemoryBridge — MemorySystem+SkillLibrary 연동
- **파일**: build/memory/SkillMemoryBridge.java
- **작업**: MemorySystem에 스킬 실행 결과 기록. 스킬 검색 시 메모리 기반 추천. 양방향 연동 인터페이스.
- **상수**: 없음
- **의존**: 001, memory/MemorySystem

### 162. SkillMemoryBridge — 실행 결과 기록
- **파일**: build/memory/SkillMemoryBridge.java
- **작업**: 스킬 실행 후 결과를 MemorySystem에 저장. 스킬명, 위치, 바이옴, 성공 여부, 사용 자재, 소요 시간.
- **상수**: `MEMORY_EVENT_TYPE = "skill_execution"`
- **의존**: 161

### 163. SkillMemoryBridge — 메모리 기반 스킬 추천
- **파일**: build/memory/SkillMemoryBridge.java
- **작업**: 현재 바이옴+상황에서 과거 성공 스킬 조회. 성공률 높은 스킬 우선 추천.
- **상수**: 없음
- **의존**: 161

### 164. BiomeStyleLearner — 바이옴별 건축 스타일 학습
- **파일**: build/memory/BiomeStyleLearner.java
- **작업**: 바이옴별 건축 성공 데이터 축적. 사막→사암/평지붕, 타이가→가문비/급경사. 자동 스타일 추천.
- **상수**: `MIN_DATA_POINTS = 5`
- **의존**: 161

### 165. BiomeMineOptimizer — 바이옴별 채굴 최적화
- **파일**: build/memory/BiomeMineOptimizer.java
- **작업**: 바이옴별 최적 채굴 전략 학습. 메사→금 우선, 산악→에메랄드, 평원→철. Y레벨 최적화.
- **상수**: 없음
- **의존**: 161

### 166. FailureMemoryRecorder — 실패 기억 기록
- **파일**: build/memory/FailureMemoryRecorder.java
- **작업**: 실패한 위치/상황을 MemorySystem에 기록. 동일 실패 반복 방지. "여기서 용암 만남" 등.
- **상수**: 없음
- **의존**: 161, 099

### 167. SuccessPatternExtractor — 성공 패턴 추출
- **파일**: build/memory/SuccessPatternExtractor.java
- **작업**: 메모리에서 성공 패턴 추출. 공통 파라미터, 자재, 시간대 분석. 최적 실행 조건 도출.
- **상수**: `MIN_SUCCESS_SAMPLES = 10`
- **의존**: 161

### 168. LocationMemoryManager — 위치 기억 관리
- **파일**: build/memory/LocationMemoryManager.java
- **작업**: 건축물/광산 위치를 MemorySystem POI로 저장. "내가 지은 집", "다이아 광산" 등 태그.
- **상수**: 없음
- **의존**: 161

### 169. MaterialPreferenceLearner — 자재 선호도 학습
- **파일**: build/memory/MaterialPreferenceLearner.java
- **작업**: 플레이어가 자주 사용/요청하는 자재 학습. 메모리 기반 자재 자동 선택.
- **상수**: 없음
- **의존**: 161

### 170. TimeOptimizer — 시간 기반 최적화
- **파일**: build/memory/TimeOptimizer.java
- **작업**: 과거 실행 시간 데이터 기반 예상 소요 시간 산출. 최적 실행 시간대 추천.
- **상수**: 없음
- **의존**: 161

### 171. SkillEfficiencyTracker — 스킬 효율 추적
- **파일**: build/memory/SkillEfficiencyTracker.java
- **작업**: 스킬별 블록/틱 효율, 자재 사용 효율 추적. 시간에 따른 효율 개선 그래프 데이터.
- **상수**: 없음
- **의존**: 161, 020

### 172. ContextualSkillSelector — 상황 기반 스킬 선택
- **파일**: build/memory/ContextualSkillSelector.java
- **작업**: 현재 시간, 날씨, 바이옴, 인벤토리, 메모리 종합 → 최적 스킬 자동 선택.
- **상수**: 없음
- **의존**: 163, 164, 165

### 173. SkillDecayManager — 스킬 감쇠 관리
- **파일**: build/memory/SkillDecayManager.java
- **작업**: 오래 미사용 스킬 성공률 감쇠. 재사용 시 빠른 복구. 감쇠율 설정.
- **상수**: `DECAY_RATE = 0.01`, `DECAY_INTERVAL_HOURS = 24`
- **의존**: 020

### 174. CrossSkillLearner — 스킬 간 학습 전이
- **파일**: build/memory/CrossSkillLearner.java
- **작업**: 유사 스킬 성공 경험이 관련 스킬 성공률에 긍정 영향. HouseSkill 성공 → TwoStoryHouseSkill 부스트.
- **상수**: `TRANSFER_BONUS = 0.1`
- **의존**: 161, 001

### 175. MemoryBasedDifficultyAdjuster — 메모리 기반 난이도 조정
- **파일**: build/memory/MemoryBasedDifficultyAdjuster.java
- **작업**: 과거 실행 기록 기반 스킬 파라미터 자동 조정. 성공 시 크기 증가, 실패 시 감소.
- **상수**: 없음
- **의존**: 161, 079

### 176. SkillMemoryReport — 스킬 메모리 보고서
- **파일**: build/memory/SkillMemoryReport.java
- **작업**: 바이옴별 성과, 자재 선호도, 실패 위치, 효율 추세 종합 보고서 생성.
- **상수**: 없음
- **의존**: 161-175

### 177. MemoryCleanupPolicy — 스킬 메모리 정리 정책
- **파일**: build/memory/MemoryCleanupPolicy.java
- **작업**: 오래된/저빈도 스킬 메모리 정리. 중요 데이터(첫 성공, 최고 성과) 보존.
- **상수**: `MAX_MEMORY_AGE_DAYS = 30`, `MIN_IMPORTANCE = 0.2`
- **의존**: 161

### 178. SkillMemoryNbtSerializer — 스킬 메모리 NBT 저장
- **파일**: build/memory/SkillMemoryNbtSerializer.java
- **작업**: SkillMemoryBridge 관련 데이터 CompoundTag 직렬화/복원.
- **상수**: `NBT_KEY_SKILL_MEMORY = "skill_memory"`
- **의존**: 161

### 179. MemoryQueryHelper — 메모리 쿼리 헬퍼
- **파일**: build/memory/MemoryQueryHelper.java
- **작업**: MemorySystem에서 스킬 관련 데이터 효율 조회. 바이옴별, 기간별, 성공률별 필터.
- **상수**: 없음
- **의존**: 161

### 180. SkillMemoryIntegrationTest — 스킬 메모리 통합 테스트
- **파일**: build/memory/SkillMemoryIntegrationTest.java
- **작업**: 스킬 실행→메모리 기록→추천→재실행 전체 흐름 테스트. 바이옴별 학습 검증.
- **상수**: 없음
- **의존**: 161-179

---

## F. 스킬 공유/내보내기 (181-200)

### 181. SkillExporter — 스킬 JSON 내보내기
- **파일**: build/share/SkillExporter.java
- **작업**: BuildSkillLibrary에서 선택 스킬을 JSON 파일로 내보내기. 스킬 코드, 파라미터, 성공률 포함.
- **상수**: 없음
- **의존**: 001

### 182. SkillImporter — 스킬 JSON 가져오기
- **파일**: build/share/SkillImporter.java
- **작업**: JSON 파일에서 스킬 읽어 BuildSkillLibrary에 등록. 버전 충돌 처리. 유효성 검증.
- **상수**: 없음
- **의존**: 001

### 183. SkillJsonSchema — JSON 스키마 정의
- **파일**: build/share/SkillJsonSchema.java
- **작업**: 스킬 JSON 직렬화/역직렬화 스키마. 필수 필드, 타입, 버전 호환성 규칙.
- **상수**: `SCHEMA_VERSION = 1`
- **의존**: 없음

### 184. SkillBundle — 스킬 번들 정의
- **파일**: build/share/SkillBundle.java
- **작업**: 여러 스킬을 하나의 번들로 묶음. 이름, 설명, 카테고리, 포함 스킬 리스트. 일괄 가져오기/내보내기.
- **상수**: `MAX_BUNDLE_SIZE = 50`
- **의존**: 183

### 185. PresetBundleProvider — 프리셋 번들 제공
- **파일**: build/share/PresetBundleProvider.java
- **작업**: 기본 제공 프리셋 번들. "초보자 건축 팩", "고급 채굴 팩", "요새 건설 팩". 초기 스킬 설정.
- **상수**: 없음
- **의존**: 184

### 186. StarterBuildBundle — 초보자 건축 번들
- **파일**: build/share/StarterBuildBundle.java
- **작업**: ShelterSkill, HouseSkill, FenceSkill, LightingSkill 포함. 기본 파라미터 설정.
- **상수**: 없음
- **의존**: 185

### 187. StarterMineBundle — 초보자 채굴 번들
- **파일**: build/share/StarterMineBundle.java
- **작업**: StripMineSkill, StaircaseMineSkill, TorchPlacementSkill 포함. 안전 우선 파라미터.
- **상수**: 없음
- **의존**: 185

### 188. AdvancedBuildBundle — 고급 건축 번들
- **파일**: build/share/AdvancedBuildBundle.java
- **작업**: TwoStoryHouseSkill, TowerSkill, WallSkill, GateSkill, FortressSkill 포함.
- **상수**: 없음
- **의존**: 185

### 189. AdvancedMineBundle — 고급 채굴 번들
- **파일**: build/share/AdvancedMineBundle.java
- **작업**: BranchMineSkill, VeinMineSkill, DeepslateMineSkill, NetherMineSkill 포함.
- **상수**: 없음
- **의존**: 185

### 190. SkillShareValidator — 공유 스킬 검증
- **파일**: build/share/SkillShareValidator.java
- **작업**: 가져온 스킬 안전성 검증. 악성 코드 탐지, API 제한 확인, 버전 호환성 체크.
- **상수**: 없음
- **의존**: 182, 136

### 191. SkillMergeResolver — 스킬 병합 충돌 해결
- **파일**: build/share/SkillMergeResolver.java
- **작업**: 동일 이름 스킬 가져오기 시 충돌 해결. 버전 비교, 성공률 비교, 최신 우선 등 전략.
- **상수**: 없음
- **의존**: 182

### 192. BundleExporter — 번들 내보내기
- **파일**: build/share/BundleExporter.java
- **작업**: SkillBundle을 단일 JSON 파일로 내보내기. 메타데이터, 의존 관계 포함.
- **상수**: 없음
- **의존**: 184, 181

### 193. BundleImporter — 번들 가져오기
- **파일**: build/share/BundleImporter.java
- **작업**: JSON 번들 파일 읽어 스킬 일괄 등록. 의존 순서 자동 해결. 실패 스킬 건너뛰기.
- **상수**: 없음
- **의존**: 184, 182

### 194. SkillVersionMigrator — 스킬 버전 마이그레이션
- **파일**: build/share/SkillVersionMigrator.java
- **작업**: 구버전 스킬 JSON을 최신 스키마로 변환. 필드 추가/제거/이름 변경 처리.
- **상수**: 없음
- **의존**: 183

### 195. ShareReport — 공유 보고서
- **파일**: build/share/ShareReport.java
- **작업**: 내보내기/가져오기 이력, 번들 목록, 충돌 해결 이력 보고서 생성.
- **상수**: 없음
- **의존**: 181, 182

### 196. SkillRatingSystem — 스킬 평가 시스템
- **파일**: build/share/SkillRatingSystem.java
- **작업**: 가져온 스킬에 1-5점 평가. 성공률 기반 자동 평가. 저평가 스킬 자동 비활성화.
- **상수**: `AUTO_DISABLE_RATING = 2`
- **의존**: 020

### 197. SkillTagManager — 스킬 태그 관리
- **파일**: build/share/SkillTagManager.java
- **작업**: 스킬에 사용자 태그 부여. 검색/필터 지원. 태그: #beginner, #medieval, #nether 등.
- **상수**: `MAX_TAGS_PER_SKILL = 10`
- **의존**: 001

### 198. SkillBackupManager — 스킬 백업/복원
- **파일**: build/share/SkillBackupManager.java
- **작업**: BuildSkillLibrary 전체 백업. 타임스탬프별 백업 파일 생성. 복원 시 전체 교체.
- **상수**: `MAX_BACKUPS = 5`
- **의존**: 181

### 199. ShareNbtSerializer — 공유 데이터 NBT 저장
- **파일**: build/share/ShareNbtSerializer.java
- **작업**: 공유 이력, 평가, 태그 데이터를 CompoundTag로 직렬화/복원.
- **상수**: `NBT_KEY_SHARE = "skill_share"`
- **의존**: 195, 196, 197

### 200. ShareIntegrationTest — 공유 통합 테스트
- **파일**: build/share/ShareIntegrationTest.java
- **작업**: 내보내기→수정→가져오기→충돌해결→실행 전체 흐름 테스트. 번들 프리셋 로드 검증.
- **상수**: 없음
- **의존**: 181-199
