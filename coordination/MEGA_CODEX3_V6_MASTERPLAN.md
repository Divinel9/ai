# CODEX3 메가 지시서 V6 — Voyager 초월: 스킬 라이브러리 + 자동 커리큘럼 + 자기 검증 + 코드 자동 생성 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거") ❌ static final String[]={...}. 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V6 핵심 원칙
- **스킬 라이브러리**: LLM이 생성한 코드를 스킬로 저장. 다음에 LLM 없이 즉시 실행 ($0). 임베딩 기반 유사 스킬 검색.
- **자동 커리큘럼**: 현재 스킬 + 월드 상태 → "다음에 뭘 할지" 자동 결정. 난이도 점진적 증가.
- **자기 검증**: 행동 실행 후 환경 피드백 + 실행 에러 + LLM 자기 평가 → 성공 시 스킬 강화, 실패 시 수정 후 재시도.
- **코드 자동 생성**: LLM에게 상황+도구 → Java 코드 생성 → 안전성 검증 → 샌드박스 실행 → 성공 시 스킬 저장.
- **Voyager 대비 개선**: 비동기(게임 안 멈춤), 유효성 체크(RegistryLexicon), 비용 절감(gpt-4o-mini+캐싱), 스킬 업데이트/롤백.

---

## 메가 체크리스트
- [x] A-001 ~ A-060: 스킬 라이브러리 코어 엔진
- [x] B-061 ~ B-100: 자동 커리큘럼 엔진
- [x] C-101 ~ C-140: 자기 검증 엔진
- [x] D-141 ~ D-170: 코드 자동 생성 엔진
- [x] E-171 ~ E-190: 관찰 기반 학습
- [x] F-191 ~ F-200: 스킬 라이프사이클 관리

---

## A. 스킬 라이브러리 코어 엔진 (001-060)

### 001. SkillRecord — 스킬 데이터 클래스 정의
- **파일**: task/skill/SkillRecord.java
- **작업**: record SkillRecord(String name, String description, String code, Map<String,String> parameters, double successRate, int version, long createdAt, long lastUsedAt). 스킬 하나의 전체 정보를 담는 불변 레코드.
- **상수**: 없음
- **의존**: 없음

### 002. SkillRecord — 성공률 갱신 메서드
- **파일**: task/skill/SkillRecord.java
- **작업**: withUpdatedSuccessRate(boolean succeeded) — 지수이동평균(EMA)으로 성공률 갱신. alpha=0.3. 새 SkillRecord 반환(불변).
- **상수**: `SUCCESS_RATE_ALPHA = 0.3`
- **의존**: 001

### 003. SkillRecord — 버전 증가 메서드
- **파일**: task/skill/SkillRecord.java
- **작업**: withNewVersion(String updatedCode) — 코드 변경 + version+1 + createdAt 갱신. 새 SkillRecord 반환.
- **상수**: 없음
- **의존**: 001

### 004. SkillRecord — 사용 시간 갱신
- **파일**: task/skill/SkillRecord.java
- **작업**: withUsed() — lastUsedAt을 현재 시간으로 갱신한 새 SkillRecord 반환. 스킬 사용할 때마다 호출.
- **상수**: 없음
- **의존**: 001

### 005. SkillRecord — 파라미터 검증
- **파일**: task/skill/SkillRecord.java
- **작업**: validateParameters(Map<String,String> args) — 필수 파라미터 존재 여부 체크. 누락 시 MissingParameterException. 타입 검증(int/double/string).
- **상수**: 없음
- **의존**: 001

### 006. SkillRegistry — 기본 구조
- **파일**: task/skill/SkillRegistry.java
- **작업**: class SkillRegistry. Map<String, SkillRecord> skills. register(SkillRecord), get(String name), remove(String name), contains(String name). 스킬 이름 기반 CRUD.
- **상수**: 없음
- **의존**: 001

### 007. SkillRegistry — 카테고리별 분류
- **파일**: task/skill/SkillRegistry.java
- **작업**: enum SkillCategory(MINING, FARMING, COMBAT, BUILDING, CRAFTING, TRADING, MOVEMENT, UTILITY). 카테고리별 검색 getByCategory(). SkillRecord에 category 필드 추가.
- **상수**: 없음
- **의존**: 006

### 008. SkillRegistry — 이름 패턴 검색
- **파일**: task/skill/SkillRegistry.java
- **작업**: findByNamePattern(String pattern) — 이름에 패턴이 포함된 모든 스킬 반환. 대소문자 무시. 부분 일치.
- **상수**: 없음
- **의존**: 006

### 009. SkillRegistry — 성공률 기반 정렬
- **파일**: task/skill/SkillRegistry.java
- **작업**: getTopSkills(int count) — 성공률 높은 순으로 상위 N개 반환. getBottomSkills(int count) — 성공률 낮은 순 N개.
- **상수**: 없음
- **의존**: 006

### 010. SkillRegistry — 최근 사용 기반 검색
- **파일**: task/skill/SkillRegistry.java
- **작업**: getRecentlyUsed(int count) — lastUsedAt 기준 최근 N개. getUnusedSince(long timestamp) — 특정 시간 이후 미사용 스킬 목록.
- **상수**: 없음
- **의존**: 006

### 011. SkillRegistry — 스킬 개수 관리
- **파일**: task/skill/SkillRegistry.java
- **작업**: size(), isFull(). 최대 스킬 수 초과 시 register() 거부. 가장 오래되고 성공률 낮은 스킬 자동 제거 후 등록.
- **상수**: `MAX_SKILLS = 500`
- **의존**: 006

### 012. SkillRegistry — 스킬 태그 시스템
- **파일**: task/skill/SkillRegistry.java
- **작업**: SkillRecord에 Set<String> tags 필드 추가. findByTag(String tag) — 태그로 검색. addTag(String name, String tag), removeTag().
- **상수**: 없음
- **의존**: 006

### 013. SkillRegistry — 스킬 의존성 관리
- **파일**: task/skill/SkillRegistry.java
- **작업**: SkillRecord에 List<String> dependencies 필드 추가. 스킬 실행 전 의존 스킬 존재 확인. 순환 의존 감지.
- **상수**: 없음
- **의존**: 006

### 014. SkillRegistry — 중복 스킬 감지
- **파일**: task/skill/SkillRegistry.java
- **작업**: findDuplicates() — 이름은 다르지만 코드가 동일하거나 90% 이상 유사한 스킬 쌍 반환. 코드 해시 비교.
- **상수**: `DUPLICATE_THRESHOLD = 0.9`
- **의존**: 006

### 015. SkillEmbedding — 설명 벡터화 인터페이스
- **파일**: task/skill/SkillEmbedding.java
- **작업**: interface SkillEmbedding. double[] embed(String description). double similarity(double[] a, double[] b). 스킬 설명을 벡터로 변환하는 추상화.
- **상수**: 없음
- **의존**: 없음

### 016. SkillEmbedding — TF-IDF 기반 로컬 임베딩
- **파일**: task/skill/TfIdfSkillEmbedding.java
- **작업**: TfIdfSkillEmbedding implements SkillEmbedding. 스킬 설명을 토큰화 → TF-IDF 벡터 생성. 외부 API 불필요. 단어 빈도 기반.
- **상수**: `MAX_VOCAB_SIZE = 2000`
- **의존**: 015

### 017. SkillEmbedding — 코사인 유사도 계산
- **파일**: task/skill/TfIdfSkillEmbedding.java
- **작업**: similarity(double[] a, double[] b) — 코사인 유사도. 정규화 후 내적. 0.0~1.0 범위 반환.
- **상수**: 없음
- **의존**: 016

### 018. SkillEmbedding — 유사 스킬 검색
- **파일**: task/skill/TfIdfSkillEmbedding.java
- **작업**: findSimilar(String query, List<SkillRecord> skills, int topK) — 쿼리 임베딩 → 모든 스킬과 유사도 계산 → 상위 K개 반환.
- **상수**: `DEFAULT_TOP_K = 5`
- **의존**: 016, 017

### 019. SkillEmbedding — 임베딩 캐시
- **파일**: task/skill/TfIdfSkillEmbedding.java
- **작업**: Map<String, double[]> embeddingCache. 한번 계산된 임베딩 캐시. 스킬 코드 변경 시 캐시 무효화. 메모리 절약.
- **상수**: `CACHE_MAX_SIZE = 1000`
- **의존**: 016

### 020. SkillEmbedding — LLM 기반 임베딩 (옵션)
- **파일**: task/skill/LlmSkillEmbedding.java
- **작업**: LlmSkillEmbedding implements SkillEmbedding. OpenAI text-embedding-3-small API 호출. 고품질 임베딩. TF-IDF 폴백.
- **상수**: `EMBEDDING_MODEL = "text-embedding-3-small"`
- **의존**: 015

### 021. SkillEmbedding — 어휘 정규화
- **파일**: task/skill/TfIdfSkillEmbedding.java
- **작업**: normalize(String text) — 소문자 변환, 숫자 제거, 불용어(the/a/is) 제거, 마인크래프트 동의어 통합(diamond=다이아=다이아몬드).
- **상수**: 없음
- **의존**: 016

### 022. SkillComposer — 복합 스킬 구조
- **파일**: task/skill/SkillComposer.java
- **작업**: class SkillComposer. CompositeSkill record(String name, List<String> steps, Map<String,String> sharedParams). 단순 스킬 리스트를 순차 실행하는 복합 스킬 생성.
- **상수**: 없음
- **의존**: 006

### 023. SkillComposer — 순차 조합
- **파일**: task/skill/SkillComposer.java
- **작업**: composeSequential(String name, List<String> skillNames) — 스킬들을 순서대로 실행하는 복합 스킬 생성. 각 스킬 결과를 다음 스킬 입력으로 전달.
- **상수**: 없음
- **의존**: 022

### 024. SkillComposer — 조건부 조합
- **파일**: task/skill/SkillComposer.java
- **작업**: composeConditional(String name, String conditionSkill, String thenSkill, String elseSkill) — 조건 스킬 결과에 따라 분기. if-then-else 구조.
- **상수**: 없음
- **의존**: 022

### 025. SkillComposer — 반복 조합
- **파일**: task/skill/SkillComposer.java
- **작업**: composeLoop(String name, String bodySkill, String conditionSkill, int maxIter) — 조건 만족까지 반복 실행. 최대 반복 횟수 제한.
- **상수**: `DEFAULT_MAX_ITERATIONS = 50`
- **의존**: 022

### 026. SkillComposer — 병렬 조합
- **파일**: task/skill/SkillComposer.java
- **작업**: composeParallel(String name, List<String> skillNames) — 여러 스킬을 동시 실행 (서로 독립적인 경우). 모두 완료 대기.
- **상수**: 없음
- **의존**: 022

### 027. SkillComposer — 파이프라인 조합
- **파일**: task/skill/SkillComposer.java
- **작업**: composePipeline(String name, List<String> skillNames) — 앞 스킬의 출력을 뒤 스킬의 입력으로 자동 연결. 데이터 흐름 체인.
- **상수**: 없음
- **의존**: 022

### 028. SkillComposer — 에러 복구 래퍼
- **파일**: task/skill/SkillComposer.java
- **작업**: composeWithFallback(String name, String primarySkill, String fallbackSkill) — primary 실패 시 fallback 실행. try-catch 래핑.
- **상수**: 없음
- **의존**: 022

### 029. SkillComposer — 복합 스킬 → SkillRecord 변환
- **파일**: task/skill/SkillComposer.java
- **작업**: toSkillRecord(CompositeSkill composite) — 복합 스킬을 일반 SkillRecord로 변환. 코드 필드에 조합 로직 직렬화.
- **상수**: 없음
- **의존**: 022, 001

### 030. SkillExecutor — 기본 구조
- **파일**: task/skill/SkillExecutor.java
- **작업**: class SkillExecutor. execute(SkillRecord skill, Map<String,Object> context) — 스킬 코드 실행. SkillExecutionResult 반환(성공/실패, 출력, 소요 시간).
- **상수**: 없음
- **의존**: 001

### 031. SkillExecutor — 타임아웃 관리
- **파일**: task/skill/SkillExecutor.java
- **작업**: executeWithTimeout(SkillRecord skill, long timeoutMs) — 지정 시간 내 미완료 시 강제 중단. CompletableFuture + timeout 사용.
- **상수**: `DEFAULT_TIMEOUT_MS = 30000`
- **의존**: 030

### 032. SkillExecutor — 에러 핸들링
- **파일**: task/skill/SkillExecutor.java
- **작업**: execute() 내부 try-catch. 모든 예외 캡처 → SkillExecutionResult.failure(exception, stackTrace). 게임 크래시 방지.
- **상수**: 없음
- **의존**: 030

### 033. SkillExecutor — 실행 컨텍스트 준비
- **파일**: task/skill/SkillExecutor.java
- **작업**: buildContext(CompanionEntity companion) — 스킬에 전달할 컨텍스트 Map 생성. companion, world, position, inventory, nearbyEntities 포함.
- **상수**: 없음
- **의존**: 030

### 034. SkillExecutor — 비동기 실행
- **파일**: task/skill/SkillExecutor.java
- **작업**: executeAsync(SkillRecord skill, Map<String,Object> context) — CompletableFuture<SkillExecutionResult> 반환. 메인 스레드 블로킹 없음. 게임 틱 계속 진행.
- **상수**: 없음
- **의존**: 030

### 035. SkillExecutor — 실행 전 사전 조건 체크
- **파일**: task/skill/SkillExecutor.java
- **작업**: checkPreconditions(SkillRecord skill, Map<String,Object> context) — 필요 아이템 인벤토리 확인, 필요 도구 확인, 위치 조건 확인. 미충족 시 실행 거부.
- **상수**: 없음
- **의존**: 030, 005

### 036. SkillExecutor — 실행 후 사후 조건 체크
- **파일**: task/skill/SkillExecutor.java
- **작업**: checkPostconditions(SkillRecord skill, SkillExecutionResult result) — 실행 후 목표 달성 여부 체크. 인벤토리 변화, 위치 변화, 블록 변화 검증.
- **상수**: 없음
- **의존**: 030

### 037. SkillExecutor — 실행 로그 기록
- **파일**: task/skill/SkillExecutor.java
- **작업**: logExecution(SkillRecord skill, SkillExecutionResult result) — 실행 시간, 성공/실패, 에러 메시지, 환경 상태 변화 기록. List<SkillExecutionLog> 유지.
- **상수**: `MAX_LOG_ENTRIES = 200`
- **의존**: 030

### 038. SkillExecutor — 스킬 중단
- **파일**: task/skill/SkillExecutor.java
- **작업**: abort(String skillName) — 실행 중인 스킬 강제 중단. 플레이어 명령 시 호출. 정리(cleanup) 로직 실행 후 중단.
- **상수**: 없음
- **의존**: 034

### 039. SkillExecutionResult — 결과 데이터 클래스
- **파일**: task/skill/SkillExecutionResult.java
- **작업**: record SkillExecutionResult(boolean success, String output, String error, long durationMs, Map<String,Object> stateChanges). success()/failure() 팩토리 메서드.
- **상수**: 없음
- **의존**: 없음

### 040. SkillVersionManager — 버전 히스토리
- **파일**: task/skill/SkillVersionManager.java
- **작업**: class SkillVersionManager. Map<String, List<SkillRecord>> versionHistory. 스킬 이름별 모든 버전 보관. getHistory(String name) — 버전 목록 반환.
- **상수**: `MAX_VERSIONS_PER_SKILL = 10`
- **의존**: 001

### 041. SkillVersionManager — 스킬 업데이트
- **파일**: task/skill/SkillVersionManager.java
- **작업**: update(String name, String newCode) — 기존 코드를 히스토리에 보관 → 새 코드로 SkillRecord 갱신. 버전 번호 자동 증가.
- **상수**: 없음
- **의존**: 040, 003

### 042. SkillVersionManager — 롤백
- **파일**: task/skill/SkillVersionManager.java
- **작업**: rollback(String name, int targetVersion) — 지정 버전으로 복원. 히스토리에서 해당 버전 조회 → SkillRegistry 업데이트. 존재하지 않는 버전이면 에러.
- **상수**: 없음
- **의존**: 040

### 043. SkillVersionManager — 버전 비교
- **파일**: task/skill/SkillVersionManager.java
- **작업**: diff(String name, int v1, int v2) — 두 버전의 코드 차이 반환. 줄 단위 비교. 변경/추가/삭제 구분. 디버깅용.
- **상수**: 없음
- **의존**: 040

### 044. SkillVersionManager — 오래된 버전 정리
- **파일**: task/skill/SkillVersionManager.java
- **작업**: pruneOldVersions(String name) — MAX_VERSIONS_PER_SKILL 초과 시 가장 오래된 버전부터 삭제. 현재 버전은 보호.
- **상수**: 없음
- **의존**: 040

### 045. SkillNbtSerializer — 스킬 NBT 저장
- **파일**: task/skill/SkillNbtSerializer.java
- **작업**: NbtCompound serialize(SkillRecord skill) — name/description/code/parameters/successRate/version/createdAt/lastUsedAt/category/tags/dependencies 모두 NBT로 직렬화.
- **상수**: 없음
- **의존**: 001

### 046. SkillNbtSerializer — 스킬 NBT 로드
- **파일**: task/skill/SkillNbtSerializer.java
- **작업**: SkillRecord deserialize(NbtCompound nbt) — NBT에서 SkillRecord 복원. 누락 키 기본값 처리. 잘못된 enum 안전 처리.
- **상수**: 없음
- **의존**: 001

### 047. SkillNbtSerializer — 레지스트리 전체 직렬화
- **파일**: task/skill/SkillNbtSerializer.java
- **작업**: NbtCompound serializeRegistry(SkillRegistry registry) — 모든 스킬 직렬화. NbtList 사용. 버전 히스토리 포함.
- **상수**: 없음
- **의존**: 045, 006

### 048. SkillNbtSerializer — 레지스트리 전체 역직렬화
- **파일**: task/skill/SkillNbtSerializer.java
- **작업**: SkillRegistry deserializeRegistry(NbtCompound nbt) — NBT에서 전체 레지스트리 복원. 손상 데이터 건너뛰기 + 경고 로그.
- **상수**: 없음
- **의존**: 046, 006

### 049. SkillNbtSerializer — 복합 스킬 직렬화
- **파일**: task/skill/SkillNbtSerializer.java
- **작업**: CompositeSkill의 steps/sharedParams/조합 타입(sequential/conditional/loop) NBT 직렬화 및 역직렬화.
- **상수**: 없음
- **의존**: 045, 022

### 050. SkillValidator — 아이템 존재 검증
- **파일**: task/skill/SkillValidator.java
- **작업**: class SkillValidator. validateItemReferences(String code) — 코드 내 아이템 참조가 RegistryLexicon에 존재하는지 검증. 존재하지 않는 아이템 사용 차단.
- **상수**: 없음
- **의존**: RegistryLexicon

### 051. SkillValidator — 레시피 존재 검증
- **파일**: task/skill/SkillValidator.java
- **작업**: validateRecipeReferences(String code) — 코드 내 제작 레시피 참조 검증. 존재하지 않는 레시피 차단. RegistryLexicon.getCraftingResult() 활용.
- **상수**: 없음
- **의존**: RegistryLexicon

### 052. SkillValidator — API 화이트리스트 검증
- **파일**: task/skill/SkillValidator.java
- **작업**: validateApiCalls(String code) — 코드 내 메서드 호출이 허용된 API 화이트리스트에 포함되는지 확인. 위험 API(System.exit, Runtime.exec) 차단.
- **상수**: 없음
- **의존**: 없음

### 053. SkillValidator — 무한 루프 감지
- **파일**: task/skill/SkillValidator.java
- **작업**: detectInfiniteLoop(String code) — while(true)/for(;;) 패턴에 break/return 없으면 거부. 정적 분석 기반.
- **상수**: 없음
- **의존**: 없음

### 054. SkillValidator — 블록 존재 검증
- **파일**: task/skill/SkillValidator.java
- **작업**: validateBlockReferences(String code) — 코드 내 블록 참조가 실제 존재하는지 RegistryLexicon으로 검증. "Blocks.RUBY_ORE" 같은 가짜 블록 차단.
- **상수**: 없음
- **의존**: RegistryLexicon

### 055. SkillValidator — 엔티티 존재 검증
- **파일**: task/skill/SkillValidator.java
- **작업**: validateEntityReferences(String code) — 코드 내 엔티티 타입 참조 검증. 존재하지 않는 엔티티 차단.
- **상수**: 없음
- **의존**: RegistryLexicon

### 056. SkillValidator — 좌표 범위 검증
- **파일**: task/skill/SkillValidator.java
- **작업**: validateCoordinateRanges(String code) — Y좌표 -64~320 범위, 현재 위치에서 너무 먼 좌표(1000블록+) 참조 경고. 비현실적 좌표 차단.
- **상수**: `MAX_COORDINATE_DISTANCE = 1000`
- **의존**: 없음

### 057. SkillValidator — 종합 검증 파이프라인
- **파일**: task/skill/SkillValidator.java
- **작업**: validate(String code) — 050~056 모든 검증 순차 실행. ValidationResult(boolean valid, List<String> errors, List<String> warnings) 반환.
- **상수**: 없음
- **의존**: 050-056

### 058. SkillValidator — 코드 크기 제한
- **파일**: task/skill/SkillValidator.java
- **작업**: validateCodeSize(String code) — 최대 라인 수, 최대 문자 수 제한. 너무 큰 코드 거부. 복잡도 점수 계산.
- **상수**: `MAX_CODE_LINES = 200`, `MAX_CODE_CHARS = 10000`
- **의존**: 없음

### 059. SkillLibrary — 통합 파사드
- **파일**: task/skill/SkillLibrary.java
- **작업**: class SkillLibrary. SkillRegistry + SkillEmbedding + SkillComposer + SkillExecutor + SkillVersionManager + SkillValidator 통합. store()/retrieve()/execute()/search() 고수준 API.
- **상수**: 없음
- **의존**: 006, 015, 022, 030, 040, 050

### 060. SkillLibrary — 스킬 검색 + 실행 통합 플로우
- **파일**: task/skill/SkillLibrary.java
- **작업**: findAndExecute(String query, Map<String,Object> context) — 쿼리로 유사 스킬 검색 → 최적 매칭 → 파라미터 매핑 → 실행 → 결과 반환. 스킬 없으면 null 반환(코드 생성 트리거).
- **상수**: `MIN_SIMILARITY_THRESHOLD = 0.6`
- **의존**: 059

---

## B. 자동 커리큘럼 엔진 (061-100)

### 061. AutoCurriculumEngine — 기본 구조
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: class AutoCurriculumEngine. analyzeState() → generateGoal() → trackProgress() 사이클. 현재 스킬 인벤토리와 월드 상태를 분석해 다음 학습 목표 생성.
- **상수**: 없음
- **의존**: 059

### 062. AutoCurriculumEngine — 스킬 인벤토리 분석
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: analyzeSkillInventory(SkillRegistry registry) — 카테고리별 스킬 수, 평균 성공률, 최근 사용 빈도 산출. SkillInventoryReport 반환.
- **상수**: 없음
- **의존**: 006

### 063. AutoCurriculumEngine — 월드 상태 분석
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: analyzeWorldState(CompanionEntity companion) — 현재 바이옴, 주변 자원, 위험 요소(몹/용암/낙하), 시간(낮/밤), 날씨 분석. WorldStateReport 반환.
- **상수**: 없음
- **의존**: observation/CompanionPerceptionSystem

### 064. AutoCurriculumEngine — 바이옴별 목표 매핑
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: getBiomeGoals(Biome biome) — 바이옴별 적합한 목표 리스트. 사막→모래/선인장/사원, 숲→나무/식량/은신처, 동굴→광석/채굴. Map<Biome, List<CurriculumGoal>> 매핑.
- **상수**: 없음
- **의존**: 063

### 065. AutoCurriculumEngine — 자원 기반 목표 생성
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateResourceGoal(WorldStateReport report) — 주변에 있는 자원 기반 목표. "근처에 철 광석 → 철 채굴 스킬 학습". 자원 종류와 양에 따라 우선순위.
- **상수**: 없음
- **의존**: 063

### 066. AutoCurriculumEngine — 위험 기반 목표 생성
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateSafetyGoal(WorldStateReport report) — 위험 감지 시 대응 스킬 학습 목표. "크리퍼 빈번 → 원거리 전투 스킬". "용암 근처 → 내화 포션 제조 스킬".
- **상수**: 없음
- **의존**: 063

### 067. AutoCurriculumEngine — 난이도 점진적 증가
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: adjustDifficulty(CurriculumGoal goal, SkillInventoryReport report) — 현재 스킬 레벨 기반 난이도 조절. 성공률 높으면 더 어려운 목표, 낮으면 쉬운 목표. 1~10 난이도 스케일.
- **상수**: `DIFFICULTY_MIN = 1`, `DIFFICULTY_MAX = 10`
- **의존**: 062

### 068. CurriculumGoal — 목표 데이터 클래스
- **파일**: task/curriculum/CurriculumGoal.java
- **작업**: record CurriculumGoal(String description, SkillCategory category, int difficulty, List<String> requiredSkills, List<String> rewardSkills, GoalStatus status). 커리큘럼 목표 하나의 전체 정보.
- **상수**: 없음
- **의존**: 없음

### 069. CurriculumGoal — 목표 상태 관리
- **파일**: task/curriculum/CurriculumGoal.java
- **작업**: enum GoalStatus(PENDING, IN_PROGRESS, COMPLETED, FAILED, SKIPPED). withStatus(GoalStatus) 상태 전이. 불변 레코드.
- **상수**: 없음
- **의존**: 068

### 070. AutoCurriculumEngine — 목표 우선순위 정렬
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: prioritizeGoals(List<CurriculumGoal> goals) — 난이도, 긴급도(위험 대응 우선), 플레이어 선호도 가중치 종합. 정렬된 목표 리스트 반환.
- **상수**: `URGENCY_WEIGHT = 2.0`, `PREFERENCE_WEIGHT = 1.5`
- **의존**: 068

### 071. AutoCurriculumEngine — 다음 목표 선택
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: selectNextGoal() — 전체 분석 → 목표 생성 → 우선순위 정렬 → 최상위 목표 반환. 핵심 메서드. 매 호출 시 최신 상태 반영.
- **상수**: 없음
- **의존**: 062, 063, 070

### 072. AutoCurriculumEngine — 커리큘럼 히스토리 기록
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: List<CurriculumHistoryEntry> history. recordCompletion(CurriculumGoal, boolean success, long duration). 완료/실패 기록. 학습 진행 추적.
- **상수**: `MAX_HISTORY_SIZE = 500`
- **의존**: 068

### 073. CurriculumHistoryEntry — 히스토리 데이터
- **파일**: task/curriculum/CurriculumHistoryEntry.java
- **작업**: record CurriculumHistoryEntry(CurriculumGoal goal, boolean success, long durationMs, long timestamp, String failureReason). 과거 학습 기록 하나.
- **상수**: 없음
- **의존**: 068

### 074. AutoCurriculumEngine — 실패 패턴 분석
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: analyzeFailurePatterns() — 히스토리에서 반복 실패 패턴 추출. 같은 카테고리 3회 연속 실패 → 난이도 하향. 같은 목표 2회 실패 → 건너뛰기.
- **상수**: `CONSECUTIVE_FAIL_THRESHOLD = 3`
- **의존**: 072

### 075. AutoCurriculumEngine — 플레이어 피드백 반영
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: applyPlayerFeedback(String feedback) — "전투 배워" → 전투 카테고리 가중치 증가. "농사 하지마" → 농업 카테고리 가중치 감소. 피드백 → 선호도 맵 갱신.
- **상수**: 없음
- **의존**: 071

### 076. AutoCurriculumEngine — 플레이어 선호도 맵
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: Map<SkillCategory, Double> playerPreferences. 피드백과 플레이어 행동 패턴으로 갱신. 기본값 1.0. 0.0=완전 비활성, 2.0=최우선.
- **상수**: `DEFAULT_PREFERENCE = 1.0`
- **의존**: 075

### 077. AutoCurriculumEngine — 플레이어 행동 관찰로 선호도
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: observePlayerBehavior(PlayerAction action) — 플레이어가 전투 많이 하면 전투 선호도 자동 증가. 건축 많이 하면 건축 선호도 증가. 명시적 피드백 없어도 적응.
- **상수**: `BEHAVIOR_WEIGHT_INCREMENT = 0.1`
- **의존**: 076

### 078. AutoCurriculumEngine — 장기 목표 엔진(V4) 연동
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: integrateWithLongTermGoals(LongTermGoalEngine engine) — V4 장기 목표("다이아 풀셋")가 있으면 커리큘럼을 해당 목표 방향으로 조정. 장기 목표 하위 목표 자동 생성.
- **상수**: 없음
- **의존**: task/goal/LongTermGoalEngine

### 079. AutoCurriculumEngine — 장기 목표 하위 분해
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: decomposeLongTermGoal(String goal) — "다이아 풀셋" → ["철 곡괭이 제작", "다이아 채굴", "다이아 갑옷 제작", ...] 하위 목표 자동 분해.
- **상수**: 없음
- **의존**: 078

### 080. AutoCurriculumEngine — 스킬 갭 분석
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: analyzeSkillGaps(CurriculumGoal goal) — 목표 달성에 필요한 스킬 중 없는 것 식별. 갭 리스트 → 선행 학습 목표 자동 생성.
- **상수**: 없음
- **의존**: 062, 068

### 081. AutoCurriculumEngine — 선행 학습 체인
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: buildPrerequisiteChain(CurriculumGoal goal) — 선행 스킬 → 선행의 선행 → ... 재귀적 체인 구축. 가장 기초부터 학습 순서 생성.
- **상수**: `MAX_CHAIN_DEPTH = 5`
- **의존**: 080

### 082. AutoCurriculumEngine — 일일 커리큘럼 계획
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: planDailyCurriculum() — 게임 1일(20분) 분량 학습 계획. 아침: 쉬운 복습, 낮: 새로운 도전, 저녁: 정리. 3~5개 목표.
- **상수**: `GOALS_PER_DAY = 5`
- **의존**: 071

### 083. AutoCurriculumEngine — 커리큘럼 진행도 계산
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: getProgressReport() — CurriculumProgressReport(총 학습 스킬 수, 카테고리별 진행률, 현재 난이도, 최근 성공률, 일일 달성률). 전체 진행 상황 요약.
- **상수**: 없음
- **의존**: 072

### 084. AutoCurriculumEngine — 마일스톤 감지
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: checkMilestones() — 스킬 10개 달성, 카테고리 완성, 연속 5회 성공 등 마일스톤 감지. 이벤트 발행. 축하 메시지 트리거.
- **상수**: `MILESTONE_SKILL_COUNT = 10`, `MILESTONE_STREAK = 5`
- **의존**: 072

### 085. AutoCurriculumEngine — 환경 변화 감지
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: detectEnvironmentChange() — 바이옴 변경, 차원 이동(네더/엔드) 감지 시 커리큘럼 즉시 재생성. 새 환경에 맞는 목표로 전환.
- **상수**: 없음
- **의존**: 063

### 086. AutoCurriculumEngine — 네더 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateNetherCurriculum() — 네더 진입 시 전용 커리큘럼. 용암 회피, 블레이즈 전투, 요새 탐색, 포션 재료 수집. 난이도 7~9.
- **상수**: 없음
- **의존**: 064

### 087. AutoCurriculumEngine — 엔드 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateEndCurriculum() — 엔드 진입 시 전용 커리큘럼. 엔더맨 전투, 드래곤 전략, 엔드시티 탐색. 난이도 9~10.
- **상수**: 없음
- **의존**: 064

### 088. AutoCurriculumEngine — 초반 생존 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateEarlySurvivalCurriculum() — 스킬 0~5개일 때 기본 생존 커리큘럼. 나무 채집 → 도구 제작 → 은신처 → 식량. 난이도 1~3.
- **상수**: 없음
- **의존**: 062

### 089. AutoCurriculumEngine — 커리큘럼 리셋
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: resetCurriculum() — 히스토리 유지하되 현재 진행 중 목표 초기화. 플레이어가 "다시 처음부터" 요청 시 사용.
- **상수**: 없음
- **의존**: 072

### 090. CurriculumNbtSerializer — 커리큘럼 NBT 직렬화
- **파일**: task/curriculum/CurriculumNbtSerializer.java
- **작업**: NbtCompound serialize(AutoCurriculumEngine engine) — 현재 목표, 히스토리, 선호도 맵, 진행도 전체 NBT 직렬화. 월드 저장 시 호출.
- **상수**: 없음
- **의존**: 068, 073

### 091. CurriculumNbtSerializer — 커리큘럼 NBT 역직렬화
- **파일**: task/curriculum/CurriculumNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, AutoCurriculumEngine engine) — NBT에서 커리큘럼 상태 복원. 월드 로드 시 호출. 손상 데이터 안전 처리.
- **상수**: 없음
- **의존**: 090

### 092. AutoCurriculumEngine — 탐색 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateExplorationCurriculum() — 탐색 목표. 새 바이옴 발견, 구조물(마을/사원/요새) 탐색, 지도 작성. 난이도 3~6.
- **상수**: 없음
- **의존**: 064

### 093. AutoCurriculumEngine — 건축 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateBuildingCurriculum() — 건축 목표. 임시 은신처 → 집 → 농장 구조물 → 성. 난이도 점진 증가.
- **상수**: 없음
- **의존**: 064

### 094. AutoCurriculumEngine — 전투 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateCombatCurriculum() — 전투 목표. 좀비 → 스켈레톤 → 크리퍼 → 엔더맨 → 보스. 무기/방어구 업그레이드 포함.
- **상수**: 없음
- **의존**: 064

### 095. AutoCurriculumEngine — 제작 커리큘럼
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: generateCraftingCurriculum() — 제작 목표. 기본 도구 → 갑옷 → 포션 → 인챈트. 재료 수집 선행 목표 포함.
- **상수**: 없음
- **의존**: 064

### 096. AutoCurriculumEngine — 커리큘럼 다양성 보장
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: ensureDiversity(List<CurriculumGoal> goals) — 같은 카테고리 연속 3개 금지. 카테고리 로테이션. 단조로움 방지.
- **상수**: `MAX_SAME_CATEGORY_CONSECUTIVE = 3`
- **의존**: 070

### 097. AutoCurriculumEngine — 학습 속도 적응
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: adaptLearningRate() — 최근 10개 목표 성공률 80%+ → 난이도 빠르게 증가. 40% 미만 → 난이도 감소. 적응적 속도 조절.
- **상수**: `FAST_LEARN_THRESHOLD = 0.8`, `SLOW_LEARN_THRESHOLD = 0.4`
- **의존**: 072

### 098. AutoCurriculumEngine — 목표 만료 처리
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: expireStaleGoals() — 게임 5일(100분) 이상 진행 중인 목표 자동 만료. 상황 변화로 무의미해진 목표 정리.
- **상수**: `GOAL_EXPIRY_TICKS = 120000`
- **의존**: 068

### 099. AutoCurriculumEngine — 커리큘럼 이벤트 발행
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: CurriculumEvent enum(GOAL_GENERATED, GOAL_STARTED, GOAL_COMPLETED, GOAL_FAILED, MILESTONE_REACHED, DIFFICULTY_CHANGED). 이벤트 리스너 패턴. 다른 시스템 연동.
- **상수**: 없음
- **의존**: 없음

### 100. AutoCurriculumEngine — tick() 메서드 통합
- **파일**: task/curriculum/AutoCurriculumEngine.java
- **작업**: tick() — 매 60틱(3초)마다 환경 변화 체크 → 목표 만료 처리 → 현재 목표 없으면 새 목표 선택 → 진행도 갱신. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 60`
- **의존**: 061-099

---

## C. 자기 검증 엔진 (101-140)

### 101. SelfVerificationEngine — 기본 구조
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: class SelfVerificationEngine. verify(SkillExecutionResult result, CurriculumGoal goal) — 실행 결과 검증. 3가지 피드백 수집 → 종합 판단.
- **상수**: 없음
- **의존**: 039, 068

### 102. SelfVerificationEngine — 환경 피드백 수집
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: collectEnvironmentFeedback(CompanionEntity companion, Map<String,Object> beforeState) — 실행 전후 환경 비교. 인벤토리 변화, 위치 변화, 블록 변화, HP 변화 수집.
- **상수**: 없음
- **의존**: 없음

### 103. SelfVerificationEngine — 인벤토리 변화 감지
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: detectInventoryChanges(Map<Item,Integer> before, Map<Item,Integer> after) — 아이템 증가/감소 목록. 목표와 일치하는 변화인지 판단.
- **상수**: 없음
- **의존**: 102

### 104. SelfVerificationEngine — 위치 변화 감지
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: detectPositionChange(BlockPos before, BlockPos after) — 이동 거리, 방향, 고도 변화. "목표 위치에 도달했는가" 판단.
- **상수**: 없음
- **의존**: 102

### 105. SelfVerificationEngine — 블록 변화 감지
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: detectBlockChanges(Set<BlockPos> monitoredPositions) — 감시 영역 내 블록 변화 추적. 건축/채굴 결과 확인.
- **상수**: `MONITOR_RADIUS = 16`
- **의존**: 102

### 106. SelfVerificationEngine — HP/상태 변화 감지
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: detectHealthChanges(double hpBefore, double hpAfter, double hungerBefore, double hungerAfter) — 체력/배고픔 변화. 전투 결과, 식량 소비 확인.
- **상수**: 없음
- **의존**: 102

### 107. SelfVerificationEngine — 실행 에러 분석
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: analyzeExecutionError(SkillExecutionResult result) — 예외 타입 분류(NullPointer, Timeout, ClassCast, IndexOutOfBounds). 에러별 원인 추론 문자열 생성.
- **상수**: 없음
- **의존**: 039

### 108. SelfVerificationEngine — 타임아웃 분석
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: analyzeTimeout(SkillExecutionResult result) — 타임아웃 원인 추론. 경로 막힘? 무한 루프? 자원 부족 대기? 실행 시간 패턴 분석.
- **상수**: 없음
- **의존**: 107

### 109. SelfVerificationEngine — 예외 패턴 분류
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: classifyException(Exception e) — enum ErrorCategory(RESOURCE_MISSING, PATH_BLOCKED, ENTITY_NOT_FOUND, INVENTORY_FULL, TOOL_BROKEN, UNKNOWN). 예외 → 카테고리 매핑.
- **상수**: 없음
- **의존**: 107

### 110. SelfVerificationEngine — LLM 자기 평가 요청
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: requestLlmSelfEvaluation(CurriculumGoal goal, SkillExecutionResult result, EnvironmentFeedback feedback) — LLM에게 "목표: X, 결과: Y, 환경변화: Z → 성공인가?" 질의. 판단+이유 반환.
- **상수**: 없음
- **의존**: 102, 107

### 111. SelfVerificationEngine — LLM 평가 프롬프트 생성
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: buildEvaluationPrompt(CurriculumGoal goal, SkillExecutionResult result, EnvironmentFeedback feedback) — 구조화된 프롬프트. 목표/실행결과/환경변화/질문 포함. 간결하게(토큰 절약).
- **상수**: `MAX_PROMPT_TOKENS = 500`
- **의존**: 110

### 112. SelfVerificationEngine — LLM 평가 비용 제어
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: shouldUseLlmEvaluation(SkillExecutionResult result) — 명확한 성공/실패는 LLM 호출 생략. 애매한 경우만 LLM. gpt-4o-mini 사용. 비용 최소화.
- **상수**: `LLM_EVAL_COST_LIMIT_PER_HOUR = 0.10`
- **의존**: 110

### 113. SelfVerificationEngine — 종합 검증 판단
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: judge(EnvironmentFeedback env, ErrorAnalysis error, LlmEvaluation llm) — 3가지 피드백 종합. 2/3 이상 성공이면 성공 판정. VerificationResult(PASS/FAIL/PARTIAL) 반환.
- **상수**: 없음
- **의존**: 102, 107, 110

### 114. VerificationResult — 검증 결과 데이터
- **파일**: task/verification/VerificationResult.java
- **작업**: record VerificationResult(VerificationStatus status, double confidence, String reason, EnvironmentFeedback envFeedback, ErrorAnalysis errorAnalysis, LlmEvaluation llmEval). 검증 전체 결과.
- **상수**: 없음
- **의존**: 없음

### 115. SelfVerificationEngine — 성공 시 스킬 강화
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: reinforceSkill(SkillRecord skill, VerificationResult result) — 성공 시 성공률 갱신 + lastUsedAt 갱신. PARTIAL이면 성공률 50% 반영.
- **상수**: 없음
- **의존**: 002, 114

### 116. SelfVerificationEngine — 실패 시 원인 분석
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: analyzeFailureCause(VerificationResult result) — FailureCause enum(WRONG_RECIPE, MISSING_TOOL, BAD_LOCATION, MOB_INTERFERENCE, CODE_BUG, TIMEOUT). 원인 → 수정 방향 매핑.
- **상수**: 없음
- **의존**: 114

### 117. SelfVerificationEngine — 실패 후 수정 전략 결정
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: determineFixStrategy(FailureCause cause) — MISSING_TOOL → 도구 제작 먼저. BAD_LOCATION → 위치 변경. CODE_BUG → 코드 재생성 요청. 수정 전략 반환.
- **상수**: 없음
- **의존**: 116

### 118. SelfVerificationEngine — 코드 수정 요청
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: requestCodeFix(SkillRecord skill, VerificationResult result) — LLM에게 "이 코드가 실패함. 에러: X, 환경: Y. 수정해줘." 요청. 수정된 코드 반환.
- **상수**: 없음
- **의존**: 116

### 119. SelfVerificationEngine — 재시도 관리
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: RetryManager. 스킬별 재시도 횟수 추적. 최대 3회. 매 재시도마다 수정 적용. 3회 초과 시 포기.
- **상수**: `MAX_RETRIES = 3`
- **의존**: 118

### 120. SelfVerificationEngine — 재시도 간격
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: getRetryDelay(int attemptNumber) — 1차: 즉시, 2차: 5초, 3차: 15초. 지수 백오프. 같은 실패 반복 방지.
- **상수**: `BASE_RETRY_DELAY_MS = 5000`
- **의존**: 119

### 121. SelfVerificationEngine — 포기 후 학습
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: learnFromGiveUp(SkillRecord skill, List<VerificationResult> attempts) — 3회 실패 후 포기 시 실패 패턴 기록. "이 상황에서 이 스킬은 안 됨" 메모리 저장.
- **상수**: 없음
- **의존**: 119

### 122. SelfVerificationEngine — 검증 결과 메모리 저장
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: saveToMemory(VerificationResult result) — MemorySystem에 검증 결과 이벤트 저장. 성공/실패 경험 축적. 나중에 유사 상황 참조.
- **상수**: 없음
- **의존**: MemorySystem

### 123. SelfVerificationEngine — 과거 검증 결과 참조
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: queryPastVerifications(String skillName) — MemorySystem에서 해당 스킬 과거 검증 결과 조회. 반복 실패 패턴 확인. 실행 전 경고.
- **상수**: 없음
- **의존**: 122

### 124. SelfVerificationEngine — 환경 스냅샷 캡처
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: captureSnapshot(CompanionEntity companion) — EnvironmentSnapshot(position, inventory, health, hunger, time, weather, nearbyEntities, nearbyBlocks). 실행 전후 비교용.
- **상수**: 없음
- **의존**: 없음

### 125. EnvironmentSnapshot — 환경 스냅샷 데이터
- **파일**: task/verification/EnvironmentSnapshot.java
- **작업**: record EnvironmentSnapshot(BlockPos position, Map<Item,Integer> inventory, double health, double hunger, long gameTime, boolean isRaining, List<String> nearbyEntities). 특정 시점 환경 상태.
- **상수**: 없음
- **의존**: 없음

### 126. SelfVerificationEngine — 스냅샷 비교
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: compareSnapshots(EnvironmentSnapshot before, EnvironmentSnapshot after) — 모든 필드 비교. SnapshotDiff(Map<String, Object> changes) 반환. 변화 항목만 추출.
- **상수**: 없음
- **의존**: 124, 125

### 127. SelfVerificationEngine — 목표별 성공 기준 정의
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: defineSuccessCriteria(CurriculumGoal goal) — 목표 유형별 성공 조건 자동 생성. 채굴 → 아이템 획득. 건축 → 블록 설치. 전투 → 몹 처치.
- **상수**: 없음
- **의존**: 068

### 128. SelfVerificationEngine — 채굴 검증
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: verifyMiningResult(SnapshotDiff diff, CurriculumGoal goal) — 목표 광석/아이템이 인벤토리에 추가되었는지. 수량 목표 달성 여부.
- **상수**: 없음
- **의존**: 126, 127

### 129. SelfVerificationEngine — 건축 검증
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: verifyBuildingResult(SnapshotDiff diff, CurriculumGoal goal) — 목표 구조물 블록이 설치되었는지. 설계도 대비 완성도 체크.
- **상수**: 없음
- **의존**: 126, 127

### 130. SelfVerificationEngine — 전투 검증
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: verifyCombatResult(SnapshotDiff diff, CurriculumGoal goal) — 목표 몹 처치 여부. 체력 소비 합리성. 전리품 획득.
- **상수**: 없음
- **의존**: 126, 127

### 131. SelfVerificationEngine — 이동 검증
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: verifyMovementResult(SnapshotDiff diff, CurriculumGoal goal) — 목표 위치 도달 여부. 경로 이탈 감지. 도달 시간 합리성.
- **상수**: 없음
- **의존**: 126, 127

### 132. SelfVerificationEngine — 제작 검증
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: verifyCraftingResult(SnapshotDiff diff, CurriculumGoal goal) — 목표 아이템 제작 완료 여부. 재료 소비 확인. 인벤토리에 결과물 존재.
- **상수**: 없음
- **의존**: 126, 127

### 133. SelfVerificationEngine — 부분 성공 판정
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: evaluatePartialSuccess(SnapshotDiff diff, CurriculumGoal goal) — 목표 50% 이상 달성 시 PARTIAL. 진행률 계산. "5개 중 3개 채굴" = 60% 부분 성공.
- **상수**: `PARTIAL_SUCCESS_THRESHOLD = 0.5`
- **의존**: 127

### 134. SelfVerificationEngine — 예상치 못한 부작용 감지
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: detectSideEffects(SnapshotDiff diff) — 목표와 무관한 변화 감지. 의도치 않은 블록 파괴, 아이템 손실, 몹 공격 유발. 경고 발행.
- **상수**: 없음
- **의존**: 126

### 135. SelfVerificationEngine — 검증 통계
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: VerificationStats. 총 검증 수, 성공/실패/부분 비율, 평균 재시도 횟수, 카테고리별 성공률. 학습 효율 측정.
- **상수**: 없음
- **의존**: 114

### 136. SelfVerificationEngine — 검증 NBT 직렬화
- **파일**: task/verification/VerificationNbtSerializer.java
- **작업**: NbtCompound serialize(VerificationStats stats) — 검증 통계 + 최근 검증 결과 10개 NBT 직렬화. 월드 저장 시 포함.
- **상수**: `RECENT_RESULTS_TO_SAVE = 10`
- **의존**: 135

### 137. SelfVerificationEngine — 검증 NBT 역직렬화
- **파일**: task/verification/VerificationNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, SelfVerificationEngine engine) — NBT에서 검증 통계 + 최근 결과 복원.
- **상수**: 없음
- **의존**: 136

### 138. SelfVerificationEngine — 연속 실패 경고
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: checkConsecutiveFailures() — 같은 카테고리 5회 연속 실패 시 커리큘럼 난이도 강제 하향 요청. 이벤트 발행.
- **상수**: `CONSECUTIVE_FAIL_ALERT = 5`
- **의존**: 135

### 139. SelfVerificationEngine — 검증 결과 → 커리큘럼 피드백
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: feedbackToCurriculum(VerificationResult result, AutoCurriculumEngine curriculum) — 검증 결과를 커리큘럼에 피드백. 성공 → 다음 목표. 실패 → 난이도 조정.
- **상수**: 없음
- **의존**: 114, 061

### 140. SelfVerificationEngine — tick() 통합
- **파일**: task/verification/SelfVerificationEngine.java
- **작업**: tick() — 실행 중 스킬 완료 감지 → 검증 파이프라인 실행 → 결과 처리 → 스킬 강화/수정 → 메모리 저장 → 커리큘럼 피드백. CompanionBrain에 연결.
- **상수**: 없음
- **의존**: 101-139

---

## D. 코드 자동 생성 엔진 (141-170)

### 141. CodeGenerationEngine — 기본 구조
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: class CodeGenerationEngine. generate(String taskDescription, Map<String,Object> context) — LLM에게 상황+도구 → Java 코드 생성 요청. GeneratedCode 반환.
- **상수**: 없음
- **의존**: 없음

### 142. CodeGenerationEngine — 코드 생성 프롬프트
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: buildCodeGenPrompt(String task, Map<String,Object> context) — 시스템 프롬프트(사용 가능 API 목록, 제약 조건) + 유저 프롬프트(상황, 목표). 구조화된 출력 요청.
- **상수**: 없음
- **의존**: 없음

### 143. CodeGenerationEngine — 사용 가능 API 문서 생성
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: generateApiDocs() — 스킬 코드에서 사용 가능한 API 목록 문서화. companion.moveTo(), companion.breakBlock(), companion.placeBlock(), inventory 접근 등. 화이트리스트 기반.
- **상수**: 없음
- **의존**: 없음

### 144. CodeGenerationEngine — 컨텍스트 정보 수집
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: collectContext(CompanionEntity companion) — 현재 인벤토리, 위치, 바이옴, 시간, 체력, 주변 엔티티/블록 수집. 프롬프트에 포함할 컨텍스트.
- **상수**: 없음
- **의존**: 없음

### 145. CodeGenerationEngine — 기존 스킬 참조
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: includeRelevantSkills(String task, SkillLibrary library) — 유사 스킬 검색 → 참고 코드로 프롬프트에 포함. "이런 비슷한 코드가 이미 있으니 참고해." 품질 향상.
- **상수**: `MAX_REFERENCE_SKILLS = 3`
- **의존**: 059

### 146. CodeGenerationEngine — LLM 호출 (gpt-4o-mini)
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: callLlm(String prompt) — gpt-4o-mini API 호출. temperature=0.2 (결정적). max_tokens=2000. 코드 블록 추출. JSON 응답 파싱.
- **상수**: `CODE_GEN_MODEL = "gpt-4o-mini"`, `CODE_GEN_TEMPERATURE = 0.2`
- **의존**: 없음

### 147. CodeGenerationEngine — 코드 블록 추출
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: extractCodeBlock(String llmResponse) — LLM 응답에서 ```java ... ``` 코드 블록 추출. 여러 블록이면 가장 긴 것 선택. 코드 블록 없으면 에러.
- **상수**: 없음
- **의존**: 146

### 148. CodeGenerationEngine — 생성 코드 안전성 검증
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: validateGenerated(String code) — SkillValidator.validate() 호출. 추가로 System.exit/Runtime.exec/File IO/Network IO 차단. 안전한 코드만 통과.
- **상수**: 없음
- **의존**: 057

### 149. CodeGenerationEngine — 코드 실행 샌드박스
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: executeSandboxed(String code, Map<String,Object> context) — 제한된 환경에서 코드 실행. 타임아웃 30초. 허용 API만 접근 가능. 메모리 제한.
- **상수**: `SANDBOX_TIMEOUT_MS = 30000`, `SANDBOX_MEMORY_MB = 64`
- **의존**: 148

### 150. CodeGenerationEngine — 성공 코드 → 스킬 저장
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: saveAsSkill(String taskDescription, String code, SkillExecutionResult result) — 성공한 코드를 SkillRecord로 변환 → SkillLibrary에 등록. 이름/설명 자동 생성.
- **상수**: 없음
- **의존**: 059, 001

### 151. CodeGenerationEngine — 실패 시 에러 피드백 코드 수정
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: fixCode(String originalCode, SkillExecutionResult failResult, EnvironmentFeedback feedback) — LLM에게 "이 코드가 실패. 에러: X. 환경: Y. 수정해줘." 재요청.
- **상수**: 없음
- **의존**: 146

### 152. CodeGenerationEngine — 코드 수정 프롬프트
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: buildFixPrompt(String code, String error, EnvironmentFeedback feedback) — 원본 코드 + 에러 메시지 + 환경 변화 포함. "다음을 수정해줘" 지시. 간결한 프롬프트.
- **상수**: 없음
- **의존**: 151

### 153. CodeGenerationEngine — 재시도 루프
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: generateWithRetry(String task, Map<String,Object> context) — 생성 → 검증 → 실행 → 실패 시 수정 → 재실행. 최대 3회. 최종 성공 시 스킬 저장.
- **상수**: `MAX_CODE_GEN_RETRIES = 3`
- **의존**: 141, 148, 149, 151

### 154. CodeGenerationEngine — 비동기 코드 생성
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: generateAsync(String task, Map<String,Object> context) — CompletableFuture<GeneratedCode> 반환. LLM 호출 중 게임 틱 계속 진행. 결과 콜백.
- **상수**: 없음
- **의존**: 141

### 155. CodeGenerationEngine — 코드 캐싱
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: Map<String, String> codeCache. 동일 태스크 설명 → 캐시된 코드 반환. LLM 호출 비용 절감. 캐시 TTL 관리.
- **상수**: `CACHE_MAX_SIZE = 100`, `CACHE_TTL_MS = 3600000`
- **의존**: 141

### 156. CodeGenerationEngine — 비용 추적
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: CostTracker. 시간당/일별 LLM API 비용 추적. 한도 초과 시 코드 생성 중단. 캐시 우선 사용.
- **상수**: `HOURLY_COST_LIMIT = 0.50`, `DAILY_COST_LIMIT = 5.00`
- **의존**: 146

### 157. CodeGenerationEngine — 코드 템플릿
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: Map<String, String> codeTemplates. 자주 쓰는 패턴(이동, 채굴, 건축, 제작) 템플릿. LLM에게 템플릿 기반 생성 지시. 품질 향상.
- **상수**: 없음
- **의존**: 없음

### 158. CodeGenerationEngine — 채굴 코드 템플릿
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: getMiningTemplate() — 광석 위치 스캔 → 이동 → 채굴 → 인벤토리 확인 패턴. LLM이 템플릿 위에 구체적 광석/도구 채워넣기.
- **상수**: 없음
- **의존**: 157

### 159. CodeGenerationEngine — 건축 코드 템플릿
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: getBuildingTemplate() — 위치 선정 → 기초 설치 → 벽 → 지붕 패턴. 블록 종류/크기를 LLM이 결정.
- **상수**: 없음
- **의존**: 157

### 160. CodeGenerationEngine — 전투 코드 템플릿
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: getCombatTemplate() — 적 감지 → 무기 장착 → 접근 → 공격 → 회피 패턴. 적 종류별 전략을 LLM이 결정.
- **상수**: 없음
- **의존**: 157

### 161. CodeGenerationEngine — 제작 코드 템플릿
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: getCraftingTemplate() — 재료 확인 → 작업대 찾기/설치 → 제작 실행 패턴. 레시피는 LLM이 결정.
- **상수**: 없음
- **의존**: 157

### 162. GeneratedCode — 생성 코드 데이터 클래스
- **파일**: task/codegen/GeneratedCode.java
- **작업**: record GeneratedCode(String code, String taskDescription, String model, int tokensUsed, double cost, long generatedAt, boolean validated). 생성된 코드 메타데이터.
- **상수**: 없음
- **의존**: 없음

### 163. CodeGenerationEngine — RegistryLexicon 연동
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: enrichPromptWithRegistry(String prompt) — 프롬프트에 현재 사용 가능한 아이템/블록/레시피 정보 포함. RegistryLexicon에서 관련 항목만 추출. 환각 방지.
- **상수**: 없음
- **의존**: RegistryLexicon

### 164. CodeGenerationEngine — 코드 품질 점수
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: scoreCodeQuality(String code) — 에러 핸들링 존재, 타임아웃 고려, 널 체크, 범위 검증 등 품질 지표. 0.0~1.0 점수. 낮으면 재생성 요청.
- **상수**: `MIN_QUALITY_SCORE = 0.5`
- **의존**: 없음

### 165. CodeGenerationEngine — 코드 최적화
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: optimizeCode(String code) — 불필요한 반복 제거, 상수 인라인, 사용 안 하는 변수 제거. 간단한 정적 최적화. 실행 효율 향상.
- **상수**: 없음
- **의존**: 없음

### 166. CodeGenerationEngine — 코드 문서화 자동 생성
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: generateDocs(String code) — 생성된 코드에 주석 자동 추가. 메서드 설명, 파라미터, 반환값. 나중에 코드 이해/수정 용이.
- **상수**: 없음
- **의존**: 없음

### 167. CodeGenerationEngine — 코드 생성 로그
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: List<CodeGenerationLog> logs. 매 생성마다 태스크/프롬프트/결과/비용/성공여부 기록. 디버깅+비용 분석용.
- **상수**: `MAX_GEN_LOGS = 100`
- **의존**: 162

### 168. CodeGenerationEngine — NBT 직렬화
- **파일**: task/codegen/CodeGenNbtSerializer.java
- **작업**: NbtCompound serialize(CodeGenerationEngine engine) — 캐시, 비용 추적, 로그 NBT 직렬화. 코드 템플릿은 직렬화 불필요(코드에 내장).
- **상수**: 없음
- **의존**: 155, 156, 167

### 169. CodeGenerationEngine — NBT 역직렬화
- **파일**: task/codegen/CodeGenNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, CodeGenerationEngine engine) — NBT에서 캐시, 비용 추적, 로그 복원.
- **상수**: 없음
- **의존**: 168

### 170. CodeGenerationEngine — tick() 통합
- **파일**: task/codegen/CodeGenerationEngine.java
- **작업**: tick() — 비동기 코드 생성 완료 체크 → 검증 → 실행 → 결과 처리. 새 코드 생성 요청 큐 처리. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 20`
- **의존**: 141-169

---

## E. 관찰 기반 학습 (171-190)

### 171. ObservationToSkillConverter — 기본 구조
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: class ObservationToSkillConverter. observe(PlayerAction action) → analyzePattern() → generateSkill(). 플레이어 행동 관찰 → 스킬 변환 파이프라인.
- **상수**: 없음
- **의존**: 059

### 172. ObservationToSkillConverter — 플레이어 행동 추적
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: trackPlayerAction(PlayerEntity player) — 블록 파괴, 블록 설치, 아이템 사용, 이동, 전투, 제작 행동 감지. PlayerAction 이벤트 생성.
- **상수**: 없음
- **의존**: 없음

### 173. PlayerAction — 행동 데이터 클래스
- **파일**: task/observation/PlayerAction.java
- **작업**: record PlayerAction(ActionType type, BlockPos position, Item item, Entity target, long timestamp). enum ActionType(BREAK_BLOCK, PLACE_BLOCK, USE_ITEM, ATTACK, CRAFT, MOVE).
- **상수**: 없음
- **의존**: 없음

### 174. ObservationToSkillConverter — 행동 시퀀스 수집
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: collectSequence(int maxLength) — 연속 행동 수집. 시간 간격 5초 이상이면 시퀀스 끊기. List<PlayerAction> 반환.
- **상수**: `SEQUENCE_GAP_MS = 5000`, `MAX_SEQUENCE_LENGTH = 50`
- **의존**: 172, 173

### 175. ObservationToSkillConverter — 행동 패턴 인식
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: recognizePattern(List<PlayerAction> sequence) — 반복 패턴 감지. "파괴→수집→파괴→수집" = 채굴 패턴. "설치→설치→설치" = 건축 패턴. PatternType 반환.
- **상수**: `MIN_REPEAT_COUNT = 3`
- **의존**: 174

### 176. ObservationToSkillConverter — 건축 패턴 → 스킬
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: convertBuildPattern(List<PlayerAction> actions) — 블록 설치 순서 + 블록 종류 + 상대 좌표 기록. "플레이어가 이렇게 지었으니 같은 방식으로 짓기" 스킬 생성.
- **상수**: 없음
- **의존**: 175

### 177. ObservationToSkillConverter — 채굴 패턴 → 스킬
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: convertMiningPattern(List<PlayerAction> actions) — 채굴 방향, 도구 선택, 광석 우선순위 패턴 추출. "strip mining" 등 패턴 인식 → 스킬.
- **상수**: 없음
- **의존**: 175

### 178. ObservationToSkillConverter — 전투 패턴 → 스킬
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: convertCombatPattern(List<PlayerAction> actions) — 공격 타이밍, 회피 패턴, 무기 전환, 포션 사용 타이밍 추출. 전투 스타일 스킬.
- **상수**: 없음
- **의존**: 175

### 179. ObservationToSkillConverter — 농업 패턴 → 스킬
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: convertFarmingPattern(List<PlayerAction> actions) — 밭 갈기 → 파종 → 수확 패턴. 작물 종류, 밭 레이아웃, 물 배치 추출.
- **상수**: 없음
- **의존**: 175

### 180. ObservationToSkillConverter — 패턴 → 코드 변환
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: patternToCode(PatternType pattern, List<PlayerAction> actions) — 인식된 패턴을 실행 가능 Java 코드로 변환. 상대 좌표 사용. 반복 구조 생성.
- **상수**: 없음
- **의존**: 176-179

### 181. ObservationToSkillConverter — 스킬 품질 평가
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: evaluateSkillQuality(String code) — 관찰에서 생성된 스킬 품질 점수. 패턴 반복 횟수, 행동 일관성, 코드 복잡도 기반. 낮으면 저장 안 함.
- **상수**: `MIN_OBSERVATION_QUALITY = 0.4`
- **의존**: 180

### 182. ObservationToSkillConverter — 중복 관찰 스킬 병합
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: mergeWithExisting(SkillRecord newSkill, SkillLibrary library) — 유사 스킬 이미 존재 시 병합. 새 패턴으로 기존 스킬 보강. 중복 생성 방지.
- **상수**: 없음
- **의존**: 059

### 183. ObservationToSkillConverter — 관찰 학습 활성화 조건
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: shouldObserve() — 플레이어가 5블록 이내일 때만 관찰. 전투 중이면 관찰 중단. 10초 이상 연속 행동만 의미 있는 패턴.
- **상수**: `OBSERVE_DISTANCE = 5.0`, `MIN_OBSERVE_DURATION_MS = 10000`
- **의존**: 없음

### 184. ObservationToSkillConverter — 건축 구조 캡처
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: captureStructure(BlockPos start, BlockPos end) — 영역 내 블록 구조 캡처. 상대 좌표 변환. 구조 데이터 → 건축 스킬 코드.
- **상수**: `MAX_CAPTURE_SIZE = 32`
- **의존**: 176

### 185. ObservationToSkillConverter — 레드스톤 패턴 캡처
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: captureRedstonePattern(List<PlayerAction> actions) — 레드스톤 배치 패턴 인식. 리피터/비교기/레드스톤 더스트 연결 구조. 자동화 장치 스킬.
- **상수**: 없음
- **의존**: 175

### 186. ObservationToSkillConverter — 관찰 히스토리
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: List<ObservationRecord> observationHistory. 관찰한 패턴 기록. 같은 패턴 3회 이상 관찰 시 스킬 생성 신뢰도 증가.
- **상수**: `MAX_OBSERVATION_HISTORY = 200`
- **의존**: 175

### 187. ObservationToSkillConverter — 관찰 학습 이벤트
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: ObservationEvent enum(PATTERN_DETECTED, SKILL_GENERATED, SKILL_MERGED, OBSERVATION_DISCARDED). 이벤트 리스너 패턴. 대화 시스템 연동("플레이어처럼 해볼게!").
- **상수**: 없음
- **의존**: 없음

### 188. ObservationToSkillConverter — NBT 직렬화
- **파일**: task/observation/ObservationNbtSerializer.java
- **작업**: NbtCompound serialize(ObservationToSkillConverter converter) — 관찰 히스토리, 생성된 스킬 목록 NBT 직렬화.
- **상수**: 없음
- **의존**: 186

### 189. ObservationToSkillConverter — NBT 역직렬화
- **파일**: task/observation/ObservationNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, ObservationToSkillConverter converter) — NBT에서 관찰 히스토리 복원.
- **상수**: 없음
- **의존**: 188

### 190. ObservationToSkillConverter — tick() 통합
- **파일**: task/observation/ObservationToSkillConverter.java
- **작업**: tick() — 매 20틱마다 플레이어 관찰 → 시퀀스 수집 → 패턴 인식 → 임계값 넘으면 스킬 생성. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 20`
- **의존**: 171-189

---

## F. 스킬 라이프사이클 관리 (191-200)

### 191. SkillLifecycleManager — 기본 구조
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: class SkillLifecycleManager. 스킬 수명 관리. 사용 빈도, 성공률, 나이 기반 스킬 관리 정책 실행.
- **상수**: 없음
- **의존**: 006

### 192. SkillLifecycleManager — 스킬 Decay (사용 감쇠)
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: applyDecay() — 게임 5일 이상 미사용 스킬 성공률 5%씩 감소. 장기 미사용 스킬 자연 퇴화. 사용하면 즉시 회복.
- **상수**: `DECAY_INTERVAL_TICKS = 120000`, `DECAY_RATE = 0.05`
- **의존**: 010

### 193. SkillLifecycleManager — 실패율 높은 스킬 자동 개선
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: autoImprove() — 성공률 30% 미만 스킬 자동 감지 → CodeGenerationEngine에 코드 재생성 요청. 개선된 코드로 업데이트.
- **상수**: `AUTO_IMPROVE_THRESHOLD = 0.3`
- **의존**: 141, 041

### 194. SkillLifecycleManager — 스킬 은퇴
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: retireSkill(String name) — 성공률 10% 미만 + 30일 미사용 스킬 자동 은퇴. 히스토리에 보관하되 검색/실행 대상에서 제외.
- **상수**: `RETIRE_SUCCESS_THRESHOLD = 0.1`, `RETIRE_UNUSED_DAYS = 30`
- **의존**: 006

### 195. SkillLifecycleManager — 스킬 통계 수집
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: collectStats() — SkillStats(총 스킬 수, 카테고리별 분포, 평균 성공률, 최다 사용 스킬 Top5, 최근 생성 스킬, 은퇴 스킬 수). 대시보드 데이터.
- **상수**: 없음
- **의존**: 006

### 196. SkillLifecycleManager — 스킬 라이브러리 크기 관리
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: enforceSizeLimit() — MAX_SKILLS 초과 시 점수 기반 삭제. 점수 = 성공률 * 0.4 + 사용빈도 * 0.3 + 최신성 * 0.3. 최저 점수 스킬부터 삭제.
- **상수**: 없음
- **의존**: 011

### 197. SkillLifecycleManager — 스킬 사용 빈도 추적
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: Map<String, Integer> usageCount. 스킬 실행 시 카운트 증가. getUsageRanking() — 사용 빈도 순위. 자주 쓰는 스킬 보호.
- **상수**: 없음
- **의존**: 006

### 198. SkillLifecycleManager — 스킬 건강 보고서
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: generateHealthReport() — 스킬 라이브러리 전체 건강 상태. "개선 필요 스킬 N개", "은퇴 후보 N개", "최근 활발 스킬 N개". 주기적 보고.
- **상수**: 없음
- **의존**: 195

### 199. SkillLifecycleManager — NBT 직렬화
- **파일**: task/skill/SkillLifecycleNbtSerializer.java
- **작업**: NbtCompound serialize(SkillLifecycleManager manager) — 사용 빈도, 통계, 은퇴 목록 NBT 직렬화.
- **상수**: 없음
- **의존**: 197

### 200. SkillLifecycleManager — tick() 통합
- **파일**: task/skill/SkillLifecycleManager.java
- **작업**: tick() — 매 6000틱(5분)마다 decay 적용 → 자동 개선 체크 → 은퇴 체크 → 크기 관리. CompanionBrain에 연결.
- **상수**: `LIFECYCLE_TICK_INTERVAL = 6000`
- **의존**: 191-199
