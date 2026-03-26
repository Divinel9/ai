# V3 Quality Architecture Decision Log
> 작성자: Claude Opus 4.6 | 2026-03-26 | 기준: COMPANION_V3_QUALITY_ARCHITECTURE_MASTER_SPEC.md

## 판정 요약

| 패키지 | 판정 | 이유 | 대안 | 영향 파일 | acceptance |
|--------|------|------|------|-----------|------------|
| P0 Dynamic Capability Layer | **AGREE** | RecipeGraphBuilder/TagResolver/TranslationAliasBuilder 이미 존재. CapabilityCompiler + CapabilityGraph로 통합 필요. | — | DefaultSkillRegistry, RegistryLexicon, TaskPlanner, CraftSkill 외 전체 | mod item/recipe/tag 재컴파일 없이 인식, alias 붕괴 금지 |
| P1 Affordance & Feasibility | **AGREE** | 현재 플래너가 LLM 출력을 그대로 실행. feasibility 필터 없음. "당근 구해와"→달걀수집 문제의 근본 원인. | — | TaskPlanner, SkillExecutorV2, DefaultSkillRegistry | unrelated drift 감소, selection log 남김 |
| P2 Planner Split | **PARTIAL** | 4개 완전 분리는 과도. TaskPlanner를 PlannerFacade로 감싸되 내부를 IntentInterpreter+PlanGenerator+PlanVerifier+SpeechPlanner 메서드로 분리. 별도 클래스까지는 다음 단계. | TaskPlanner 내부 메서드 분리 + PlannerFacade 얇은 래퍼 | TaskPlanner.java, CompanionBrainV2 | action/speech/mixed 구분, 단계별 fixture 테스트 가능 |
| P3 SharedTruth 2.0 + Dialogue Grounding | **AGREE** | SharedTruth 현재 12필드. 16+ 필요. TruthChecker 이미 존재하지만 grounded generation 미흡. | — | SharedTruth, DialogueGeneratorV2, CompanionBrainV2, SkillExecutorV2 | speech-truth 일치, anchor 존재, hardcoded ack 감소 |
| P4 Memory Facade Refactor | **PARTIAL** | MemorySystem 4935줄을 한번에 리팩터링은 위험. MemoryFacade를 thin wrapper로 만들어 기존 MemorySystem 위에 올리고, 점진적으로 내부 스토어 분리. | MemoryFacade → MemorySystem 위임, 새 스토어는 필요할 때 분리 | MemorySystem, TaskPlanner, GotoSkill, 모든 메모리 소비자 | runtime이 MemoryFacade만 사용, promise/item/poi/failure 명시적 조회 |
| P5 Motion Engine Split | **PARTIAL** | 완전 새 엔진은 거대. GoalModel + RecoveryPlanner 추가하되, 기존 CompanionNavigation/PathfindingEngine 유지. LocalSteeringController는 CompanionNavigation tick 강화로 대체. | GoalModel + RecoveryPlanner 추가, 기존 nav 유지 | PathfindingEngine, CompanionNavigation, GotoSkill, FollowSkill, FleeSkill | false arrived 감소, door/water/ladder 안정, failure reason explicit |
| P6 Manipulation Engine | **AGREE** | 도구 선택/배치/파괴/receipt가 스킬마다 중복. 공통 엔진 필요. | — | mining/place/build/feed/store/take 계열 전부 | head placement 감소, receipt 검증, tool 선택 향상 |
| P7 Build Compiler | **PARTIAL** | 완전 DSL 컴파일러는 거대. BuildCompiler를 DesignIntent→LayoutGenerator→MaterialResolver→BuildSchedule 4단계로 최소 구현. StyleSpec/StructuralVerifier는 다음 단계. | 4단계 최소 컴파일러 | BuildStructureSkill, PlaceBlockSkill | world origin 건축 금지, 검증 후 실행, 재료 부족 시 대안 |
| P8 Evaluation Stack | **AGREE** | ReplayRunner, TruthChecker, FeelScore 이미 존재. QuickGate/SmokeGate 추가 필요. | — | diagnostic/, test/ | QuickGate로 대부분 판정, 점수 비교 가능 |
| P9 Player-like Social | **AGREE** (순서 준수) | P0~P8 이후에만. ProactiveSpeech/IdleBanter 이미 일부 존재. | — | LocalBehaviorTree, DialogueGeneratorV2 | grounded behavior 위에서만 social 강화 |
| P10 Learning Layer | **AGREE** (순서 준수) | LearningEngine/ConfidenceTracker 이미 활성화됨. failure atlas/route heatmap 추가. | — | MemorySystem, SkillExecutorV2 | 같은 실패 반복률 감소, correction 반영 |
| P11 Experimental VLA | **DISAGREE** | deterministic engine이 아직 불안정. 평가 스택도 초기. fallback path 보장 불가. | 다음 마일스톤에서 재검토 | — | — |

## PARTIAL 상세

### P2 Planner Split
4개 별도 클래스로 나누면 현재 TaskPlanner의 300+ 줄 프롬프트 빌딩, 상태 직렬화, LLM API 호출이 전부 클래스 경계를 넘어야 한다. 지금 단계에서는 TaskPlanner 내부를 명확한 메서드 단위로 분리하고, PlannerFacade를 얇은 진입점으로 두는 것이 안전하다. 완전 분리는 P0~P8 안정화 이후.

### P4 Memory Facade
MemorySystem 4935줄을 한번에 8개 스토어로 분해하면 회귀 위험이 높다. MemoryFacade를 MemorySystem 위에 얹어서 runtime 코드가 MemoryFacade만 호출하게 하고, 내부 스토어 분리는 점진적으로 진행한다.

### P5 Motion Engine
6개 서브컴포넌트 전부 새로 만들면 경로탐색이 완전히 깨질 수 있다. GoalModel(목적지 타입 분류)과 RecoveryPlanner(실패 복구)만 추가하고, SegmentPlanner/MacroRouteCache는 기존 PathfindingEngine 강화로 대체.

### P7 Build Compiler
완전 DSL 컴파일러(9개 컴포넌트)는 이 단계에서 과도. DesignIntent→LayoutGenerator→MaterialResolver→BuildSchedule 4단계 파이프라인으로 시작. StyleSpec/StructuralVerifier/RepairLoop은 다음 단계.
