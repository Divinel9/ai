# CODEX3 메가 지시서 V3 — 품질 완성 (001-300)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지. coordination/RULE_REGISTRY_LEXICON.md 참고.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출.
5. **float 금지 — double만 사용.** float 리터럴(1.0f) 절대 금지.
6. **toShortString() 호출 금지.** toString() 또는 직접 포맷팅 사용.
7. **Box.from() 호출 금지.** new Box() 생성자 사용.
8. **스텁 금지 — 모든 메서드에 실제 로직 구현.** "// TODO" 남기고 넘어가기 금지. 최소한 동작하는 기본 구현 필수.
9. 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation
10. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. 구체적 금지: ❌ contains("빨리") ❌ has(text, "그거") ❌ static final String[] = {"아니", "싫어"} ❌ map.put("옵시", "흑요석"). 모든 한국어 키워드는 반드시 RegistryLexicon에 등록하고 RegistryLexicon.matchesX(text) 형태로 호출하라. 새 빈 파일 생성 금지 — 기존 스텁 채우기와 배선에 집중.

---

## V3 핵심 원칙
- **새 파일 생성 금지.** 기존 파일의 스텁/빈 메서드를 실체화한다.
- **배선 우선.** 호출되지 않는 헬퍼를 컨트롤러에 연결한다.
- **성능 우선.** 매 틱 실행을 스태거링/쿨다운으로 분산한다.
- **안전 우선.** null 가드, try-catch, 범위 검증을 모든 공개 메서드에 추가한다.

---

## 메가 체크리스트
- [x] A-001 ~ A-040: 관찰 시스템 스텁 실체화
- [x] B-041 ~ B-100: 태스크 시스템 스텁 실체화
- [x] C-101 ~ C-140: 성능 최적화 — 디텍터 스태거링
- [x] D-141 ~ D-180: 품질 보증 강화
- [x] D-141 BuildValidationManager 검증 매니저 실체화
- [x] D-151 InteriorSpaceValidator 내부 공간 검증
- [x] D-152 InteriorPathValidator 내부 경로 검증
- [x] D-153 WindowValidator 창문 검증
- [x] D-154 WaterproofValidator 방수 검증
- [x] D-155 BuildAestheticScorer 미적 점수 산출
- [x] D-156 BuildCompletenessScorer 건축 완성도 점수
- [x] D-157 BuildCostCalculator 건축 비용 계산
- [x] D-158 BuildGradeSystem 건축 등급 시스템
- [x] D-159 BuildImprovementSuggester 건축 개선 제안
- [x] D-160 BuildStructuralSafety 건축 구조 안전성
- [x] D-161 BuildRepairTaskGenerator 건축 수리 태스크 생성
- [x] D-162 BuildValidationReport 검증 보고서 실체화
- [x] D-163 BuildValidationMetric 검증 메트릭 수집
- [x] D-164 ColorCoordinationChecker 색상 조합 검사
- [x] D-168 FloorCounter 층 수 카운터
- [x] D-171 AccessibilityChecker 접근성 검사
- [x] D-172 BuildComparator 건축 비교기
- [x] D-169 LightHeatmap 조명 히트맵
- [x] D-170 TerrainAnalyzer 지형 분석
- [x] D-173 BuildQualityValidatorV2 품질 검증기 V2
- [x] D-174 ContextResolver 문맥 해석기 실체화
- [x] D-175 ContextResolver 태스크 문맥 연동
- [x] D-176 ContextResolver 환경 문맥 연동
- [x] D-177 ContextResolver 대화 이력 기반 추론
- [x] D-178 ContextResolver 다의어 해소
- [x] D-179 ContextResolver 수량 표현 해석
- [x] D-180 ContextResolver LLM 폴백 연동
- [x] E-181 ~ E-220: 멀티플레이어 안전성
- [x] E-181 TaskSystemManager 플레이어별 큐 분리
- [x] E-182 TaskLockManager 동시 명령 충돌 감지
- [x] E-183 TaskHandler owner 검증 게이트
- [x] E-184 TaskNegotiator 공유 동료 모드 우선순위
- [x] E-185 TaskVersionTracker 서버 퍼시스턴스 스냅샷/복구
- [x] E-186 InitiativeConfidenceGate 플레이어별 자율 레벨 분리
- [x] E-187 TaskSystemManager 소유자 전환 시 상태 정리
- [x] E-188 ObservationConfig 관찰 데이터 플레이어 격리
- [x] E-189 AbstractSimpleTaskHandler 권한 레벨 시스템
- [x] E-190 TaskLockManager 월드 자원 잠금
- [x] E-191 AutoDailyRoutine owner 오프라인 안전 모드
- [x] E-192 TaskExecutionMonitor 명령 이력 로깅
- [x] E-193 TaskHandler owner 거리 제한 게이트
- [x] E-194 ContextResolver 플레이어별 대화 이력 분리
- [x] E-195 BuildTaskHandler 그리프 방지 파괴 제한
- [x] E-196 ObservationConfig 다른 플레이어 관찰 권한
- [x] E-197 CombatTaskHandler PvP 플레이어 타깃 차단
- [x] E-198 ObservationConfig 서버 동반자 수 제한
- [x] E-199 TaskNegotiator 동반자 간 통신 프로토콜
- [x] E-200 TaskLockManager 엔티티 claim 충돌 해결
- [x] E-201 PlanVersionController 세션 복구 포인트
- [x] E-202 ExploreTaskHandler 멀티 차원 추적
- [x] E-203 ObservationPrioritizer 관찰 데이터 브로드캐스트 범위
- [x] E-204 MultiTaskScheduler 공유 모드 공정성
- [x] E-205 AutoPlayerSeeker 방치 방지 owner 복귀
- [x] E-206 ObservationConfig 서버 설정 동기화
- [x] E-207 DynamicScanRadius 플레이어 근접도 상세도 조절
- [x] E-208 AutoBedSeeker 세이프 스폰 포인트 관리
- [x] E-209 AutoDiscoveryReporter 접속 인사 및 오프라인 요약
- [x] E-210 ExecutionMonitor 빈번한 명령 스로틀링
- [x] E-211 TaskNegotiator 태스크 위임 시스템
- [x] E-212 AutoSignPlacer 동반자 이름 충돌 방지
- [x] E-213 ParallelTaskExecutor 팀 태스크 지원
- [x] E-214 TaskCompletionCallback 플레이어 피드백 수집
- [x] E-215 ObservationFilter 관찰 데이터 프라이버시
- [x] E-216 AbstractSimpleTaskHandler 소유권 이전 프로토콜
- [x] E-217 ExecutionMonitor 서버 리소스 자동 스로틀
- [x] E-218 CompanionStatusReport 상태 브로드캐스트 범위/페이로드
- [x] E-219 ContextResolver 기본 다국어 언어 감지
- [x] E-220 TaskTimeoutManager 세션 타임아웃 관리
- [x] F-221 ~ F-260: 에러 핸들링 & 안정성
- [x] F-221 NetherHazardDetector 위험 감지 try-catch 래퍼
- [x] F-222 FullScanController 스캐너 try-catch 래퍼
- [x] F-223 HostileClusterDetector 위협 분석 try-catch 래퍼
- [x] F-224 AbstractSimpleTaskHandler 태스크 핸들러 try-catch 래퍼
- [x] F-225 TaskSchedulerV2 태스크 스케줄러 try-catch 래퍼
- [x] F-226 NbtLearningSerializer JSON/NBT 파싱 안전성 강화
- [x] F-227 ObservationPrioritizer 관찰 null 가드
- [x] F-228 TaskSystemManager 태스크 null 가드
- [x] F-229 LearningEngine 학습 데이터 null 가드
- [x] F-230 TaskStatus enum 파싱 안전성
- [x] F-231 CrossSessionPersistence NBT 키 존재 확인
- [x] F-232 FullScanController 관찰 서브시스템 실패 격리
- [x] F-233 TaskHandlerRegistry/TaskSystemManager 태스크 핸들러 실패 격리
- [x] F-234 LearningSystemManager 학습 서브시스템 실패 격리
- [x] F-235 ObservationConfig 메모리 압박 graceful degradation
- [x] F-236 ObservationFatigue TPS 보호
- [x] F-237 TaskHealthChecker 비정상 상태 자동 복구
- [x] F-238 AutoPlayerSeeker 위치 이상 감지 및 owner 복귀 앵커
- [x] F-239 ContextResolver 채팅 길이 제한 및 제어문자 필터
- [x] F-240 AbstractSimpleTaskHandler 도구 파라미터 범위 검증
- [x] F-241 ContextResolver 프롬프트 인젝션 방지
- [x] F-242 TaskHealthChecker 반복 실패 루프 차단
- [x] F-243 AutoRoadFollower 이동 루프 감지 및 재경로
- [x] F-244 ObservationFilter 관찰 캐시 정리
- [x] F-245 TaskResultCache 태스크 결과 캐시 정리
- [x] F-246 LearningDataCompactor 학습 데이터 정리
- [x] F-247 LearningBasedDecider 안전한 형변환 유틸리티
- [x] F-248 ObservationPrioritizer 관찰 데이터 동시성 안전
- [x] F-249 TaskSchedulerV2 태스크 큐 동시성 안전 접근
- [x] F-250 LearningEngine 학습 데이터 동시성 안전
- [x] F-251 ObservationReportHandler 에러 로깅 표준화
- [x] F-252 TaskExecutionMonitor 에러 카운터 및 통계
- [x] F-253 TaskHealthChecker 자가 진단 시스템
- [x] F-254 EnvironmentTaskGenerator 관찰→태스크 예외 연쇄 방지
- [x] F-255 LearningSystemIntegrator 태스크→학습 예외 연쇄 방지
- [x] F-256 MultiTaskScheduler 안전한 컬렉션 순회
- [x] F-257 LearningDataExporter 리소스 정리 보장
- [x] F-258 BuildValidationManager 빌드 검증 에러 핸들링
- [x] F-259 CrossSessionPersistence 네트워크/IO 타임아웃 보호
- [x] G-261 ~ G-300: 학습 엔진 완성
- [x] G-261 LearningEngine 핵심 학습 루프 실체화
- [x] G-262 ActionSequenceLearner 행동 시퀀스 학습
- [x] G-263 FailurePatternAnalyzer 실패 패턴 분석
- [x] G-264 SuccessPatternExtractor 성공 패턴 추출
- [x] G-265 PatternGeneralizer 패턴 일반화
- [x] G-266 ForgettingCurveSimulator 망각 곡선 시뮬레이터
- [x] G-267 CompetencySelfAssessor 역량 자기 평가
- [x] G-268 SkillLevelTracker 스킬 레벨 추적
- [x] G-269 SkillRegressionDetector 스킬 퇴행 감지
- [x] G-270 SkillConfidenceCalculator 스킬 신뢰도 계산
- [x] G-271 CombatStyleLearner 전투 스타일 학습
- [x] G-272 MiningEfficiencyLearner 채굴 효율 학습
- [x] G-273 BuildEfficiencyLearner 건축 효율 학습
- [x] G-274 FarmEfficiencyLearner 농업 효율 학습
- [x] G-275 GatheringEfficiencyLearner 수집 효율 학습
- [x] G-276 TradeEfficiencyLearner 거래 효율 학습
- [x] G-277 BiomeStrategyLearner 바이옴 전략 학습
- [x] G-278 WeatherBehaviorLearner 날씨 행동 학습
- [x] G-279 EnvironmentalLearningTracker 환경 학습 추적
- [x] G-280 CrossSessionPersistence 크로스세션 학습 지속
- [x] G-281 LearningRateAdapter 학습률 적응 조정
- [x] G-282 RewardReinforcer 보상 강화 학습
- [x] G-283 PositiveFeedbackDetector 긍정 피드백 감지
- [x] G-284 NegativeFeedbackDetector 부정 피드백 감지
- [x] G-285 InstructionLearner 명령 학습
- [x] G-286 ObservationalLearner 관찰 학습
- [x] G-287 PlayerPatternTracker 플레이어 패턴 추적
- [x] G-288 KnowledgeTransferEngine 지식 전이 엔진
- [x] G-289 TrialAndErrorLearner 시행착오 학습
- [x] G-290 DailyLearningSummaryV2 일일 학습 요약 V2
- [x] G-291 WeeklyLearningReport 주간 학습 리포트
- [x] G-292 LearningMilestoneNotifier 학습 마일스톤 알림
- [x] G-293 PlateauDetector 학습 정체기 감지
- [x] G-294 AdaptiveDifficultyTuner 적응형 난이도 조정
- [x] G-295 LearningContextProvider 학습 문맥 제공
- [x] G-296 LearningHealthChecker 학습 시스템 건강 검사
- [x] G-297 LearningDataCompressorV2 학습 데이터 압축 V2
- [x] G-298 LearningPriorityAdjuster 학습 우선순위 조정
- [x] G-299 LearningResetController 학습 리셋 컨트롤러
- [x] G-300 LearningSystemIntegrator 학습 시스템 통합자

> 진행 메모 (2026-03-19): `A-001~A-040` 실체화 완료, `B-041~B-100` handler/runtime/planning/auto surface 반영 완료, `C-101~C-140` 디텍터 스태거링/캐시/피로도 계약 반영 완료. 이후 hardening 패스로 `WeatherForecast`, `FloodRiskAssessor`, `LightningStrikeRisk`, `SafeZoneDetector`, `SafeZoneIdentifier`, `EnvironmentRiskMap`, `DangerCorridorMapper`, `HostileClusterDetector`, `AutoShelterSeeker`의 실제 월드 스캔/점수화/캐시 사용을 강화했고, `D-141/D-151~170/D-171~180`의 build validation/context surface도 실제 점수/보고서/문맥/폴백 경로로 연결함. 이어서 `E-181~220` 범위는 플레이어별 queue, 명령 충돌/협상, owner 검증, 관찰 격리, 권한 레벨, world lock, owner 오프라인 safe mode, command log, owner leash gate, player별 dialogue history, build grief guard, observe-other 권한, PvP player target 차단, server companion cap, companion broadcast/delegation, entity claim, recovery point, dimension follow, observation broadcast range, fairness scheduling, owner seek/spawn return/login summary/spam throttle, server config sync, distance-based detail scaling, unique naming, team task roles, feedback, privacy filter, ownership transfer consent, runtime auto throttle, status broadcast payload/range, language detection, session timeout surface까지 실체화함. 현재 `F-221/222/223/224/225/226/227/228/229/230/231/232/233/234/235/236/237/238/239/240/241/242/243/244/245/246/247/248/249/250/251/252/253/254/255/256/257/258/259`는 관찰·핸들러·학습 실패 격리, 입력 위생, owner 복귀, 반복 루프 차단, 손상된 NBT 내성, 학습 패턴 compact/중복 병합, raw candidate safe-cast, 성능 저하 graceful degradation, 동시성 보호, 표준 로그/에러 대시보드, build validator fail-open, 관찰→태스크/태스크→학습 경계 보호 surface로 실체화 완료. 이어서 `G-261/262/263/264/265/266/267/268/269/270`은 action outcome 기반 learning tick, sequence recommendation, failure root-cause surface, success pattern extraction/generalization, forgetting decay, competency self-assessment, xp/level/history tracking, regression detection, skill confidence cache를 같은 learning core loop로 묶어 실체화 완료. 추가로 `G-271/272/273/274/275/276/277/278/279/280`은 combat/mining/build/farm/gather/trade/biome/weather/environment/cross-session learner를 실제 점수/추천/호환 persistence surface로 연결해 core loop 결과가 도메인 행동 추천으로 이어지도록 실체화 완료. 이어서 `G-281/282/283/284/285/286/287/288/289/290`은 adaptive learning rate, reward/feedback bias, routine instruction learning, observational imitation confidence, player transition pattern map, skill transfer scoring, trial-vs-exploitation chooser, engine-backed daily summary surface로 실체화 완료. 마지막으로 `G-291/292/293/294/295/296/297/298/299/300`은 weekly report, milestone, plateau, adaptive difficulty, structured learning context, health/corruption check, compression, request-driven priority, backup-confirmed reset, subsystem integrator tick/sync surface까지 연결하여 학습 엔진 완성 범위를 닫음. 후속 품질 사이클에서는 `LearningSystemManager`, `LearningContextProvider`, `LearningVisualizationData`, `WeeklyLearningReport`를 다시 묶어 report/context/visualization/recovery surface가 동일한 엔진 상태를 보도록 재배선했고, degraded recovery가 실제 시간 경과로 풀리도록 보강함. 이어서 전투 후속 사이클에서는 `CombatStatsTracker`, `ThreatPressureAnalyzer`, `TargetPrioritizer`, `CombatAIIntegrator`, `CombatController`를 pressure/readiness/matchup context 하나로 재배선해 target selection, strategy state, retreat gate, defense action이 같은 전투 surface를 보도록 보강함. 추가로 관찰 후속 사이클에서는 `ThreatPredictor`, `MobSpawnDensityTracker`, `HostilePatrolAnalyzer`, `RaidWarningSystem`, `ChunkDangerRater`, `ObservationReportHandler`를 하나의 threat severity forecast surface로 재배선해 raid/patrol/density/chunk danger가 실제 forecast report까지 이어지도록 보강했고, 이어서 `WardenProximityAlert`, `SpawnerTracker`, `PhantomSpawnRiskCalculator`, `EnvironmentRiskMap`까지 같은 forecast context에 편입해 워든/스포너/팬텀/지형 누적 위험이 direct danger surface와 shared forecast 둘 다에 반영되도록 묶음. 이후 special threat helper emit 단계 자체에 retreat target/path quality를 넣고, `ObservationReportHandler`가 그 mitigation-aware helper status를 직접 사용하도록 재배선해 경고와 대피 힌트가 같은 surface를 보도록 연결함. 추가 보강으로 `SafeZoneDetector`의 고정 safe-zone score와 `SafePathFinder`의 얕은 detour 선택을 실제 local risk-aware 계산으로 교체해 mitigation-aware warning surface 아래 helper 품질까지 맞춰 올렸고, 이어서 `SafeZoneIdentifier`의 zone classification과 `DangerCorridorMapper`의 corridor state를 mitigation plan에 같이 태워 retreat 경고가 position/path만이 아니라 zone/corridor metadata까지 같은 surface로 공유하도록 연결함. 이후 retreat zone count와 best zone safety score까지 mitigation context suffix에 포함시켜 special-threat status 하나로 retreat coverage와 quality를 같이 읽을 수 있게 보강했고, 이번 사이클에서는 그 mitigation context를 일반 위험 지형 관찰에도 재사용해 `movement_hazard` surface를 observation runtime에 직접 연결함.

---

## A. 관찰 시스템 스텁 실체화 (001-040)

### 001. WeatherForecast 실제 예보 로직
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/WeatherForecast.java
- **작업**: ServerWorld.isRaining()/isThundering()를 읽어 현재 날씨 상태 반환. 날씨 전환 시각을 getLevelProperties()에서 읽어 남은 틱 수를 예보 데이터로 변환
- **상수**: FORECAST_UPDATE_INTERVAL_TICKS = 200 (double 아님, int), THUNDER_TRANSITION_TICKS = 100
- **의존**: 없음

### 002. NetherHazardDetector 네더 위험 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/NetherHazardDetector.java
- **작업**: 반경 내 용암 호수(Blocks.LAVA), 가스트 존재, 소울샌드 밸리 바이옴, 바닥 없는 절벽(아래 10블록 내 고체 없음)을 감지하여 위험도 점수(0.0~1.0 double) 반환
- **상수**: SCAN_RADIUS = 16.0, LAVA_DANGER_WEIGHT = 0.4, GHAST_DANGER_WEIGHT = 0.3, CLIFF_DANGER_WEIGHT = 0.3
- **의존**: 없음

### 003. SafeZoneDetector 안전 구역 식별
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/SafeZoneDetector.java
- **작업**: 반경 내에서 밝기 7 이상, 적대적 몹 없음, 지붕 있음(위에 고체 블록)인 3x3 영역을 찾아 BlockPos 리스트로 반환. 가장 가까운 것부터 정렬
- **상수**: SAFE_ZONE_SCAN_RADIUS = 32.0, MIN_LIGHT_LEVEL = 7, MIN_SAFE_AREA_SIZE = 9
- **의존**: 없음

### 004. SafeZoneIdentifier 안전 구역 분류
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/SafeZoneIdentifier.java
- **작업**: SafeZoneDetector가 찾은 구역을 실내/야외/지하/수중으로 분류. 각 구역에 안전 점수(조명+벽+지붕+적대몹거리 가중 합산) 부여
- **상수**: INDOOR_SCORE_BONUS = 0.3, UNDERGROUND_PENALTY = 0.1, WATER_PENALTY = 0.2
- **의존**: SafeZoneDetector

### 005. HostileClusterDetector 적대 몹 군집 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/HostileClusterDetector.java
- **작업**: 반경 내 HostileEntity를 수집, 서로 8블록 이내 그룹을 클러스터로 묶음. 클러스터별 위협도(몹 수 * 평균 체력 / 거리) 계산
- **상수**: CLUSTER_RADIUS = 8.0, THREAT_DISTANCE_DIVISOR = 10.0, MAX_CLUSTERS = 5
- **의존**: 없음

### 006. FloodRiskAssessor 홍수 위험 평가
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/FloodRiskAssessor.java
- **작업**: 현재 위치 주변 수원 블록 수, 지형 경사도, 비 여부를 종합하여 홍수 위험도(0.0~1.0) 반환. 강 바이옴 보정
- **상수**: WATER_SOURCE_WEIGHT = 0.02, RAIN_MULTIPLIER = 1.5, RIVER_BIOME_BONUS = 0.3
- **의존**: WeatherForecast

### 007. TrapDetector 함정 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/TrapDetector.java
- **작업**: 반경 내 압력판+TNT 조합, 트리거와이어+디스펜서 조합, 피스톤+용암 조합을 패턴 매칭으로 감지. 감지된 함정 위치 리스트 반환
- **상수**: TRAP_SCAN_RADIUS = 12.0, TNT_PRESSURE_PLATE_RANGE = 3, TRIPWIRE_DISPENSER_RANGE = 5
- **의존**: 없음

### 008. FireSpreadMonitor 화재 확산 모니터
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/FireSpreadMonitor.java
- **작업**: 반경 내 불 블록(Blocks.FIRE, Blocks.SOUL_FIRE) 수를 추적. 이전 틱 대비 증가율을 계산하여 확산 경보(증가율 > 임계값) 발동
- **상수**: FIRE_SCAN_RADIUS = 24.0, SPREAD_RATE_THRESHOLD = 0.15, CRITICAL_FIRE_COUNT = 10
- **의존**: 없음

### 009. WeatherRiskAssessor 날씨 위험 평가
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/WeatherRiskAssessor.java
- **작업**: 천둥 시 낙뢰 위험(하늘 노출+가장 높은 블록), 비 시 슬립 위험, 폭풍 시 시야 제한을 종합하여 날씨 위험도 반환
- **상수**: LIGHTNING_RISK_THRESHOLD = 0.7, RAIN_SLIP_FACTOR = 0.1, STORM_VISIBILITY_PENALTY = 0.4
- **의존**: WeatherForecast

### 010. ExplosionDamageAssessor 폭발 피해 평가
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/ExplosionDamageAssessor.java
- **작업**: 크리퍼/TNT/가스트 파이어볼 위치에서 거리별 예상 피해량 계산. 차폐 블록(폭발 저항) 고려한 실제 피해 추정
- **상수**: CREEPER_POWER = 3.0, TNT_POWER = 4.0, GHAST_POWER = 1.0, DAMAGE_DECAY_FACTOR = 0.5
- **의존**: 없음

### 011. SafePathFinder 안전 경로 탐색
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/SafePathFinder.java
- **작업**: 출발지→목적지 경로에서 EnvironmentRiskMap의 위험도 맵을 참조하여 위험 구역을 우회하는 경로 반환. A* 변형으로 위험 비용 가중
- **상수**: RISK_COST_MULTIPLIER = 5.0, MAX_DETOUR_RATIO = 2.0, PATH_SAMPLE_INTERVAL = 3
- **의존**: EnvironmentRiskMap

### 012. FallingBlockRiskDetector 낙하 블록 위험 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/FallingBlockRiskDetector.java
- **작업**: 머리 위 모래/자갈(Blocks.SAND, Blocks.GRAVEL) 블록 감지. 지지 블록 제거 시 낙하 가능한 블록 수 계산
- **상수**: OVERHEAD_SCAN_HEIGHT = 10, CRITICAL_FALLING_BLOCKS = 3, SCAN_HORIZONTAL_RADIUS = 4.0
- **의존**: 없음

### 013. EnvironmentRiskMap 환경 위험 맵 구축
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/EnvironmentRiskMap.java
- **작업**: 청크 단위로 각 위치의 종합 위험도를 Map<BlockPos, Double>로 유지. 용암/절벽/몹/함정 등 모든 위험 소스를 합산. 주기적 갱신(200틱)
- **상수**: RISK_MAP_UPDATE_INTERVAL = 200, MAX_RISK_ENTRIES = 1024, RISK_DECAY_PER_UPDATE = 0.05
- **의존**: NetherHazardDetector, TrapDetector, HostileClusterDetector

### 014. FireDetector 화재 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/FireDetector.java
- **작업**: 반경 내 불/용암 근접 가연 블록(나무, 양모 등) 감지. 화재 위험 블록 리스트와 위험도 점수 반환
- **상수**: FIRE_DETECT_RADIUS = 16.0, FLAMMABLE_PROXIMITY_THRESHOLD = 2.0, HIGH_RISK_SCORE = 0.8
- **의존**: 없음

### 015. FluidFlowTracker 유체 흐름 추적
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/FluidFlowTracker.java
- **작업**: 물/용암 흐름 방향 추적. 동반자 방향으로 흐르는 유체 감지 시 경보. 흐름 속도(유체 레벨 차이)와 방향 벡터 반환
- **상수**: FLUID_SCAN_RADIUS = 10.0, LAVA_DANGER_MULTIPLIER = 3.0, FLOW_ALERT_DISTANCE = 5.0
- **의존**: 없음

### 016. ExplosionDetector 폭발 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/ExplosionDetector.java
- **작업**: 활성 TNT 엔티티, 충전된 크리퍼, 화염구 엔티티를 실시간 추적. 폭발 예상 시각과 위치, 예상 반경 반환
- **상수**: TNT_FUSE_TICKS = 80, CREEPER_IGNITION_RANGE = 3.0, FIREBALL_SPEED_ESTIMATE = 1.0
- **의존**: 없음

### 017. LightningStrikeRisk 낙뢰 위험 평가
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/LightningStrikeRisk.java
- **작업**: 천둥 중 동반자의 하늘 노출 여부, 주변 피뢰침 유무, 가장 높은 블록 위치를 기반으로 낙뢰 피격 확률 계산
- **상수**: EXPOSED_RISK_BASE = 0.01, LIGHTNING_ROD_SAFE_RADIUS = 16.0, HEIGHT_RISK_BONUS = 0.005
- **의존**: WeatherForecast

### 018. DangerCorridorMapper 위험 통로 매퍼
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/DangerCorridorMapper.java
- **작업**: 좁은 통로(폭 1~2블록)에 위험 요소(용암, 몹, 함정)가 있는 구간을 식별. 우회 경로 존재 여부 판단
- **상수**: CORRIDOR_MAX_WIDTH = 2, CORRIDOR_MIN_LENGTH = 5, DANGER_CORRIDOR_SCAN_DEPTH = 20.0
- **의존**: EnvironmentRiskMap

### 019. RaidWarningSystem 습격 경보 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/RaidWarningSystem.java
- **작업**: 서버월드의 Raid 객체 존재 여부 확인. Bad Omen 효과 보유 플레이어가 마을 경계 진입 시 사전 경보. 습격 웨이브 번호와 남은 적 수 추적
- **상수**: VILLAGE_BOUNDARY_CHECK_RADIUS = 64.0, RAID_ALERT_ADVANCE_TICKS = 100, MAX_TRACKED_RAIDS = 3
- **의존**: 없음

### 020. ChunkDangerRater 청크 위험도 평가
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/ChunkDangerRater.java
- **작업**: 청크별 적대 몹 밀도, 조명 부족 영역 비율, 스포너 유무를 종합하여 0.0~1.0 위험도 부여. 결과를 Map<ChunkPos, Double>로 캐시
- **상수**: MOB_DENSITY_WEIGHT = 0.4, DARK_AREA_WEIGHT = 0.3, SPAWNER_WEIGHT = 0.3, CACHE_TTL_TICKS = 400
- **의존**: 없음

### 021. HostilePatrolAnalyzer 적대 몹 순찰 분석
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/HostilePatrolAnalyzer.java
- **작업**: 동일 몹의 위치를 여러 틱에 걸쳐 기록하여 이동 패턴(순찰 경로) 추론. 순찰 경로와 동반자 경로의 교차점 계산
- **상수**: TRACKING_HISTORY_SIZE = 50, PATROL_DETECTION_THRESHOLD = 5, INTERCEPT_LOOKAHEAD_TICKS = 40
- **의존**: 없음

### 022. SpawnerTracker 스포너 추적기
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/SpawnerTracker.java
- **작업**: 발견된 스포너 블록(Blocks.SPAWNER)의 위치, 스폰 엔티티 타입, 활성 상태를 기록. 반경 내 스포너 목록과 비활성화(횃불 배치) 상태 추적
- **상수**: SPAWNER_DETECT_RADIUS = 16.0, SPAWNER_ACTIVE_RANGE = 16.0, MAX_TRACKED_SPAWNERS = 20
- **의존**: 없음

### 023. ThreatPredictor 위협 예측기
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/ThreatPredictor.java
- **작업**: 현재 위협 데이터(몹 위치, 이동 방향, 속도)를 기반으로 5초 후 위협 상황 예측. 접근 중인 적의 도달 시간 추정
- **상수**: PREDICTION_HORIZON_TICKS = 100, APPROACH_ANGLE_THRESHOLD = 45.0, HIGH_THREAT_ARRIVAL_TICKS = 40
- **의존**: HostileClusterDetector

### 024. WardenProximityAlert 워든 근접 경보
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/WardenProximityAlert.java
- **작업**: WardenEntity 존재 감지 시 거리 기반 경보 레벨(원거리/중거리/근접/위험) 반환. 소음 레벨과 sculk sensor 위치도 추적
- **상수**: WARDEN_FAR_RANGE = 48.0, WARDEN_MID_RANGE = 24.0, WARDEN_CLOSE_RANGE = 12.0, WARDEN_CRITICAL_RANGE = 6.0
- **의존**: 없음

### 025. MobSpawnDensityTracker 몹 스폰 밀도 추적
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/MobSpawnDensityTracker.java
- **작업**: 시간대별/바이옴별 적대 몹 스폰 빈도를 기록. 통계적으로 위험한 시간대(밤 시작 직후 등)와 위험 바이옴 식별
- **상수**: SAMPLE_INTERVAL_TICKS = 100, HISTORY_SIZE = 200, HIGH_DENSITY_THRESHOLD = 0.8
- **의존**: 없음

### 026. CombatThreatScorer 전투 위협 점수 산출
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/CombatThreatScorer.java
- **작업**: 적 몹의 공격력, 체력, 수, 거리, 상태효과를 종합하여 전투 난이도 점수(0.0~1.0) 산출. 동반자의 장비/체력 대비 승률 추정
- **상수**: ATTACK_WEIGHT = 0.3, HEALTH_WEIGHT = 0.2, COUNT_WEIGHT = 0.3, DISTANCE_WEIGHT = 0.2
- **의존**: HostileClusterDetector

### 027. PhantomSpawnRiskCalculator 팬텀 스폰 위험 계산
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/PhantomSpawnRiskCalculator.java
- **작업**: 플레이어의 마지막 수면 이후 경과 시간(insomnia 틱)을 추적하여 팬텀 스폰 확률 계산. 3일(72000틱) 이상 시 높은 위험 경보
- **상수**: INSOMNIA_START_TICKS = 72000, SPAWN_CHANCE_BASE = 0.01, MAX_SPAWN_CHANCE = 0.5
- **의존**: 없음

### 028. SkyExposureCalculator 하늘 노출도 계산
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/SkyExposureCalculator.java
- **작업**: 동반자 위치에서 상방향으로 고체 블록까지의 거리 측정. 주변 5x5 영역의 하늘 노출 비율 계산
- **상수**: SKY_CHECK_HEIGHT = 64, EXPOSURE_SAMPLE_SIZE = 25, FULLY_EXPOSED_THRESHOLD = 0.8
- **의존**: 없음

### 029. NightfallCountdown 일몰 카운트다운
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/NightfallCountdown.java
- **작업**: ServerWorld.getTimeOfDay()로 현재 시각 읽어 일몰(13000틱)까지 남은 틱 계산. 일출/일몰/밤 시간대 정보 제공
- **상수**: NIGHTFALL_TICK = 13000.0, DAWN_TICK = 23000.0, DAY_LENGTH = 24000.0
- **의존**: 없음

### 030. StructureEntranceDetector 구조물 입구 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/StructureEntranceDetector.java
- **작업**: 반경 내 구조물(마을, 사원, 요새 등)의 입구(공기 블록이 벽으로 둘러싸인 개구부) 위치 감지
- **상수**: ENTRANCE_SCAN_RADIUS = 32.0, MIN_OPENING_SIZE = 2, MAX_ENTRANCES_PER_STRUCTURE = 4
- **의존**: StructureDetector

### 031. BaseSecurityScanner 기지 보안 스캐너
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/BaseSecurityScanner.java
- **작업**: 기지 내 조명 부족 지점, 개방된 문/울타리 문, 벽 구멍(1블록 이상 개구부)을 스캔하여 보안 취약점 리스트 반환
- **상수**: BASE_SCAN_RADIUS = 48.0, MIN_LIGHT_FOR_SECURITY = 8, MAX_VULNERABILITIES = 20
- **의존**: 없음

### 032. BiomeBoundaryDetector 바이옴 경계 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/BiomeBoundaryDetector.java
- **작업**: 동반자 위치에서 8방향으로 바이옴을 샘플링하여 다른 바이옴과의 경계 방향과 거리 계산
- **상수**: SAMPLE_DISTANCE = 16.0, SAMPLE_DIRECTIONS = 8, BOUNDARY_DETECTION_STEP = 4.0
- **의존**: 없음

### 033. BossMobDetector 보스 몹 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/BossMobDetector.java
- **작업**: EnderDragonEntity, WitherEntity, ElderGuardianEntity, WardenEntity를 월드에서 검색. 거리, 체력, 상태(전투 중 여부) 정보 반환
- **상수**: BOSS_DETECT_RADIUS = 128.0, COMBAT_CHECK_INTERVAL = 20, MAX_TRACKED_BOSSES = 3
- **의존**: 없음

### 034. CaveMapper 동굴 매퍼
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/CaveMapper.java
- **작업**: 지하 공기 블록을 플러드필로 탐색하여 동굴 범위 매핑. 분기점, 넓은 공간, 좁은 통로를 구분. 탐사율(방문/전체) 추적
- **상수**: CAVE_SCAN_RADIUS = 32.0, MAX_FLOOD_FILL_BLOCKS = 2048, NARROW_PASSAGE_WIDTH = 2
- **의존**: 없음

### 035. OreDetector 광석 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/OreDetector.java
- **작업**: 노출된(인접 공기 블록 있는) 광석 블록을 감지. 광석 종류별 우선순위(다이아>에메랄드>금>철>석탄) 정렬 반환
- **상수**: ORE_SCAN_RADIUS = 8.0, DIAMOND_PRIORITY = 1.0, EMERALD_PRIORITY = 0.9, GOLD_PRIORITY = 0.7, IRON_PRIORITY = 0.5
- **의존**: 없음

### 036. VillagerActivityMonitor 주민 활동 모니터
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/VillagerActivityMonitor.java
- **작업**: 반경 내 VillagerEntity의 직업, 거래 가능 여부, 작업대 연결 상태, 수면 상태를 추적. 거래 가능한 주민 리스트 반환
- **상수**: VILLAGER_SCAN_RADIUS = 48.0, TRADE_REFRESH_INTERVAL = 200, MAX_TRACKED_VILLAGERS = 30
- **의존**: 없음

### 037. RedstoneActivityMonitor 레드스톤 활동 감시
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/RedstoneActivityMonitor.java
- **작업**: 반경 내 활성 레드스톤 신호(파워 > 0) 블록을 추적. 피스톤 동작, 디스펜서 발사, 문 개폐 등 레드스톤 이벤트 감지
- **상수**: REDSTONE_SCAN_RADIUS = 16.0, SIGNAL_CHANGE_COOLDOWN = 10, MAX_TRACKED_SIGNALS = 50
- **의존**: 없음

### 038. EndermanGazeDetector 엔더맨 시선 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/EndermanGazeDetector.java
- **작업**: 반경 내 EndermanEntity를 찾아 동반자가 시선을 마주치고 있는지 판정. 시선 방향 벡터와 엔더맨 눈 위치의 각도 차이로 계산
- **상수**: ENDERMAN_DETECT_RADIUS = 32.0, GAZE_ANGLE_THRESHOLD = 15.0, ANGER_WARNING_TICKS = 20
- **의존**: 없음

### 039. ObservationPrioritizer 관찰 우선순위 지정
- **파일**: src/main/java/dev/aicompanion/mod/observation/priority/ObservationPrioritizer.java
- **작업**: 모든 디텍터의 결과를 위험도/긴급도/관련성으로 정렬. 상위 N개만 CompanionBrain에 전달하여 정보 과부하 방지
- **상수**: MAX_PRIORITY_ITEMS = 10, DANGER_PRIORITY_BOOST = 2.0, STALENESS_DECAY = 0.05
- **의존**: 모든 디텍터/스캐너

### 040. ObservationFilter 관찰 필터
- **파일**: src/main/java/dev/aicompanion/mod/observation/filter/ObservationFilter.java
- **작업**: 중복 관찰(같은 위치, 같은 유형, 최근 N틱 이내 보고) 필터링. 변화가 없는 관찰 억제. 필터 통과한 관찰만 보고
- **상수**: DUPLICATE_SUPPRESS_TICKS = 100, CHANGE_THRESHOLD = 0.1, MAX_FILTER_CACHE_SIZE = 200
- **의존**: 없음

---

## B. 태스크 시스템 스텁 실체화 (041-100)

### 041. BuildTaskHandler 건축 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/BuildTaskHandler.java
- **작업**: execute()에서 BuildSystem의 적절한 빌더 선택, 자원 확인, 건축 시작/진행/완료 로직 구현. canHandle()로 건축 관련 태스크 판별
- **상수**: BUILD_TIMEOUT_TICKS = 6000, RESOURCE_CHECK_INTERVAL = 100, MAX_BUILD_RETRIES = 3
- **의존**: build 패키지

### 042. CombatTaskHandler 전투 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/CombatTaskHandler.java
- **작업**: execute()에서 타겟 선정, 전투 전략 선택, 무기 장착, 교전/후퇴 로직 구현. 체력 임계값 이하 시 자동 후퇴
- **상수**: RETREAT_HEALTH_THRESHOLD = 6.0, ENGAGEMENT_RANGE = 16.0, COMBAT_TIMEOUT_TICKS = 2400
- **의존**: combat 패키지

### 043. CraftTaskHandler 제작 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/CraftTaskHandler.java
- **작업**: execute()에서 레시피 조회, 재료 확인, 작업대/인벤토리 제작 실행 로직 구현. 누락 재료 시 수집 서브태스크 생성
- **상수**: CRAFT_TIMEOUT_TICKS = 1200, MAX_RECIPE_SEARCH_DEPTH = 3, MISSING_MATERIAL_RETRY_TICKS = 200
- **의존**: 없음

### 044. DefendTaskHandler 방어 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/DefendTaskHandler.java
- **작업**: execute()에서 방어 대상(플레이어/구조물) 주변 순찰, 적 감지 시 교전, 방벽 건설 로직 구현
- **상수**: DEFEND_RADIUS = 16.0, PATROL_INTERVAL_TICKS = 60, BARRIER_BUILD_THRESHOLD = 3
- **의존**: combat 패키지, observation 패키지

### 045. ExploreTaskHandler 탐험 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/ExploreTaskHandler.java
- **작업**: execute()에서 미탐사 방향 선택, 웨이포인트 생성, POI 기록, 위험 시 후퇴 로직 구현
- **상수**: EXPLORE_CHUNK_RADIUS = 5, WAYPOINT_INTERVAL_BLOCKS = 32.0, DANGER_RETREAT_THRESHOLD = 0.7
- **의존**: observation 패키지, memory 패키지

### 046. FarmTaskHandler 농업 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/FarmTaskHandler.java
- **작업**: execute()에서 밭 위치 탐색, 작물 심기/수확/관개 로직 구현. FarmingTaskController와 연동
- **상수**: FARM_SCAN_RADIUS = 32.0, HARVEST_MATURITY_THRESHOLD = 7, REPLANT_DELAY_TICKS = 5
- **의존**: gather/Farming* 패키지

### 047. GatherTaskHandler 수집 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/GatherTaskHandler.java
- **작업**: execute()에서 타겟 아이템/블록 탐색, 이동, 수집, 인벤토리 저장 로직 구현. 인벤토리 풀 시 보관함 이동
- **상수**: GATHER_SCAN_RADIUS = 48.0, INVENTORY_FULL_THRESHOLD = 0.9, DEPOSIT_SEARCH_RADIUS = 32.0
- **의존**: 없음

### 048. MiningTaskHandler 채굴 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/MiningTaskHandler.java
- **작업**: execute()에서 광맥 탐색, 적절한 도구 선택, 안전 확인(용암/낙하), 채굴 실행 로직 구현
- **상수**: MINE_DEPTH_LIMIT = -59.0, TOOL_DURABILITY_THRESHOLD = 10, LAVA_CHECK_RADIUS = 2.0
- **의존**: mining 패키지, observation/hazard 패키지

### 049. TradeTaskHandler 거래 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/TradeTaskHandler.java
- **작업**: execute()에서 주민 탐색, 이동, 거래 메뉴 상호작용, 최적 거래 선택, 거래 실행 로직 구현
- **상수**: TRADE_SCAN_RADIUS = 64.0, MIN_PROFIT_THRESHOLD = 0.1, TRADE_COOLDOWN_TICKS = 100
- **의존**: gather/Trade* 패키지

### 050. TransportTaskHandler 운송 태스크 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/TransportTaskHandler.java
- **작업**: execute()에서 출발지→목적지 경로 계산, 아이템 픽업, 운반, 목적지 보관함 저장 로직 구현
- **상수**: TRANSPORT_MAX_DISTANCE = 256.0, PATHFIND_TIMEOUT_TICKS = 200, ITEM_PICKUP_RANGE = 3.0
- **의존**: 없음

### 051. TaskHandlerRegistry 핸들러 레지스트리 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/TaskHandlerRegistry.java
- **작업**: 10개 핸들러(Build/Combat/Craft/Defend/Explore/Farm/Gather/Mining/Trade/Transport)를 등록. 태스크 타입→핸들러 매핑 로직 구현
- **상수**: 없음
- **의존**: 모든 TaskHandler

### 052. TaskSystemManager 태스크 시스템 매니저 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskSystemManager.java
- **작업**: TaskHandlerRegistry, TaskSchedulerV2, TaskPreemptionManager, TaskNotifier를 초기화하고 연결. tick()에서 현재 태스크 진행, 대기열 관리
- **상수**: MAX_CONCURRENT_TASKS = 3, TASK_QUEUE_SIZE = 20, SYSTEM_TICK_INTERVAL = 5
- **의존**: 모든 task 하위 패키지

### 053. TaskNotifier 태스크 알림 실체화
- **파일**: src/main/java/dev/aicompanion/mod/task/notification/TaskNotifier.java
- **작업**: 태스크 시작/완료/실패/진행률 변경 시 플레이어에게 채팅 메시지 전송. 상태 코드 기반 메시지 생성
- **상수**: PROGRESS_NOTIFY_INTERVAL = 0.25, COMPLETION_NOTIFY_DELAY_TICKS = 5, MAX_QUEUED_NOTIFICATIONS = 10
- **의존**: 없음

### 054. TaskPreemptionManager 태스크 선점 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/preemption/TaskPreemptionManager.java
- **작업**: 높은 우선순위 태스크(전투/위험회피) 발생 시 현재 태스크 중단, 상태 저장, 긴급 태스크 실행 후 복원 로직 구현
- **상수**: EMERGENCY_PRIORITY_THRESHOLD = 0.9, STATE_SAVE_MAX_SIZE = 5, PREEMPTION_COOLDOWN_TICKS = 40
- **의존**: TaskPriority

### 055. TaskPriority 우선순위 시스템 실체화
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskPriority.java
- **작업**: 태스크 우선순위 계산 로직 구현. 긴급도(위험 관련=최고), 플레이어 요청 여부, 자원 가용성, 시간 제한을 가중합산
- **상수**: PLAYER_REQUEST_BOOST = 0.5, DANGER_BOOST = 0.8, RESOURCE_READY_BOOST = 0.2, DEADLINE_URGENCY_FACTOR = 0.3
- **의존**: 없음

### 056. PriorityRebalancer 우선순위 재조정
- **파일**: src/main/java/dev/aicompanion/mod/task/priority/PriorityRebalancer.java
- **작업**: 대기열의 태스크 우선순위를 주기적으로 재계산. 오래 대기한 태스크에 에이징 보너스, 반복 실패 태스크에 페널티 적용
- **상수**: AGING_BONUS_PER_100_TICKS = 0.05, FAILURE_PENALTY = 0.2, REBALANCE_INTERVAL_TICKS = 100
- **의존**: TaskPriority

### 057. PriorityRuleEngine 우선순위 규칙 엔진
- **파일**: src/main/java/dev/aicompanion/mod/task/priority/PriorityRuleEngine.java
- **작업**: 상황 기반 우선순위 규칙 적용. 밤+야외=방어 우선, 체력 낮음=치료 우선, 배고픔=식량 우선 등의 규칙 체계
- **상수**: NIGHT_DEFENSE_BOOST = 0.3, LOW_HEALTH_HEAL_BOOST = 0.6, HUNGER_FOOD_BOOST = 0.4
- **의존**: observation 패키지

### 058. TaskHealthChecker 태스크 상태 검사
- **파일**: src/main/java/dev/aicompanion/mod/task/health/TaskHealthChecker.java
- **작업**: 실행 중 태스크의 진행 상태 검사. 장시간 진행 없음, 무한 루프, 자원 고갈 등 비정상 상태 감지 후 취소/재시작
- **상수**: STALL_DETECTION_TICKS = 600, LOOP_DETECTION_THRESHOLD = 5, RESOURCE_DEPLETION_CHECK_INTERVAL = 200
- **의존**: 없음

### 059. TaskDependencyGraph 태스크 의존성 그래프
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskDependencyGraph.java
- **작업**: 태스크 간 의존 관계(재료 수집→제작→건축) 그래프 관리. 토폴로지 정렬로 실행 순서 결정. 순환 의존 감지
- **상수**: MAX_GRAPH_DEPTH = 10, CYCLE_CHECK_LIMIT = 100, MAX_DEPENDENCIES_PER_TASK = 5
- **의존**: 없음

### 060. TaskRetryPolicy 재시도 정책
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskRetryPolicy.java
- **작업**: 태스크 실패 시 재시도 로직 구현. 지수 백오프(100→200→400틱), 최대 재시도 횟수 제한, 실패 유형별 재시도 가능 여부 판단
- **상수**: INITIAL_BACKOFF_TICKS = 100, BACKOFF_MULTIPLIER = 2.0, MAX_RETRIES = 3
- **의존**: 없음

### 061. MultiTaskScheduler 멀티태스크 스케줄러
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/MultiTaskScheduler.java
- **작업**: 병렬 실행 가능 태스크(이동+관찰, 채굴+위험감시) 식별 및 동시 실행. 자원 충돌 검사
- **상수**: MAX_PARALLEL_TASKS = 3, RESOURCE_CONFLICT_CHECK_INTERVAL = 20, PARALLEL_OVERHEAD_FACTOR = 1.2
- **의존**: ParallelTaskExecutor

### 062. TaskSchedulerV2 스케줄러 V2 실체화
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/TaskSchedulerV2.java
- **작업**: 우선순위 큐 기반 태스크 스케줄링. 시간 슬라이싱(긴 태스크를 틱 단위로 분할), 데드라인 관리, 배치 처리
- **상수**: TIME_SLICE_TICKS = 20, SCHEDULER_TICK_INTERVAL = 5, DEADLINE_GRACE_TICKS = 100
- **의존**: TaskPriority, DeadlineManager

### 063. DeadlineManager 데드라인 관리자
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/DeadlineManager.java
- **작업**: 태스크별 데드라인 설정/추적. 데드라인 임박 시 우선순위 상향, 데드라인 초과 시 태스크 취소 또는 알림
- **상수**: DEADLINE_WARNING_RATIO = 0.8, OVERDUE_CANCEL_DELAY_TICKS = 200, MAX_TRACKED_DEADLINES = 50
- **의존**: 없음

### 064. BufferTimeAllocator 버퍼 시간 할당
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/BufferTimeAllocator.java
- **작업**: 태스크 예상 소요 시간에 안전 버퍼(20%) 추가. 이전 실행 데이터 기반 소요 시간 예측 정확도 개선
- **상수**: DEFAULT_BUFFER_RATIO = 0.2, MIN_BUFFER_TICKS = 20, ESTIMATION_HISTORY_SIZE = 10
- **의존**: 없음

### 065. TaskBatchScheduler 배치 스케줄러
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/TaskBatchScheduler.java
- **작업**: 유사 태스크(같은 지역 채굴, 연속 제작)를 배치로 묶어 이동 비용 절약. 배치 최적 순서 계산
- **상수**: BATCH_DISTANCE_THRESHOLD = 16.0, MAX_BATCH_SIZE = 10, BATCH_EFFICIENCY_MIN = 1.2
- **의존**: 없음

### 066. TaskRepeatScheduler 반복 스케줄러
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/TaskRepeatScheduler.java
- **작업**: 반복 태스크(순찰, 농작물 확인, 정기 채굴) 등록 및 주기적 실행. cron 스타일 스케줄링
- **상수**: MIN_REPEAT_INTERVAL_TICKS = 200, MAX_REPEAT_TASKS = 10, MISSED_EXECUTION_GRACE = 100
- **의존**: 없음

### 067. ParallelSlotManager 병렬 슬롯 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/parallel/ParallelSlotManager.java
- **작업**: 병렬 실행 슬롯(최대 3개) 할당/해제. 슬롯별 자원 사용량 추적, 충돌 시 한쪽 일시정지
- **상수**: MAX_SLOTS = 3, SLOT_RESOURCE_LIMIT = 0.6, CONFLICT_PAUSE_TICKS = 20
- **의존**: 없음

### 068. ParallelTaskExecutor 병렬 태스크 실행기
- **파일**: src/main/java/dev/aicompanion/mod/task/parallel/ParallelTaskExecutor.java
- **작업**: 병렬 슬롯에 할당된 태스크를 매 틱 순차적으로(라운드로빈) 실행. 태스크 간 상태 격리
- **상수**: ROUND_ROBIN_BUDGET_TICKS = 1, PARALLEL_OVERHEAD_PENALTY = 0.1, MAX_PARALLEL_FAILURES = 2
- **의존**: ParallelSlotManager

### 069. TaskLockManager 태스크 잠금 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/lock/TaskLockManager.java
- **작업**: 공유 자원(특정 블록, 엔티티, 인벤토리 슬롯)에 대한 잠금 관리. 교착상태 감지 및 해제
- **상수**: LOCK_TIMEOUT_TICKS = 200, DEADLOCK_CHECK_INTERVAL = 50, MAX_LOCKS_PER_TASK = 5
- **의존**: 없음

### 070. TaskNegotiator 태스크 협상
- **파일**: src/main/java/dev/aicompanion/mod/task/negotiation/TaskNegotiator.java
- **작업**: 충돌하는 태스크 간 자원 분배 협상. 우선순위 비교, 자원 분할, 시간대 분리 등 해결 전략 적용
- **상수**: NEGOTIATION_TIMEOUT_TICKS = 50, PRIORITY_DIFF_THRESHOLD = 0.3, RESOURCE_SHARE_RATIO = 0.5
- **의존**: TaskPriority, TaskLockManager

### 071. TaskResultCache 태스크 결과 캐시
- **파일**: src/main/java/dev/aicompanion/mod/task/cache/TaskResultCache.java
- **작업**: 태스크 실행 결과를 캐시하여 동일 태스크 반복 시 빠른 판단. LRU 캐시 구현, TTL 기반 만료
- **상수**: CACHE_MAX_SIZE = 100, CACHE_TTL_TICKS = 12000, HIT_PRIORITY_BOOST = 0.1
- **의존**: 없음

### 072. TaskResultAggregator 태스크 결과 집계
- **파일**: src/main/java/dev/aicompanion/mod/task/aggregate/TaskResultAggregator.java
- **작업**: 복합 태스크의 서브태스크 결과를 집계. 전체 성공/부분 성공/실패 판정, 수집한 자원 합산, 소요 시간 통계
- **상수**: PARTIAL_SUCCESS_THRESHOLD = 0.5, AGGREGATION_TIMEOUT_TICKS = 100, MAX_SUBTASK_RESULTS = 20
- **의존**: 없음

### 073. TaskTimeoutManager 태스크 타임아웃 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/timeout/TaskTimeoutManager.java
- **작업**: 태스크별 타임아웃 설정 및 감시. 타임아웃 임박 시 경고, 초과 시 강제 중단 및 정리
- **상수**: DEFAULT_TIMEOUT_TICKS = 6000, WARNING_RATIO = 0.8, CLEANUP_GRACE_TICKS = 20
- **의존**: 없음

### 074. TaskVersionTracker 태스크 버전 추적
- **파일**: src/main/java/dev/aicompanion/mod/task/version/TaskVersionTracker.java
- **작업**: 태스크 수정 이력 추적. 재시작/파라미터 변경/전략 변경 시 버전 증가. 롤백 지원
- **상수**: MAX_VERSION_HISTORY = 10, ROLLBACK_COOLDOWN_TICKS = 100, VERSION_CLEANUP_INTERVAL = 1000
- **의존**: 없음

### 075. PlanVersionController 계획 버전 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/task/version/PlanVersionController.java
- **작업**: 태스크 실행 계획의 버전 관리. 계획 변경 시 diff 생성, 이전 버전 복원, 변경 이유 기록
- **상수**: MAX_PLAN_VERSIONS = 5, DIFF_MAX_SIZE = 50, AUTO_SAVE_INTERVAL_TICKS = 600
- **의존**: TaskVersionTracker

### 076. TaskTagManager 태스크 태그 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/tag/TaskTagManager.java
- **작업**: 태스크에 태그(#urgent, #resource, #combat 등) 부여. 태그 기반 필터링/검색/그룹핑 지원
- **상수**: MAX_TAGS_PER_TASK = 5, TAG_MAX_LENGTH = 20, MAX_TOTAL_TAGS = 50
- **의존**: 없음

### 077. TaskExecutionMonitor 태스크 실행 모니터
- **파일**: src/main/java/dev/aicompanion/mod/task/monitoring/TaskExecutionMonitor.java
- **작업**: 태스크 실행 중 CPU 사용량(틱당 ms), 메모리 사용 패턴, 진행률 추적. 이상 감지 시 경고
- **상수**: TICK_BUDGET_MS = 5.0, MEMORY_WARNING_MB = 50.0, MONITOR_INTERVAL_TICKS = 20
- **의존**: 없음

### 078. ExecutionMonitor 실행 모니터 (범용)
- **파일**: src/main/java/dev/aicompanion/mod/task/monitoring/ExecutionMonitor.java
- **작업**: 모든 서브시스템의 실행 시간 측정. System.nanoTime() 기반 프로파일링, 느린 서브시스템 식별
- **상수**: SLOW_THRESHOLD_MS = 2.0, PROFILE_WINDOW_SIZE = 100, REPORT_INTERVAL_TICKS = 1200
- **의존**: 없음

### 079. PlanComplexityScorer 계획 복잡도 산출
- **파일**: src/main/java/dev/aicompanion/mod/task/analysis/PlanComplexityScorer.java
- **작업**: 태스크 계획의 복잡도(단계 수, 의존성 깊이, 필요 자원 종류 수, 예상 소요 시간) 점수화. 과도하게 복잡한 계획 경고
- **상수**: MAX_ACCEPTABLE_COMPLEXITY = 0.8, STEP_WEIGHT = 0.3, DEPENDENCY_WEIGHT = 0.3, RESOURCE_WEIGHT = 0.2, TIME_WEIGHT = 0.2
- **의존**: TaskDependencyGraph

### 080. PlanRiskAssessor 계획 위험 평가
- **파일**: src/main/java/dev/aicompanion/mod/task/analysis/PlanRiskAssessor.java
- **작업**: 태스크 계획의 위험 요소(전투 포함, 네더/엔드 이동, 높은 곳 작업, 자원 부족 가능성) 평가. 대안 계획 제안
- **상수**: HIGH_RISK_THRESHOLD = 0.7, COMBAT_RISK_WEIGHT = 0.4, DIMENSION_RISK_WEIGHT = 0.3, RESOURCE_RISK_WEIGHT = 0.3
- **의존**: observation 패키지

### 081. TaskExecutionAnalyzer 태스크 실행 분석
- **파일**: src/main/java/dev/aicompanion/mod/task/analysis/TaskExecutionAnalyzer.java
- **작업**: 완료된 태스크의 실행 데이터 분석. 예상 vs 실제 소요 시간, 성공률, 자원 효율성 통계. 미래 계획에 피드백
- **상수**: ANALYSIS_HISTORY_SIZE = 50, EFFICIENCY_GOOD_THRESHOLD = 0.8, MIN_SAMPLES_FOR_STATS = 5
- **의존**: 없음

### 082. LongTermGoalManager 장기 목표 관리자
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 장기 목표(다이아 풀셋, 집 건축, 네더 포탈 등) 등록, 진행률 추적, 서브태스크 자동 생성. 우선순위 기반 다음 단계 결정
- **상수**: MAX_LONG_TERM_GOALS = 5, GOAL_UPDATE_INTERVAL_TICKS = 1200, SUBTASK_GENERATION_DEPTH = 3
- **의존**: TaskDependencyGraph

### 083. LongTermGoalDecomposer 장기 목표 분해
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: 장기 목표를 실행 가능한 서브태스크로 분해. "다이아 풀셋"→채굴→제작→인챈트 순서로 분해. 재귀적 분해 지원
- **상수**: MAX_DECOMPOSITION_DEPTH = 5, MIN_SUBTASK_SIZE_TICKS = 100, MAX_SUBTASKS_PER_GOAL = 20
- **의존**: 없음

### 084. GoalCompletionReporter 목표 완료 보고
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/GoalCompletionReporter.java
- **작업**: 장기 목표 또는 중요 서브태스크 완료 시 플레이어에게 보고. 달성 통계(소요 시간, 수집 자원량) 포함
- **상수**: REPORT_DELAY_TICKS = 20, STATS_INCLUDE_THRESHOLD = 100, MAX_REPORT_LENGTH = 5
- **의존**: TaskNotifier

### 085. ResourcePlanner 자원 계획자
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/ResourcePlanner.java
- **작업**: 태스크에 필요한 자원 목록 계산. 현재 인벤토리 대비 부족분 산출. 자원 수집 태스크 자동 생성
- **상수**: RESOURCE_BUFFER_RATIO = 1.2, MAX_RESOURCE_TYPES = 20, INVENTORY_REFRESH_INTERVAL = 100
- **의존**: 없음

### 086. ResourcePreCalculator 자원 사전 계산
- **파일**: src/main/java/dev/aicompanion/mod/task/planning/ResourcePreCalculator.java
- **작업**: 태스크 시작 전 필요 자원을 사전 계산. 재귀적 레시피 분해(다이아 검→다이아2+막대기→다이아2+나무판자2)
- **상수**: MAX_RECIPE_DEPTH = 5, RESOURCE_CACHE_SIZE = 100, ALTERNATIVE_RECIPE_LIMIT = 3
- **의존**: 없음

### 087. EmergencyPlanActivator 비상 계획 활성화
- **파일**: src/main/java/dev/aicompanion/mod/task/planning/EmergencyPlanActivator.java
- **작업**: 위험 상황(체력 3 이하, 크리퍼 접근, 용암 근접) 감지 시 현재 태스크 즉시 중단하고 비상 태스크(도주/치료/방어) 활성화
- **상수**: CRITICAL_HEALTH = 3.0, CREEPER_EMERGENCY_RANGE = 5.0, LAVA_EMERGENCY_RANGE = 3.0
- **의존**: observation/hazard 패키지, TaskPreemptionManager

### 088. PlanMergeEngine 계획 병합 엔진
- **파일**: src/main/java/dev/aicompanion/mod/task/planning/PlanMergeEngine.java
- **작업**: 유사 목적의 계획을 병합하여 중복 단계 제거. "철 채굴"+"금 채굴"→"광석 채굴(철+금)" 병합
- **상수**: MERGE_SIMILARITY_THRESHOLD = 0.6, MAX_MERGED_PLANS = 5, MERGE_CHECK_INTERVAL = 600
- **의존**: PlanComplexityScorer

### 089. AlternativePlanGenerator 대안 계획 생성
- **파일**: src/main/java/dev/aicompanion/mod/task/planning/AlternativePlanGenerator.java
- **작업**: 현재 계획 실패 시 대안 계획 생성. 다른 경로, 다른 자원, 다른 전략으로 동일 목표 달성 방법 탐색
- **상수**: MAX_ALTERNATIVES = 3, GENERATION_TIMEOUT_TICKS = 50, MIN_ALTERNATIVE_QUALITY = 0.5
- **의존**: PlanRiskAssessor

### 090. PlanPauseResumeController 계획 일시정지/재개
- **파일**: src/main/java/dev/aicompanion/mod/task/planning/PlanPauseResumeController.java
- **작업**: 플레이어 요청 또는 자동(밤/위험) 계획 일시정지. 상태 저장, 재개 시 상태 복원, 환경 변화 반영
- **상수**: MAX_PAUSE_DURATION_TICKS = 24000, STATE_SNAPSHOT_SIZE = 10, RESUME_VALIDATION_TICKS = 20
- **의존**: 없음

### 091. TaskCompletionCallback 태스크 완료 콜백
- **파일**: src/main/java/dev/aicompanion/mod/task/callback/TaskCompletionCallback.java
- **작업**: 태스크 완료 시 콜백 실행. 후속 태스크 트리거, 학습 시스템 피드백, 통계 업데이트, 알림 발송
- **상수**: MAX_CALLBACKS_PER_TASK = 5, CALLBACK_TIMEOUT_MS = 10.0, CALLBACK_QUEUE_SIZE = 20
- **의존**: 없음

### 092. AutoFoodConsumer 자동 식량 소비
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoFoodConsumer.java
- **작업**: 배고픔 게이지 임계값 이하 시 인벤토리에서 최적 음식 선택 후 자동 섭취. 음식 영양가/포화도 기반 선택
- **상수**: HUNGER_THRESHOLD = 14.0, SATURATION_PREFERENCE_WEIGHT = 0.6, NUTRITION_PREFERENCE_WEIGHT = 0.4
- **의존**: 없음

### 093. AutoToolSwitcher 자동 도구 교체
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoToolSwitcher.java
- **작업**: 채굴/전투/벌목 시 대상 블록/몹에 최적 도구 자동 선택. 도구 내구도, 인챈트, 효율성 고려
- **상수**: DURABILITY_SWITCH_THRESHOLD = 10, EFFICIENCY_WEIGHT = 0.5, DURABILITY_WEIGHT = 0.3, ENCHANT_WEIGHT = 0.2
- **의존**: 없음

### 094. AutoDangerWarner 자동 위험 경고
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDangerWarner.java
- **작업**: 관찰 시스템의 위험 감지 결과를 플레이어에게 자동 경고. 경고 우선순위 정렬, 중복 경고 억제
- **상수**: WARNING_COOLDOWN_TICKS = 200, HIGH_DANGER_THRESHOLD = 0.7, MAX_CONCURRENT_WARNINGS = 3
- **의존**: observation 패키지

### 095. AutoShelterSeeker 자동 피난처 탐색
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoShelterSeeker.java
- **작업**: 밤/폭풍 시 가장 가까운 안전 구역으로 이동 제안. SafeZoneDetector 결과 활용, 경로 안전성 검증
- **상수**: NIGHTFALL_TRIGGER_TICKS = 1000, STORM_TRIGGER_THRESHOLD = 0.5, MAX_SHELTER_DISTANCE = 64.0
- **의존**: SafeZoneDetector

### 096. DangerFleeOrFightDecider 위험 시 도주/전투 결정
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/DangerFleeOrFightDecider.java
- **작업**: 위협 감지 시 전투 vs 도주 판단. 동반자 전투력(장비+체력) vs 위협도(적 수+강도) 비교. 개성 시스템 연동
- **상수**: FIGHT_CONFIDENCE_THRESHOLD = 0.6, FLEE_HEALTH_THRESHOLD = 8.0, PERSONALITY_AGGRESSION_WEIGHT = 0.3
- **의존**: CombatThreatScorer

### 097. HarvestTriggerEvaluator 수확 시점 평가
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/HarvestTriggerEvaluator.java
- **작업**: 주변 작물의 성숙도를 주기적으로 체크. 수확 가능 작물이 임계값 이상이면 수확 태스크 생성
- **상수**: MATURITY_CHECK_INTERVAL = 200, HARVEST_TRIGGER_COUNT = 10, CROP_SCAN_RADIUS = 32.0
- **의존**: observation/scanner 패키지

### 098. EnvironmentTaskGenerator 환경 기반 태스크 생성
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/EnvironmentTaskGenerator.java
- **작업**: 환경 관찰 결과에서 자동으로 태스크 생성. 광석 발견→채굴 태스크, 위험 감지→방어 태스크, 주민 발견→거래 태스크
- **상수**: GENERATION_COOLDOWN_TICKS = 400, MAX_AUTO_TASKS = 5, MIN_OPPORTUNITY_SCORE = 0.5
- **의존**: observation 패키지, TaskSystemManager

### 099. ProactiveSuggestionScorer 선제적 제안 점수
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/ProactiveSuggestionScorer.java
- **작업**: 자율 행동 제안의 점수를 산출. 유용성(플레이어 목표 부합), 적시성(현재 상황 적합), 실현가능성(자원 충분) 가중합
- **상수**: USEFULNESS_WEIGHT = 0.4, TIMELINESS_WEIGHT = 0.3, FEASIBILITY_WEIGHT = 0.3, SUGGESTION_THRESHOLD = 0.6
- **의존**: 없음

### 100. InitiativeConfidenceGate 자율 행동 신뢰도 게이트
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/InitiativeConfidenceGate.java
- **작업**: 자율 행동 실행 전 신뢰도 체크. 자율성 레벨 확인, 과거 성공률 참조, 위험도 임계값 비교 후 통과/차단 결정
- **상수**: LEVEL_0_BLOCK_ALL = true, LEVEL_1_MIN_CONFIDENCE = 0.9, LEVEL_2_MIN_CONFIDENCE = 0.7, LEVEL_3_MIN_CONFIDENCE = 0.4
- **의존**: 없음

---

## C. 성능 최적화 — 디텍터 스태거링 (101-140)

### 101. ObservationScheduler 관찰 스케줄러 핵심 구현
- **파일**: src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java
- **작업**: ObservationScheduler 로직을 ObservationConfig에 추가. 70개+ 디텍터를 10개 그룹으로 분류. 그룹별 실행 주기(틱 오프셋) 관리
- **상수**: GROUP_COUNT = 10, BASE_INTERVAL_TICKS = 10, PRIORITY_GROUP_INTERVAL = 5
- **의존**: 없음

### 102. 위험 디텍터 그룹 1: 즉시 위험 (매 5틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/NetherHazardDetector.java
- **작업**: tickCounter 필드 추가. shouldRun(tick) 메서드로 tick % 5 == 0일 때만 실행. 마지막 결과 캐싱
- **상수**: RUN_INTERVAL = 5, CACHE_VALID_TICKS = 5
- **의존**: ObservationConfig

### 103. ExplosionDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/ExplosionDetector.java
- **작업**: shouldRun(tick) 추가. tick % 5 == 1. 결과 캐싱
- **상수**: RUN_INTERVAL = 5, CACHE_VALID_TICKS = 5
- **의존**: ObservationConfig

### 104. FireDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/FireDetector.java
- **작업**: shouldRun(tick) 추가. tick % 5 == 2. 결과 캐싱
- **상수**: RUN_INTERVAL = 5, CACHE_VALID_TICKS = 5
- **의존**: ObservationConfig

### 105. HostileClusterDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/HostileClusterDetector.java
- **작업**: shouldRun(tick) 추가. tick % 5 == 3. 결과 캐싱
- **상수**: RUN_INTERVAL = 5, CACHE_VALID_TICKS = 5
- **의존**: ObservationConfig

### 106. WardenProximityAlert 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/WardenProximityAlert.java
- **작업**: shouldRun(tick) 추가. tick % 5 == 4. 결과 캐싱
- **상수**: RUN_INTERVAL = 5, CACHE_VALID_TICKS = 5
- **의존**: ObservationConfig

### 107. 환경 스캐너 그룹 2: 중간 빈도 (매 10틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/WeatherForecast.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 0. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 108. DayNightDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/DayNightDetector.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 1. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 109. LightLevelAnalyzer 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/LightLevelAnalyzer.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 2. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 110. WeatherImpactAnalyzer 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/WeatherImpactAnalyzer.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 3. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 111. SkyExposureCalculator 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/SkyExposureCalculator.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 4. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 112. 구조물 스캐너 그룹 3: 낮은 빈도 (매 20틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/StructureDetector.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 0. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 113. PortalDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/PortalDetector.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 2. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 114. ChestContentScanner 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/ChestContentScanner.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 4. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 115. OreDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/OreDetector.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 6. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 116. VillagerActivityMonitor 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/VillagerActivityMonitor.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 8. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 117. 위협 분석 그룹 4: 중간 빈도 (매 10틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/ThreatPredictor.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 5. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 118. CombatThreatScorer 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/CombatThreatScorer.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 6. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 119. MobSpawnDensityTracker 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/MobSpawnDensityTracker.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 7. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 120. RaidWarningSystem 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/RaidWarningSystem.java
- **작업**: shouldRun(tick) 추가. tick % 10 == 8. 결과 캐싱
- **상수**: RUN_INTERVAL = 10, CACHE_VALID_TICKS = 10
- **의존**: ObservationConfig

### 121. 비활성 시스템 그룹 5: 드문 빈도 (매 40틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/BiomeBoundaryDetector.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 0. 이동 중일 때만 활성화 (정지 시 비활성)
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40, MOVEMENT_THRESHOLD = 0.1
- **의존**: ObservationConfig

### 122. PassiveMobMigrationTracker 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/PassiveMobMigrationTracker.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 5. 결과 캐싱
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40
- **의존**: ObservationConfig

### 123. MobFarmObserver 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/MobFarmObserver.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 10. 결과 캐싱
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40
- **의존**: ObservationConfig

### 124. RareMobDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/RareMobDetector.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 15. 결과 캐싱
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40
- **의존**: ObservationConfig

### 125. CaveMapper 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/CaveMapper.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 20. 지하에 있을 때만 활성화
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40, UNDERGROUND_Y_THRESHOLD = 50.0
- **의존**: ObservationConfig

### 126. 보고 시스템 그룹 6: 매우 드문 빈도 (매 100틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/report/CompanionStatusReport.java
- **작업**: shouldRun(tick) 추가. tick % 100 == 0. 전체 상태 보고서 생성
- **상수**: RUN_INTERVAL = 100, CACHE_VALID_TICKS = 100
- **의존**: ObservationConfig

### 127. EnvironmentReporter 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/report/EnvironmentReporter.java
- **작업**: shouldRun(tick) 추가. tick % 100 == 10. 결과 캐싱
- **상수**: RUN_INTERVAL = 100, CACHE_VALID_TICKS = 100
- **의존**: ObservationConfig

### 128. ObservationReportHandler 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java
- **작업**: shouldRun(tick) 추가. tick % 100 == 20. 결과 캐싱
- **상수**: RUN_INTERVAL = 100, CACHE_VALID_TICKS = 100
- **의존**: ObservationConfig

### 129. ObservationStabilityScorer 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationStabilityScorer.java
- **작업**: shouldRun(tick) 추가. tick % 100 == 30. 결과 캐싱
- **상수**: RUN_INTERVAL = 100, CACHE_VALID_TICKS = 100
- **의존**: ObservationConfig

### 130. 통계 시스템 그룹 7 (매 60틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/stats/ObservationStats.java
- **작업**: shouldRun(tick) 추가. tick % 60 == 0. 통계 갱신
- **상수**: RUN_INTERVAL = 60, CACHE_VALID_TICKS = 60
- **의존**: ObservationConfig

### 131. KillCounter 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/stats/KillCounter.java
- **작업**: shouldRun(tick) 추가. tick % 60 == 10. 이벤트 기반으로 전환 (킬 이벤트 시만 갱신)
- **상수**: RUN_INTERVAL = 60, CACHE_VALID_TICKS = 60
- **의존**: ObservationConfig

### 132. 자율 행동 관찰 그룹 8 (매 20틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/autonomy/LowHealthWarner.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 10. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 133. ItemDiscoveryReporter 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/autonomy/ItemDiscoveryReporter.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 12. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 134. VillagerDetector 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/autonomy/VillagerDetector.java
- **작업**: shouldRun(tick) 추가. tick % 20 == 14. 결과 캐싱
- **상수**: RUN_INTERVAL = 20, CACHE_VALID_TICKS = 20
- **의존**: ObservationConfig

### 135. 위험 맵 그룹 9 (매 40틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/EnvironmentRiskMap.java
- **작업**: shouldRun(tick)을 tick % 40 == 25로 설정. 이전 결과와의 차이가 임계값 미만이면 갱신 스킵
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40, CHANGE_THRESHOLD = 0.05
- **의존**: ObservationConfig

### 136. DangerCorridorMapper 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/DangerCorridorMapper.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 30. 결과 캐싱
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40
- **의존**: ObservationConfig

### 137. SafePathFinder 스태거링 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/SafePathFinder.java
- **작업**: shouldRun(tick) 추가. tick % 40 == 35. 경로 요청 시만 계산(온디맨드)
- **상수**: RUN_INTERVAL = 40, CACHE_VALID_TICKS = 40
- **의존**: ObservationConfig

### 138. 호기심/동적 그룹 10 (매 30틱)
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: shouldRun(tick) 추가. tick % 30 == 0. 전투 중 비활성화
- **상수**: RUN_INTERVAL = 30, CACHE_VALID_TICKS = 30, COMBAT_DISABLE = true
- **의존**: ObservationConfig

### 139. DynamicScanRadius 동적 스캔 반경 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/dynamic/DynamicScanRadius.java
- **작업**: shouldRun(tick) 추가. tick % 30 == 5. 현재 상황(전투=좁게, 탐험=넓게)에 따라 모든 스캐너의 반경 동적 조정
- **상수**: COMBAT_RADIUS_MULTIPLIER = 0.5, EXPLORE_RADIUS_MULTIPLIER = 1.5, IDLE_RADIUS_MULTIPLIER = 0.7
- **의존**: ObservationConfig

### 140. ObservationFatigue 관찰 피로도 관리
- **파일**: src/main/java/dev/aicompanion/mod/observation/fatigue/ObservationFatigue.java
- **작업**: 디텍터 그룹의 누적 실행 비용 추적. 비용이 틱 예산 초과 시 낮은 우선순위 그룹 일시 스킵. 예산 회복 후 재활성화
- **상수**: TICK_BUDGET_MS = 3.0, FATIGUE_RECOVERY_RATE = 0.1, MIN_ACTIVE_GROUPS = 3
- **의존**: ObservationConfig

---

## D. 품질 보증 강화 (141-180)

### 141. BuildValidationManager 검증 매니저 실체화
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildValidationManager.java
- **작업**: 모든 검증기(Lighting, Roof, Symmetry 등)를 순차 실행하고 결과를 BuildValidationReport로 집계. 통과/실패 판정
- **상수**: MIN_PASS_SCORE = 0.6, MAX_VALIDATION_TIME_MS = 50.0, VALIDATOR_COUNT = 15
- **의존**: 모든 build/validation 클래스

### 142. LightingValidator 조명 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/LightingValidator.java
- **작업**: 건물 내부의 모든 바닥 블록 위 조명 레벨 측정. 7 미만인 블록 비율로 점수 산출. 몹 스폰 위험 지점 표시
- **상수**: MIN_LIGHT_LEVEL = 7, GOOD_LIGHT_LEVEL = 10, DARK_SPOT_PENALTY = 0.1
- **의존**: 없음

### 143. RoofValidator 지붕 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/RoofValidator.java
- **작업**: 건물 상단에 지붕 블록이 존재하는지 검사. 지붕 커버리지(지붕 아래 바닥 / 전체 바닥) 비율 산출
- **상수**: MIN_ROOF_COVERAGE = 0.8, ROOF_MAX_HEIGHT_ABOVE_FLOOR = 10, ROOF_BLOCK_CHECK_RANGE = 3
- **의존**: 없음

### 144. SymmetryValidator 대칭 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/SymmetryValidator.java
- **작업**: 건물의 X/Z축 대칭도 검사. 중심선 기준 좌우/전후 블록 일치율 산출. 완전 비대칭도 허용(점수 보정)
- **상수**: SYMMETRY_TOLERANCE = 0.1, PERFECT_SYMMETRY_BONUS = 0.2, MIN_BLOCKS_FOR_CHECK = 20
- **의존**: 없음

### 145. MaterialConsistencyValidator 재료 일관성 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/MaterialConsistencyValidator.java
- **작업**: 벽/바닥/지붕 각 부위의 블록 종류 다양성 검사. 과도한 혼합(5종 이상) 경고, 일관된 재료 사용 시 보너스
- **상수**: MAX_MATERIAL_TYPES_PER_SECTION = 5, CONSISTENCY_BONUS = 0.15, MIX_PENALTY_PER_TYPE = 0.03
- **의존**: 없음

### 146. EntranceValidator 입구 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/EntranceValidator.java
- **작업**: 건물에 최소 1개 이상의 접근 가능한 입구(문/개구부) 존재 확인. 입구 크기(최소 1x2), 접근 경로 존재 여부 검사
- **상수**: MIN_ENTRANCE_WIDTH = 1, MIN_ENTRANCE_HEIGHT = 2, MAX_ENTRANCES = 8
- **의존**: 없음

### 147. MobSpawnRiskChecker 몹 스폰 위험 검사
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/MobSpawnRiskChecker.java
- **작업**: 건물 내부에서 적대 몹이 스폰 가능한 위치(조명<7, 고체블록 위 2블록 공간) 수 카운트. 스폰 방지 추천 위치 제공
- **상수**: SPAWN_LIGHT_THRESHOLD = 7, SPAWN_SPACE_HEIGHT = 2, HIGH_RISK_SPAWN_SPOTS = 3
- **의존**: 없음

### 148. FireRiskChecker 화재 위험 검사
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/FireRiskChecker.java
- **작업**: 용암/불 근처 가연 블록(나무, 양모, 카펫) 배치 검사. 화재 확산 위험 지점 식별
- **상수**: FIRE_PROXIMITY_RANGE = 3.0, FLAMMABLE_BLOCK_PENALTY = 0.15, MAX_FIRE_RISKS = 10
- **의존**: 없음

### 149. FloodRiskChecker 홍수 위험 검사
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/FloodRiskChecker.java
- **작업**: 건물 주변 수원 블록, 건물 바닥 높이 대비 수면 높이 비교. 침수 위험도 산출
- **상수**: WATER_CHECK_RADIUS = 8.0, FLOOD_HEIGHT_THRESHOLD = 2.0, FLOOD_RISK_PENALTY = 0.2
- **의존**: 없음

### 150. BlastResistanceChecker 폭발 저항 검사
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BlastResistanceChecker.java
- **작업**: 벽/지붕 블록의 평균 폭발 저항 값 계산. 약한 블록(유리, 나무) 비율 산출. 크리퍼 피해 추정
- **상수**: MIN_BLAST_RESISTANCE = 6.0, WEAK_BLOCK_THRESHOLD = 3.0, CREEPER_BLAST_POWER = 3.0
- **의존**: 없음

### 151. InteriorSpaceValidator 내부 공간 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/InteriorSpaceValidator.java
- **작업**: 건물 내부의 사용 가능 공간(바닥 면적, 천장 높이, 이동 가능 영역) 계산. 최소 거주 가능 면적 확인
- **상수**: MIN_FLOOR_AREA = 9, MIN_CEILING_HEIGHT = 3, USABLE_SPACE_RATIO = 0.6
- **의존**: AreaCalculator

### 152. InteriorPathValidator 내부 경로 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/InteriorPathValidator.java
- **작업**: 건물 내부의 모든 방이 서로 접근 가능한지(경로 연결성) 검증. 막힌 방, 접근 불가 영역 식별
- **상수**: MAX_PATH_CHECK_BLOCKS = 500, BLOCKED_ROOM_PENALTY = 0.3, PATH_WIDTH_MIN = 1
- **의존**: 없음

### 153. WindowValidator 창문 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/WindowValidator.java
- **작업**: 벽에 유리/유리 패인 블록 존재 확인. 창문 비율(벽 면적 대비), 자연광 유입 효과 산출
- **상수**: MIN_WINDOW_RATIO = 0.05, GOOD_WINDOW_RATIO = 0.15, NATURAL_LIGHT_BONUS = 0.1
- **의존**: 없음

### 154. WaterproofValidator 방수 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/WaterproofValidator.java
- **작업**: 지하/수중 건물의 방수 완전성 검사. 물 유입 가능 지점(1블록 구멍) 식별
- **상수**: WATERPROOF_CHECK_RADIUS = 3, LEAK_PENALTY = 0.2, CRITICAL_LEAK_COUNT = 3
- **의존**: 없음

### 155. BuildAestheticScorer 미적 점수 산출
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildAestheticScorer.java
- **작업**: 블록 색상 조합, 텍스처 다양성, 장식 블록 사용, 비율 조화를 종합하여 미적 점수(0.0~1.0) 산출
- **상수**: COLOR_HARMONY_WEIGHT = 0.3, TEXTURE_VARIETY_WEIGHT = 0.2, DECORATION_WEIGHT = 0.2, PROPORTION_WEIGHT = 0.3
- **의존**: ColorCoordinationChecker, BuildProportionValidator

### 156. BuildCompletenessScorer 건축 완성도 점수
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildCompletenessScorer.java
- **작업**: 설계도 대비 실제 배치 블록 일치율 계산. 누락 블록, 잘못된 블록, 추가 블록 수 집계
- **상수**: MATCH_SCORE_WEIGHT = 0.7, MISSING_PENALTY = 0.2, WRONG_BLOCK_PENALTY = 0.1
- **의존**: BuildComparator

### 157. BuildCostCalculator 건축 비용 계산
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildCostCalculator.java
- **작업**: 건축에 필요한 블록 종류별 수량 계산. 인벤토리 대비 부족분 산출. 대체 재료 추천
- **상수**: COST_BUFFER_RATIO = 1.1, MAX_ALTERNATIVE_MATERIALS = 3, RARE_MATERIAL_WARNING_THRESHOLD = 64
- **의존**: 없음

### 158. BuildGradeSystem 건축 등급 시스템
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildGradeSystem.java
- **작업**: 모든 검증 결과를 종합하여 S/A/B/C/D/F 등급 부여. 등급별 피드백 메시지 생성
- **상수**: S_THRESHOLD = 0.95, A_THRESHOLD = 0.85, B_THRESHOLD = 0.7, C_THRESHOLD = 0.55, D_THRESHOLD = 0.4
- **의존**: BuildValidationManager

### 159. BuildImprovementSuggester 건축 개선 제안
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildImprovementSuggester.java
- **작업**: 검증 결과에서 가장 점수가 낮은 영역을 식별하여 구체적 개선 제안 생성. "조명 추가 위치", "벽 보강 지점" 등
- **상수**: MAX_SUGGESTIONS = 5, MIN_IMPROVEMENT_SCORE = 0.1, SUGGESTION_PRIORITY_THRESHOLD = 0.5
- **의존**: BuildValidationReport

### 160. BuildStructuralSafety 건축 구조 안전성
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildStructuralSafety.java
- **작업**: 중력 영향 블록(모래, 자갈) 위 건축 위험, 지지대 없는 돌출 구조, 과도한 높이 등 구조 안전 검사
- **상수**: MAX_OVERHANG_BLOCKS = 3, GRAVITY_BLOCK_WARNING = true, MAX_SAFE_HEIGHT = 64
- **의존**: 없음

### 161. BuildRepairTaskGenerator 건축 수리 태스크 생성
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildRepairTaskGenerator.java
- **작업**: 검증 실패 항목에서 수리 태스크 자동 생성. "횃불 배치", "벽 구멍 메우기", "지붕 보수" 등 태스크 리스트
- **상수**: MAX_REPAIR_TASKS = 10, REPAIR_PRIORITY_BASE = 0.5, URGENT_REPAIR_THRESHOLD = 0.3
- **의존**: BuildValidationReport

### 162. BuildValidationReport 검증 보고서 실체화
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildValidationReport.java
- **작업**: 모든 검증 결과를 구조화된 보고서로 집계. 카테고리별 점수, 전체 점수, 개선 제안, 위험 요소 포함
- **상수**: REPORT_MAX_ITEMS = 50, CATEGORY_COUNT = 10, SUMMARY_MAX_LENGTH = 20
- **의존**: 없음

### 163. BuildValidationMetric 검증 메트릭 수집
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildValidationMetric.java
- **작업**: 검증 실행 시간, 검증 횟수, 평균 점수, 등급 분포 등 메트릭 수집. 성능 모니터링용 데이터 제공
- **상수**: METRIC_HISTORY_SIZE = 100, SLOW_VALIDATION_MS = 20.0, METRIC_REPORT_INTERVAL = 1000
- **의존**: 없음

### 164. ColorCoordinationChecker 색상 조합 검사
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/ColorCoordinationChecker.java
- **작업**: 건물에 사용된 블록의 색상 팔레트 추출. 보색/유사색/삼색 조합 판별. 조화로운 색상 사용 시 보너스
- **상수**: MAX_COLORS_ANALYZED = 20, COMPLEMENTARY_BONUS = 0.15, CLASH_PENALTY = 0.1
- **의존**: 없음

### 165. BuildProportionValidator 건축 비율 검증
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildProportionValidator.java
- **작업**: 건물의 가로:세로:높이 비율 검사. 황금비에 가까울수록 높은 점수. 극단적 비율(1:10 등) 경고
- **상수**: GOLDEN_RATIO = 1.618, PROPORTION_TOLERANCE = 0.3, EXTREME_RATIO_THRESHOLD = 5.0
- **의존**: AreaCalculator

### 166. AreaCalculator 면적 계산기
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/AreaCalculator.java
- **작업**: 건물의 바닥 면적, 벽 면적, 지붕 면적, 총 체적 계산. 바운딩 박스 산출
- **상수**: MAX_SCAN_VOLUME = 100000, BLOCK_SIZE = 1.0, MIN_BUILDING_VOLUME = 27
- **의존**: 없음

### 167. BlockCounter 블록 카운터
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BlockCounter.java
- **작업**: 건물 내 블록 종류별 수량 집계. 가장 많이 사용된 블록, 희귀 블록, 기능 블록(상자, 화로 등) 분류
- **상수**: MAX_BLOCK_TYPES = 200, FUNCTIONAL_BLOCK_BONUS = 0.05, RARE_BLOCK_THRESHOLD = 5
- **의존**: 없음

### 168. FloorCounter 층 수 카운터
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/FloorCounter.java
- **작업**: 건물의 층 수 자동 감지. 바닥 블록 레이어를 수직으로 스캔하여 층 구분. 각 층의 높이와 면적 반환
- **상수**: MIN_FLOOR_HEIGHT = 3, MAX_FLOOR_HEIGHT = 8, FLOOR_DETECTION_THRESHOLD = 0.5
- **의존**: 없음

### 169. LightHeatmap 조명 히트맵
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/LightHeatmap.java
- **작업**: 건물 내부의 위치별 조명 레벨을 2D 히트맵으로 생성. 어두운 구역 시각화 데이터 제공
- **상수**: HEATMAP_RESOLUTION = 1, DARK_THRESHOLD = 4, MEDIUM_THRESHOLD = 7, BRIGHT_THRESHOLD = 12
- **의존**: 없음

### 170. TerrainAnalyzer 지형 분석
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/TerrainAnalyzer.java
- **작업**: 건축 예정지의 지형 분석. 평탄도, 경사도, 토양 종류, 수원 근접성 평가. 건축 적합성 점수 산출
- **상수**: FLAT_THRESHOLD = 2.0, SLOPE_PENALTY_PER_BLOCK = 0.05, WATER_PROXIMITY_BONUS = 0.1
- **의존**: 없음

### 171. AccessibilityChecker 접근성 검사
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/AccessibilityChecker.java
- **작업**: 건물의 모든 방/층에 대한 접근 가능성 검사. 계단/사다리 존재, 문 폭, 통로 너비 확인
- **상수**: MIN_PASSAGE_WIDTH = 1, MAX_STEP_HEIGHT = 1, LADDER_ACCESS_BONUS = 0.1
- **의존**: 없음

### 172. BuildComparator 건축 비교기
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildComparator.java
- **작업**: 설계도와 실제 건축물을 블록 단위로 비교. 일치/불일치/누락/추가 블록 맵 생성
- **상수**: MATCH_TOLERANCE = 0, COMPARISON_MAX_VOLUME = 50000, PARTIAL_MATCH_THRESHOLD = 0.5
- **의존**: 없음

### 173. BuildQualityValidatorV2 품질 검증기 V2
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildQualityValidatorV2.java
- **작업**: V1 대비 개선된 검증 로직. 건축 스타일 인식(중세/현대/판타지), 스타일 일관성 검사, 디테일 점수 산출
- **상수**: STYLE_CONSISTENCY_WEIGHT = 0.3, DETAIL_SCORE_WEIGHT = 0.3, FUNCTION_SCORE_WEIGHT = 0.4
- **의존**: BuildValidationManager

### 174. ContextResolver 문맥 해석기 실체화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 최근 대화 5개, 현재 태스크, 주변 환경을 기반으로 모호한 명사("밀"=작물/거래, "집"=현재건물/새건물) 문맥 해석. 해석 신뢰도 반환
- **상수**: CONTEXT_WINDOW_SIZE = 5, DISAMBIGUATION_THRESHOLD = 0.6, ENVIRONMENT_WEIGHT = 0.3, HISTORY_WEIGHT = 0.4, TASK_WEIGHT = 0.3
- **의존**: 없음

### 175. ContextResolver 태스크 문맥 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 현재 실행 중인 태스크 타입에 따라 문맥 가중치 조정. 농업 태스크 중이면 "밀"→작물 우선, 거래 태스크 중이면 "밀"→거래 우선
- **상수**: TASK_CONTEXT_BOOST = 0.4, RECENT_ACTION_BOOST = 0.2, DEFAULT_CONTEXT_SCORE = 0.5
- **의존**: TaskSystemManager

### 176. ContextResolver 환경 문맥 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 주변 환경(밭 근처, 마을 내, 광산 안, 전투 중)에 따라 문맥 해석 보정. 바이옴, 구조물, 인근 엔티티 정보 활용
- **상수**: FARM_PROXIMITY_RADIUS = 16.0, VILLAGE_PROXIMITY_RADIUS = 64.0, MINE_DEPTH_THRESHOLD = 40.0
- **의존**: observation 패키지

### 177. ContextResolver 대화 이력 기반 추론
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 이전 대화에서 언급된 주제 추적. 같은 주제가 연속되면 문맥 유지. 새 주제 전환 감지
- **상수**: TOPIC_PERSISTENCE_TICKS = 600, TOPIC_CHANGE_THRESHOLD = 0.7, MAX_TRACKED_TOPICS = 5
- **의존**: 없음

### 178. ContextResolver 다의어 해소
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: "가져와"(인벤토리에서/상자에서/채굴해서), "만들어"(제작/건축), "가자"(이동/탐험) 등 동사 다의어를 문맥으로 해소
- **상수**: VERB_AMBIGUITY_PATTERNS = 10, MIN_CONFIDENCE_FOR_ACTION = 0.7, FALLBACK_ASK_THRESHOLD = 0.4
- **의존**: 없음

### 179. ContextResolver 수량 표현 해석
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: "많이", "조금", "한 스택", "절반" 등 비정확 수량 표현을 구체적 수치로 변환. 아이템 종류별 기본 수량 참조
- **상수**: STACK_SIZE = 64.0, MANY_RATIO = 0.75, FEW_RATIO = 0.25, HALF_RATIO = 0.5
- **의존**: 없음

### 180. ContextResolver LLM 폴백 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 규칙 기반 해석 신뢰도가 임계값 미만일 때 LLM 폴백 요청을 위한 문맥 프롬프트 생성. 관련 문맥 정보를 구조화하여 전달
- **상수**: LLM_FALLBACK_THRESHOLD = 0.4, MAX_CONTEXT_TOKENS = 200, PROMPT_TEMPLATE_VERSION = 1
- **의존**: 없음

---

## E. 멀티플레이어 안전성 (181-220)

### 181. 플레이어별 메모리 분리 — 키 설계
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskSystemManager.java
- **작업**: 모든 태스크 큐/상태를 Map<UUID, TaskQueue> 형태로 플레이어별 분리. 소유자 UUID 기반 접근 제어
- **상수**: MAX_PLAYERS_PER_COMPANION = 1, SHARED_MODE_MAX_PLAYERS = 4, OWNERSHIP_CHECK_INTERVAL = 100
- **의존**: 없음

### 182. 동시 명령 충돌 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/lock/TaskLockManager.java
- **작업**: 여러 플레이어가 동시에 같은 동반자에 명령 시 충돌 감지. 타임스탬프 기반 선착순 처리, 후순위 명령 큐잉
- **상수**: COMMAND_CONFLICT_WINDOW_TICKS = 5, QUEUE_MAX_PENDING = 3, CONFLICT_RESOLUTION_TIMEOUT = 20
- **의존**: 없음

### 183. 소유권 시스템 검증 강화
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/TaskHandler.java
- **작업**: 모든 TaskHandler.execute() 진입점에 소유자 UUID 검증 추가. 비소유자 명령 거부 로직
- **상수**: OWNERSHIP_BYPASS_PERMISSION_LEVEL = 3, REJECTION_COOLDOWN_TICKS = 100
- **의존**: 없음

### 184. 공유 동료 모드 구현
- **파일**: src/main/java/dev/aicompanion/mod/task/negotiation/TaskNegotiator.java
- **작업**: 공유 모드에서 여러 플레이어의 명령 우선순위 결정. 소유자 > 협력자 > 기타 순서. 투표 기반 갈등 해결
- **상수**: OWNER_PRIORITY = 1.0, COLLABORATOR_PRIORITY = 0.7, OTHERS_PRIORITY = 0.3, VOTE_TIMEOUT_TICKS = 200
- **의존**: 없음

### 185. 서버 퍼시스턴스 — 태스크 상태 저장
- **파일**: src/main/java/dev/aicompanion/mod/task/version/TaskVersionTracker.java
- **작업**: 서버 종료/재시작 시 활성 태스크 상태를 NBT로 직렬화하여 저장. 서버 시작 시 복원
- **상수**: SAVE_INTERVAL_TICKS = 6000, MAX_SAVED_TASKS = 50, NBT_VERSION = 1
- **의존**: 없음

### 186. 플레이어별 자율 레벨 분리
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/InitiativeConfidenceGate.java
- **작업**: 자율 행동 레벨을 플레이어별로 개별 저장/적용. Map<UUID, Integer> 형태
- **상수**: DEFAULT_AUTONOMY_LEVEL = 2, MAX_AUTONOMY_LEVEL = 4, LEVEL_CHANGE_COOLDOWN = 100
- **의존**: 없음

### 187. 동반자 전환 시 상태 정리
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskSystemManager.java
- **작업**: 소유자 변경 시 이전 소유자의 태스크 큐 정리, 진행 중 태스크 안전 중단, 새 소유자 초기화
- **상수**: CLEANUP_GRACE_TICKS = 100, TRANSITION_SAVE_STATE = true, MAX_TRANSITION_RETRIES = 3
- **의존**: 없음

### 188. 관찰 데이터 플레이어 격리
- **파일**: src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java
- **작업**: 관찰 결과의 공유/비공유 분류. 환경 데이터(날씨, 지형)는 공유, 플레이어 특정 데이터(인벤토리, 명령)는 격리
- **상수**: SHARED_DATA_TYPES = 5, PRIVATE_DATA_TYPES = 3, DATA_ISOLATION_CHECK_INTERVAL = 50
- **의존**: 없음

### 189. 권한 레벨 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/AbstractSimpleTaskHandler.java
- **작업**: 명령별 최소 권한 레벨 정의. 위험 명령(전투, 건축 파괴)은 높은 권한 필요. 권한 부족 시 거부 메시지
- **상수**: BASIC_COMMAND_LEVEL = 0, COMBAT_COMMAND_LEVEL = 1, DESTROY_COMMAND_LEVEL = 2, ADMIN_COMMAND_LEVEL = 3
- **의존**: 없음

### 190. 멀티 동반자 자원 충돌 방지
- **파일**: src/main/java/dev/aicompanion/mod/task/lock/TaskLockManager.java
- **작업**: 서버에 여러 동반자 존재 시 같은 자원(상자, 작업대, 화로) 동시 접근 방지. 월드 레벨 잠금
- **상수**: WORLD_LOCK_TIMEOUT_TICKS = 100, MAX_WORLD_LOCKS = 50, LOCK_CONTENTION_RETRY = 3
- **의존**: 없음

### 191. 플레이어 오프라인 시 동반자 행동
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 소유자 로그아웃 시 동반자를 안전 모드로 전환. 자율 행동 레벨 0으로 하락, 제자리 대기, 자기 방어만
- **상수**: OFFLINE_SAFE_MODE_DELAY = 100, OFFLINE_AUTONOMY_LEVEL = 0, OFFLINE_DEFENSE_ONLY = true
- **의존**: 없음

### 192. 명령 이력 로깅
- **파일**: src/main/java/dev/aicompanion/mod/task/monitoring/TaskExecutionMonitor.java
- **작업**: 모든 플레이어 명령을 타임스탬프, 플레이어 UUID, 명령 내용, 결과와 함께 로깅. 최근 100개 유지
- **상수**: LOG_MAX_SIZE = 100, LOG_ENTRY_MAX_LENGTH = 200, LOG_CLEANUP_INTERVAL = 6000
- **의존**: 없음

### 193. 동반자 소환 영역 제한
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/TaskHandler.java
- **작업**: 동반자가 소유자로부터 일정 거리 이상 멀어지지 않도록 제한. 텔레포트 트리거 거리 설정
- **상수**: MAX_DISTANCE_FROM_OWNER = 64.0, TELEPORT_TRIGGER_DISTANCE = 48.0, LEASH_CHECK_INTERVAL = 20
- **의존**: 없음

### 194. 플레이어별 대화 이력 분리
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 대화 이력을 Map<UUID, List<ChatMessage>> 형태로 플레이어별 분리 저장
- **상수**: MAX_HISTORY_PER_PLAYER = 50, HISTORY_CLEANUP_INTERVAL = 12000, MAX_TRACKED_PLAYERS = 10
- **의존**: 없음

### 195. 그리프 방지 — 파괴 명령 제한
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/BuildTaskHandler.java
- **작업**: 다른 플레이어의 건축물 파괴 명령 감지 및 차단. 소유자 건축물만 수정 허용. 보호 영역 시스템
- **상수**: PROTECTION_RADIUS = 32.0, GRIEF_DETECTION_THRESHOLD = 10, GRIEF_BLOCK_DURATION_TICKS = 6000
- **의존**: 없음

### 196. 관찰자 권한 — 다른 플레이어 관찰
- **파일**: src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java
- **작업**: 다른 플레이어 관찰(장비, 체력, 위치) 기능에 권한 레벨 적용. 기본 비활성, 소유자 설정으로 활성화
- **상수**: OBSERVE_OTHERS_PERMISSION_LEVEL = 2, OBSERVE_OTHERS_DEFAULT = false, OBSERVED_DATA_LIMIT = 3
- **의존**: 없음

### 197. PvP 상황 동반자 행동 규칙
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/CombatTaskHandler.java
- **작업**: PvP 서버에서 동반자의 전투 대상을 몹으로 제한. 다른 플레이어 공격 명시적 금지. PvP 모드 설정 추가
- **상수**: PVP_MODE_DEFAULT = false, PVP_FRIENDLY_FIRE_BLOCK = true, PLAYER_TARGET_BLOCK = true
- **의존**: 없음

### 198. 서버 성능 보호 — 동반자 수 제한
- **파일**: src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java
- **작업**: 서버당 최대 동반자 수 제한. 제한 초과 시 새 소환 차단. 성능 영향 모니터링
- **상수**: MAX_COMPANIONS_PER_SERVER = 10, MAX_COMPANIONS_PER_PLAYER = 1, PERFORMANCE_CHECK_INTERVAL = 1200
- **의존**: 없음

### 199. 동반자 간 통신 프로토콜
- **파일**: src/main/java/dev/aicompanion/mod/task/negotiation/TaskNegotiator.java
- **작업**: 같은 서버의 여러 동반자 간 자원 정보, 위험 경보, 태스크 상태 공유 프로토콜 구현
- **상수**: BROADCAST_RANGE = 128.0, MESSAGE_TTL_TICKS = 200, MAX_BROADCAST_RATE = 5
- **의존**: 없음

### 200. 동반자 간 충돌 해결
- **파일**: src/main/java/dev/aicompanion/mod/task/lock/TaskLockManager.java
- **작업**: 여러 동반자가 같은 몹/블록/주민에 동시 접근 시 충돌 해결. 거리 기반 우선권, 양보 프로토콜
- **상수**: ENTITY_CLAIM_RADIUS = 5.0, CLAIM_TIMEOUT_TICKS = 100, YIELD_PROBABILITY = 0.5
- **의존**: 없음

### 201. 세션 복구 — 크래시 후 상태 복원
- **파일**: src/main/java/dev/aicompanion/mod/task/version/PlanVersionController.java
- **작업**: 주기적 자동 저장(300틱)으로 크래시 복구 지원. 마지막 안전 상태로 복원. 손상된 데이터 감지 및 무시
- **상수**: AUTO_SAVE_INTERVAL = 300, MAX_RECOVERY_ATTEMPTS = 3, CORRUPTION_CHECK_ENABLED = true
- **의존**: 없음

### 202. 멀티 차원 동반자 추적
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/ExploreTaskHandler.java
- **작업**: 소유자가 차원 이동(오버월드→네더→엔드) 시 동반자 추적 로직. 포탈 감지, 차원 전환 대기, 상태 보존
- **상수**: PORTAL_DETECT_RANGE = 8.0, DIMENSION_TRANSITION_TIMEOUT = 200, STATE_PRESERVE_ON_TRANSITION = true
- **의존**: observation/scanner/PortalDetector

### 203. 관찰 데이터 브로드캐스트 범위 제한
- **파일**: src/main/java/dev/aicompanion/mod/observation/priority/ObservationPrioritizer.java
- **작업**: 관찰 데이터를 소유자 근처(64블록) 플레이어에게만 전달. 원거리 플레이어에게 불필요 데이터 전송 방지
- **상수**: BROADCAST_RANGE = 64.0, DATA_REDUCE_RANGE = 128.0, FULL_DATA_RANGE = 32.0
- **의존**: 없음

### 204. 스케줄링 공정성 보장
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/MultiTaskScheduler.java
- **작업**: 공유 모드에서 각 플레이어의 태스크가 공정하게 실행되도록 라운드로빈 스케줄링
- **상수**: FAIRNESS_WINDOW_TICKS = 100, MAX_CONSECUTIVE_SAME_PLAYER = 5, STARVATION_PREVENTION_BOOST = 0.3
- **의존**: 없음

### 205. 동반자 방치 방지
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoPlayerSeeker.java
- **작업**: 소유자가 장시간(5분) 상호작용 없으면 동반자가 자율적으로 소유자를 찾아 이동. 찾지 못하면 대기 모드
- **상수**: IDLE_THRESHOLD_TICKS = 6000, SEEK_TIMEOUT_TICKS = 1200, WAIT_MODE_AUTONOMY = 1
- **의존**: 없음

### 206. 서버 설정 동기화
- **파일**: src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java
- **작업**: 서버 운영자가 설정한 제한(자율 레벨 최대치, PvP 금지, 채굴 깊이 제한 등)을 모든 동반자에 동기화
- **상수**: CONFIG_SYNC_INTERVAL = 6000, CONFIG_VERSION_KEY = 1, ADMIN_OVERRIDE_ENABLED = true
- **의존**: 없음

### 207. 플레이어 근접도 기반 상세도 조절
- **파일**: src/main/java/dev/aicompanion/mod/observation/dynamic/DynamicScanRadius.java
- **작업**: 소유자와의 거리에 따라 관찰/태스크 상세도 조절. 가까우면 상세, 멀면 간략. 성능 최적화
- **상수**: CLOSE_RANGE = 16.0, MID_RANGE = 32.0, FAR_RANGE = 64.0, FAR_DETAIL_REDUCTION = 0.3
- **의존**: 없음

### 208. 세이프 스폰 포인트 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoBedSeeker.java
- **작업**: 소유자의 침대/리스폰 앵커 위치 추적. 동반자의 안전 복귀 지점으로 활용. 다중 스폰 포인트 관리
- **상수**: SPAWN_POINT_CHECK_INTERVAL = 1200, MAX_SPAWN_POINTS = 5, SPAWN_POINT_VALIDITY_RADIUS = 5.0
- **의존**: 없음

### 209. 접속 인사 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDiscoveryReporter.java
- **작업**: 소유자 로그인 시 동반자가 인사 + 부재 중 요약 보고. 상태 변화, 위험 경험, 자원 변동 보고
- **상수**: GREETING_DELAY_TICKS = 40, SUMMARY_MAX_EVENTS = 5, OFFLINE_EVENT_BUFFER_SIZE = 20
- **의존**: 없음

### 210. 빈번한 명령 스로틀링
- **파일**: src/main/java/dev/aicompanion/mod/task/monitoring/ExecutionMonitor.java
- **작업**: 동일 플레이어의 연속 명령에 쿨다운 적용. 스팸 명령 차단, 서버 부하 방지
- **상수**: COMMAND_COOLDOWN_TICKS = 10, SPAM_THRESHOLD = 5, SPAM_BLOCK_DURATION_TICKS = 200
- **의존**: 없음

### 211. 태스크 위임 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/negotiation/TaskNegotiator.java
- **작업**: 공유 모드에서 한 플레이어가 다른 플레이어의 동반자에게 태스크 위임 요청. 소유자 승인 필요
- **상수**: DELEGATION_TIMEOUT_TICKS = 600, DELEGATION_APPROVAL_REQUIRED = true, MAX_DELEGATED_TASKS = 3
- **의존**: 없음

### 212. 동반자 이름 충돌 방지
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoSignPlacer.java
- **작업**: 같은 서버에 동명 동반자 존재 시 접미사(#1, #2) 자동 추가. 네임태그 고유성 보장
- **상수**: NAME_CHECK_ON_SPAWN = true, SUFFIX_FORMAT_START = 1, MAX_DUPLICATE_NAMES = 10
- **의존**: 없음

### 213. 팀 태스크 지원
- **파일**: src/main/java/dev/aicompanion/mod/task/parallel/ParallelTaskExecutor.java
- **작업**: 여러 동반자가 협력하는 팀 태스크(대규모 건축, 레이드 방어) 지원. 역할 분담, 진행 동기화
- **상수**: MAX_TEAM_SIZE = 4, SYNC_INTERVAL_TICKS = 20, ROLE_ASSIGNMENT_TIMEOUT = 100
- **의존**: 없음

### 214. 플레이어 피드백 수집
- **파일**: src/main/java/dev/aicompanion/mod/task/callback/TaskCompletionCallback.java
- **작업**: 태스크 완료 후 플레이어에게 만족도 피드백 요청(좋아요/싫어요). 피드백 기반 향후 행동 조정
- **상수**: FEEDBACK_REQUEST_DELAY_TICKS = 60, FEEDBACK_TIMEOUT_TICKS = 600, POSITIVE_FEEDBACK_BOOST = 0.1
- **의존**: 없음

### 215. 관찰 데이터 프라이버시
- **파일**: src/main/java/dev/aicompanion/mod/observation/filter/ObservationFilter.java
- **작업**: 다른 플레이어의 개인 데이터(인벤토리 내용, 위치 이력) 관찰 시 프라이버시 필터 적용. 비공개 데이터 마스킹
- **상수**: PRIVACY_FILTER_ENABLED = true, ALLOWED_PUBLIC_DATA_TYPES = 3, MASK_REPLACEMENT_VALUE = 0.0
- **의존**: 없음

### 216. 동반자 소유권 이전 프로토콜
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/AbstractSimpleTaskHandler.java
- **작업**: 소유권 이전 시 양측 동의 확인, 메모리/성격 보존 여부 선택, 이전 완료 확인 흐름
- **상수**: TRANSFER_TIMEOUT_TICKS = 1200, BOTH_CONSENT_REQUIRED = true, MEMORY_PRESERVE_DEFAULT = true
- **의존**: 없음

### 217. 서버 리소스 모니터
- **파일**: src/main/java/dev/aicompanion/mod/task/monitoring/ExecutionMonitor.java
- **작업**: 동반자의 서버 리소스 사용량(틱당 ms, 메모리) 모니터링. 임계값 초과 시 자동 성능 조절
- **상수**: TICK_BUDGET_MS = 5.0, MEMORY_LIMIT_MB = 100.0, AUTO_THROTTLE_THRESHOLD = 0.8
- **의존**: 없음

### 218. 동반자 상태 브로드캐스트
- **파일**: src/main/java/dev/aicompanion/mod/observation/report/CompanionStatusReport.java
- **작업**: 동반자의 현재 상태(체력, 위치, 태스크, 감정)를 주기적으로 근처 플레이어에게 브로드캐스트
- **상수**: STATUS_BROADCAST_INTERVAL = 200, BROADCAST_RANGE = 32.0, STATUS_DATA_MAX_SIZE = 10
- **의존**: 없음

### 219. 다국어 명령 지원 기반
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 한국어 외 영어 명령어 기본 지원. 언어 감지(한글 유니코드 범위 체크), 언어별 문맥 해석 전환
- **상수**: KOREAN_UNICODE_START = 0xAC00, KOREAN_UNICODE_END = 0xD7A3, DEFAULT_LANGUAGE = 0
- **의존**: 없음

### 220. 세션 타임아웃 관리
- **파일**: src/main/java/dev/aicompanion/mod/task/timeout/TaskTimeoutManager.java
- **작업**: 플레이어별 세션 타임아웃 관리. 장시간 비활동 세션 정리, 메모리 누수 방지
- **상수**: SESSION_TIMEOUT_TICKS = 72000, CLEANUP_CHECK_INTERVAL = 6000, MAX_IDLE_SESSIONS = 10
- **의존**: 없음

---

## F. 에러 핸들링 & 안정성 (221-260)

### 221. 관찰 시스템 try-catch 래퍼 — 위험 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/hazard/NetherHazardDetector.java
- **작업**: detect() 메서드 전체를 try-catch로 래핑. 예외 시 로그 기록 + 빈 결과 반환. 에러 카운터 증가
- **상수**: MAX_CONSECUTIVE_ERRORS = 5, ERROR_COOLDOWN_TICKS = 100, LOG_STACK_TRACE = true
- **의존**: 없음

### 222. 관찰 시스템 try-catch 래퍼 — 스캐너
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/FullScanController.java
- **작업**: 모든 스캐너 호출을 개별 try-catch로 래핑. 하나 실패해도 나머지 계속 실행. 실패 스캐너 목록 유지
- **상수**: MAX_SCANNER_ERRORS = 3, SCANNER_DISABLE_DURATION = 600, ERROR_REPORT_INTERVAL = 1200
- **의존**: 없음

### 223. 관찰 시스템 try-catch 래퍼 — 위협 분석
- **파일**: src/main/java/dev/aicompanion/mod/observation/threat/HostileClusterDetector.java
- **작업**: detect() 메서드 try-catch 래핑. ClassCastException, NullPointerException 특별 처리. 안전한 기본값 반환
- **상수**: SAFE_DEFAULT_THREAT = 0.0, NPE_LOG_DETAIL = true, CCE_RECOVERY_ENABLED = true
- **의존**: 없음

### 224. 태스크 핸들러 try-catch 래퍼
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/AbstractSimpleTaskHandler.java
- **작업**: execute() 템플릿 메서드에 try-catch 추가. 예외 시 태스크를 FAILED 상태로 전환, 플레이어에게 알림, 자원 복구
- **상수**: TASK_ERROR_NOTIFY = true, RESOURCE_RECOVERY_ENABLED = true, FAILED_TASK_LOG = true
- **의존**: TaskNotifier

### 225. 태스크 스케줄러 try-catch 래퍼
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/TaskSchedulerV2.java
- **작업**: tick() 메서드의 각 단계(선택/실행/완료검사)를 개별 try-catch로 보호. 스케줄러 자체는 절대 멈추지 않음
- **상수**: SCHEDULER_RESILIENT_MODE = true, MAX_TICK_ERRORS = 10, SCHEDULER_RESET_THRESHOLD = 20
- **의존**: 없음

### 226. JSON 파싱 안전성 강화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/NbtLearningSerializer.java
- **작업**: 모든 JSON/NBT 파싱에 try-catch + 키 존재 확인 + 타입 검사 추가. 손상된 데이터 시 기본값 사용
- **상수**: DEFAULT_STRING_VALUE = "", DEFAULT_DOUBLE_VALUE = 0.0, DEFAULT_INT_VALUE = 0
- **의존**: 없음

### 227. null 가드 — 관찰 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/priority/ObservationPrioritizer.java
- **작업**: 모든 디텍터 결과 수신부에 null 체크 추가. null 결과는 빈 결과로 대체. Optional 패턴 적용
- **상수**: NULL_RESULT_LOG = true, EMPTY_RESULT_PENALTY = 0.0, NULL_CHECK_STRICT = true
- **의존**: 없음

### 228. null 가드 — 태스크 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskSystemManager.java
- **작업**: 태스크 큐/핸들러/스케줄러 접근부에 null 체크 추가. 초기화 순서 보장
- **상수**: INIT_ORDER_CHECK = true, NULL_HANDLER_FALLBACK = true, LAZY_INIT_ENABLED = true
- **의존**: 없음

### 229. null 가드 — 학습 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 학습 데이터 읽기/쓰기에 null 체크 추가. null 데이터 입력 시 무시, null 출력 시 기본값
- **상수**: NULL_DATA_SKIP = true, DEFAULT_CONFIDENCE = 0.5, DEFAULT_SCORE = 0.0
- **의존**: 없음

### 230. enum 파싱 안전성
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskStatus.java
- **작업**: valueOf() 호출을 try-catch로 보호. 잘못된 enum 값 시 기본값(IDLE) 반환. 대소문자 무시 파싱
- **상수**: DEFAULT_STATUS_ON_ERROR = 0, CASE_INSENSITIVE_PARSE = true, LOG_PARSE_ERRORS = true
- **의존**: 없음

### 231. NBT 키 존재 확인 일괄 적용
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/CrossSessionPersistence.java
- **작업**: 모든 NbtCompound.get*() 호출 전 contains() 확인 추가. 누락 키 시 기본값 사용
- **상수**: MISSING_KEY_LOG = true, DEFAULT_NBT_STRING = "", DEFAULT_NBT_DOUBLE = 0.0
- **의존**: 없음

### 232. 서브시스템 실패 격리 — 관찰
- **파일**: src/main/java/dev/aicompanion/mod/observation/scanner/FullScanController.java
- **작업**: 개별 스캐너 실패 시 해당 스캐너만 비활성화, 나머지 정상 작동. 자가 복구(N틱 후 재활성화 시도)
- **상수**: ISOLATION_ENABLED = true, RECOVERY_ATTEMPT_INTERVAL = 600, MAX_RECOVERY_ATTEMPTS = 3
- **의존**: 없음

### 233. 서브시스템 실패 격리 — 태스크
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskSystemManager.java
- **작업**: 개별 태스크 핸들러 실패 시 해당 핸들러만 비활성화. 다른 유형 태스크는 정상 처리
- **상수**: HANDLER_ISOLATION = true, HANDLER_RECOVERY_INTERVAL = 1200, HANDLER_MAX_FAILURES = 5
- **의존**: 없음

### 234. 서브시스템 실패 격리 — 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningSystemManager.java
- **작업**: 학습 시스템 실패 시 핵심 기능(태스크 실행, 관찰)에 영향 없도록 격리. 학습 비활성화 후 경고
- **상수**: LEARNING_OPTIONAL = true, DEGRADED_MODE_LOG = true, LEARNING_RECOVERY_INTERVAL = 2400
- **의존**: 없음

### 235. graceful degradation — 메모리 압박
- **파일**: src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java
- **작업**: 메모리 사용량이 임계값 초과 시 캐시 크기 축소, 관찰 빈도 감소, 학습 데이터 압축 자동 실행
- **상수**: MEMORY_WARNING_THRESHOLD_MB = 200.0, MEMORY_CRITICAL_THRESHOLD_MB = 400.0, CACHE_SHRINK_RATIO = 0.5
- **의존**: 없음

### 236. graceful degradation — TPS 보호
- **파일**: src/main/java/dev/aicompanion/mod/observation/fatigue/ObservationFatigue.java
- **작업**: 서버 TPS가 낮을 때 동반자 시스템의 실행 빈도 자동 감소. TPS 회복 시 정상 복귀
- **상수**: TPS_LOW_THRESHOLD = 15.0, TPS_CRITICAL_THRESHOLD = 10.0, THROTTLE_FACTOR = 0.5
- **의존**: 없음

### 237. 상태 복구 — 비정상 상태 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/health/TaskHealthChecker.java
- **작업**: 동반자가 비정상 상태(움직임 없음+태스크 진행 없음, 무한 루프 의심)일 때 자동 상태 리셋
- **상수**: ABNORMAL_IDLE_TICKS = 600, LOOP_DETECT_SAME_POS_COUNT = 50, AUTO_RESET_ENABLED = true
- **의존**: 없음

### 238. 상태 복구 — 위치 이상 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoPlayerSeeker.java
- **작업**: 동반자가 세계 밖(y<-64 또는 y>320), 보이드, 블록 내부에 끼인 경우 감지 및 소유자 근처로 텔레포트
- **상수**: MIN_Y = -64.0, MAX_Y = 320.0, STUCK_CHECK_INTERVAL = 100, TELEPORT_SAFETY_RADIUS = 5.0
- **의존**: 없음

### 239. 입력 검증 — 채팅 길이 제한
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 플레이어 채팅 입력을 500자로 제한. 초과 시 자동 절단 + 경고. 제어 문자(\\0, \\n 등) 필터링
- **상수**: MAX_INPUT_LENGTH = 500, CONTROL_CHAR_FILTER = true, TRUNCATION_INDICATOR = "..."
- **의존**: 없음

### 240. 입력 검증 — 도구 파라미터 범위
- **파일**: src/main/java/dev/aicompanion/mod/task/handler/AbstractSimpleTaskHandler.java
- **작업**: 태스크 파라미터(좌표, 수량, 거리)의 범위 검증. 세계 범위 외 좌표 거부, 음수 수량 거부
- **상수**: MAX_COORDINATE = 30000000.0, MIN_COORDINATE = -30000000.0, MAX_QUANTITY = 6400, MIN_QUANTITY = 1
- **의존**: 없음

### 241. 입력 검증 — 프롬프트 인젝션 방지
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: LLM으로 전달되는 사용자 입력에서 시스템 프롬프트 조작 시도 감지. "시스템:", "SYSTEM:", "ignore previous" 등 패턴 필터링
- **상수**: INJECTION_PATTERNS_COUNT = 10, INJECTION_BLOCK_RESPONSE = true, SANITIZE_ANGLE_BRACKETS = true
- **의존**: 없음

### 242. 무한 루프 방지 — 태스크 반복 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/health/TaskHealthChecker.java
- **작업**: 같은 태스크가 짧은 시간 내 반복 생성/실패되는 패턴 감지. 임계값 초과 시 해당 태스크 타입 일시 차단
- **상수**: REPEAT_WINDOW_TICKS = 600, REPEAT_THRESHOLD = 5, BLOCK_DURATION_TICKS = 1200
- **의존**: 없음

### 243. 무한 루프 방지 — 이동 루프 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoRoadFollower.java
- **작업**: 동반자가 같은 경로를 반복 이동(A→B→A→B) 감지. 경로 이력 기반 루프 판별, 루프 시 경로 재계산
- **상수**: PATH_HISTORY_SIZE = 20, LOOP_DETECT_SAME_POS_THRESHOLD = 3, REROUTE_ON_LOOP = true
- **의존**: 없음

### 244. 메모리 누수 방지 — 관찰 캐시 정리
- **파일**: src/main/java/dev/aicompanion/mod/observation/filter/ObservationFilter.java
- **작업**: 관찰 필터 캐시의 크기 제한 및 주기적 정리. LRU 기반 제거, 만료 항목 정리
- **상수**: CACHE_MAX_SIZE = 200, CLEANUP_INTERVAL_TICKS = 600, ENTRY_TTL_TICKS = 1200
- **의존**: 없음

### 245. 메모리 누수 방지 — 태스크 이력 정리
- **파일**: src/main/java/dev/aicompanion/mod/task/cache/TaskResultCache.java
- **작업**: 태스크 결과 캐시의 크기 제한. 오래된 항목 자동 제거, 최대 크기 초과 시 LRU 제거
- **상수**: MAX_CACHE_SIZE = 100, EVICTION_BATCH_SIZE = 20, TTL_TICKS = 12000
- **의존**: 없음

### 246. 메모리 누수 방지 — 학습 데이터 정리
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningDataCompactor.java
- **작업**: 학습 데이터의 크기 제한. 오래된/중요도 낮은 패턴 제거, 유사 패턴 병합, 압축
- **상수**: MAX_PATTERNS = 500, COMPACTION_INTERVAL = 24000, MIN_IMPORTANCE_THRESHOLD = 0.1
- **의존**: 없음

### 247. 안전한 형변환 유틸리티
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningBasedDecider.java
- **작업**: instanceof 체크 없는 형변환을 안전한 패턴으로 교체. ClassCastException 방지
- **상수**: SAFE_CAST_LOG_FAILURES = true, CAST_FAILURE_DEFAULT_NULL = true
- **의존**: 없음

### 248. 동시성 안전 — 관찰 데이터 접근
- **파일**: src/main/java/dev/aicompanion/mod/observation/priority/ObservationPrioritizer.java
- **작업**: 관찰 데이터 읽기/쓰기를 ConcurrentHashMap 또는 CopyOnWriteArrayList로 보호. 레이스 컨디션 방지
- **상수**: USE_CONCURRENT_COLLECTIONS = true, READ_LOCK_TIMEOUT_MS = 10.0, WRITE_LOCK_TIMEOUT_MS = 50.0
- **의존**: 없음

### 249. 동시성 안전 — 태스크 큐 접근
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/TaskSchedulerV2.java
- **작업**: 태스크 큐 조작(추가/제거/순회)을 synchronized 또는 ConcurrentLinkedQueue로 보호
- **상수**: QUEUE_LOCK_TIMEOUT_MS = 20.0, CONCURRENT_QUEUE_ENABLED = true, MAX_QUEUE_OPERATIONS_PER_TICK = 10
- **의존**: 없음

### 250. 동시성 안전 — 학습 데이터 접근
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 학습 데이터 읽기/쓰기를 ReentrantReadWriteLock으로 보호. 읽기는 동시 허용, 쓰기는 배타적
- **상수**: READ_LOCK_FAIR = true, WRITE_LOCK_TIMEOUT_MS = 100.0, LOCK_ACQUISITION_RETRIES = 3
- **의존**: 없음

### 251. 에러 로깅 표준화
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java
- **작업**: 모든 에러 로깅에 통일된 포맷 적용: [AI-COMPANION][서브시스템][에러레벨] 메시지. 로그 레벨(DEBUG/INFO/WARN/ERROR) 구분
- **상수**: LOG_PREFIX = "[AI-COMPANION]", MAX_LOG_MESSAGE_LENGTH = 500, LOG_RATE_LIMIT_PER_MINUTE = 60
- **의존**: 없음

### 252. 에러 카운터 및 통계
- **파일**: src/main/java/dev/aicompanion/mod/task/monitoring/TaskExecutionMonitor.java
- **작업**: 서브시스템별 에러 횟수, 유형, 빈도 추적. 이상 급증 감지 시 경고. 에러율 대시보드 데이터 제공
- **상수**: ERROR_HISTORY_SIZE = 200, SPIKE_THRESHOLD = 5.0, STATS_REPORT_INTERVAL = 6000
- **의존**: 없음

### 253. 자가 진단 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/health/TaskHealthChecker.java
- **작업**: 주기적으로 모든 서브시스템(관찰/태스크/학습/대화)의 정상 동작 확인. 상태 리포트 생성
- **상수**: DIAGNOSTIC_INTERVAL_TICKS = 6000, SUBSYSTEM_COUNT = 4, HEALTHY_THRESHOLD = 0.8
- **의존**: 모든 서브시스템

### 254. 예외 연쇄 방지 — 관찰→태스크
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/EnvironmentTaskGenerator.java
- **작업**: 관찰 시스템 예외가 태스크 시스템으로 전파되지 않도록 경계면에 try-catch. 빈 관찰 결과 시 안전한 기본 행동
- **상수**: BOUNDARY_CATCH_ENABLED = true, DEFAULT_TASK_ON_ERROR = "IDLE", ERROR_PROPAGATION_BLOCK = true
- **의존**: 없음

### 255. 예외 연쇄 방지 — 태스크→학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningSystemIntegrator.java
- **작업**: 태스크 결과 처리 중 학습 시스템 예외 발생 시 태스크 완료 처리에 영향 없도록 격리
- **상수**: LEARNING_ERROR_ISOLATE = true, SKIP_LEARNING_ON_ERROR = true, ERROR_LOG_DETAIL = true
- **의존**: 없음

### 256. 안전한 컬렉션 순회
- **파일**: src/main/java/dev/aicompanion/mod/task/scheduler/MultiTaskScheduler.java
- **작업**: 순회 중 ConcurrentModificationException 방지. 스냅샷 복사 후 순회, 또는 Iterator.remove() 사용
- **상수**: USE_SNAPSHOT_ITERATION = true, SNAPSHOT_MAX_SIZE = 100, CME_RECOVERY_ENABLED = true
- **의존**: 없음

### 257. 리소스 정리 보장 — AutoCloseable
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningDataExporter.java
- **작업**: 파일 I/O, 네트워크 연결 등의 리소스를 try-with-resources로 보장. finally 블록에서 정리
- **상수**: RESOURCE_CLEANUP_TIMEOUT_MS = 5000.0, MAX_OPEN_RESOURCES = 5, CLEANUP_ON_ERROR = true
- **의존**: 없음

### 258. 빌드 검증 에러 핸들링
- **파일**: src/main/java/dev/aicompanion/mod/build/validation/BuildValidationManager.java
- **작업**: 개별 검증기 실패 시 해당 항목만 "검증 불가"로 표시, 나머지 계속 실행. 전체 검증이 예외로 실패하지 않음
- **상수**: VALIDATOR_ERROR_SKIP = true, UNKNOWN_SCORE = -1.0, MIN_VALIDATORS_FOR_REPORT = 5
- **의존**: 없음

### 259. 네트워크 타임아웃 보호
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/CrossSessionPersistence.java
- **작업**: NBT/파일 읽기 쓰기에 타임아웃 설정. 느린 디스크 I/O가 메인 스레드를 블로킹하지 않도록 비동기 처리
- **상수**: IO_TIMEOUT_MS = 5000.0, ASYNC_IO_ENABLED = true, IO_RETRY_COUNT = 2
- **의존**: 없음

### 260. 최종 안전망 — 틱 루프 래퍼
- **파일**: src/main/java/dev/aicompanion/mod/task/TaskSystemManager.java
- **작업**: TaskSystemManager.tick()의 최외곽에 try-catch(Throwable) 배치. 어떤 예외든 전체 시스템 크래시 방지. 에러 로깅 후 다음 틱 계속
- **상수**: CATCH_THROWABLE = true, TICK_ERROR_LOG = true, SYSTEM_ALIVE_CHECK_INTERVAL = 200
- **의존**: 없음

---

## G. 학습 엔진 완성 (261-300)

### 261. LearningEngine 핵심 학습 루프 실체화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: tick()에서 최근 ActionOutcome 수집 → 패턴 추출 → 기존 패턴과 비교 → 새 패턴 저장/기존 갱신. 학습률 적용
- **상수**: LEARNING_TICK_INTERVAL = 100, BASE_LEARNING_RATE = 0.1, PATTERN_SIMILARITY_THRESHOLD = 0.8
- **의존**: ActionOutcome, SuccessPatternExtractor

### 262. ActionSequenceLearner 행동 시퀀스 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/ActionSequenceLearner.java
- **작업**: 연속된 행동 시퀀스(채굴→제련→제작)의 성공/실패 패턴 학습. 자주 성공하는 시퀀스를 추천 시퀀스로 등록
- **상수**: SEQUENCE_MAX_LENGTH = 10, MIN_OCCURRENCES_FOR_PATTERN = 3, SUCCESS_RATE_THRESHOLD = 0.7
- **의존**: ActionOutcome

### 263. FailurePatternAnalyzer 실패 패턴 분석
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/FailurePatternAnalyzer.java
- **작업**: 반복 실패하는 상황의 공통 요소(장비 부족, 체력 부족, 시간대, 바이옴) 추출. 실패 원인별 회피 전략 학습
- **상수**: FAILURE_HISTORY_SIZE = 50, PATTERN_MIN_OCCURRENCES = 3, ROOT_CAUSE_CONFIDENCE_THRESHOLD = 0.6
- **의존**: FailurePattern, FailureRootCauseAnalyzer

### 264. SuccessPatternExtractor 성공 패턴 추출
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/SuccessPatternExtractor.java
- **작업**: 성공한 태스크의 공통 조건(장비, 시간대, 접근 방향, 전략)을 패턴으로 추출. 미래 동일 태스크에 적용
- **상수**: SUCCESS_HISTORY_SIZE = 50, MIN_COMMON_FACTORS = 2, PATTERN_CONFIDENCE_THRESHOLD = 0.7
- **의존**: SuccessPattern

### 265. PatternGeneralizer 패턴 일반화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/PatternGeneralizer.java
- **작업**: 유사한 패턴을 추상화하여 일반 규칙 생성. "철 채굴 성공 조건" + "금 채굴 성공 조건" → "광석 채굴 일반 조건"
- **상수**: GENERALIZATION_THRESHOLD = 3, SIMILARITY_MIN = 0.6, MAX_GENERALIZED_PATTERNS = 50
- **의존**: GeneralizedPattern

### 266. ForgettingCurveSimulator 망각 곡선 시뮬레이터
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/ForgettingCurveSimulator.java
- **작업**: 사용되지 않는 학습 패턴의 신뢰도를 시간에 따라 감소. 에빙하우스 망각 곡선 적용. 강화 학습으로 감소 억제
- **상수**: FORGETTING_RATE = 0.01, REINFORCEMENT_BOOST = 0.3, MIN_CONFIDENCE_BEFORE_FORGET = 0.05
- **의존**: 없음

### 267. CompetencySelfAssessor 역량 자기 평가
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/CompetencySelfAssessor.java
- **작업**: 각 스킬(채굴/전투/건축/농업/거래) 영역의 현재 역량 수준 자가 평가. 성공률+효율성+속도 종합
- **상수**: SKILL_CATEGORIES = 10, COMPETENCY_HISTORY_SIZE = 30, MASTERY_THRESHOLD = 0.9
- **의존**: SkillLevelTracker

### 268. SkillLevelTracker 스킬 레벨 추적
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/SkillLevelTracker.java
- **작업**: 각 스킬의 경험치 축적, 레벨업 조건 확인, 레벨별 능력치 보정. 레벨업 시 알림
- **상수**: XP_PER_SUCCESS = 10.0, LEVEL_UP_MULTIPLIER = 1.5, MAX_SKILL_LEVEL = 100, BASE_XP_FOR_LEVEL = 100.0
- **의존**: 없음

### 269. SkillRegressionDetector 스킬 퇴행 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/SkillRegressionDetector.java
- **작업**: 이전에 잘 하던 태스크의 성공률이 하락하는 경우 감지. 퇴행 원인(장비 변경, 환경 변화) 분석
- **상수**: REGRESSION_WINDOW = 20, REGRESSION_DROP_THRESHOLD = 0.2, ALERT_ON_REGRESSION = true
- **의존**: SkillLevelTracker

### 270. SkillConfidenceCalculator 스킬 신뢰도 계산
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/SkillConfidenceCalculator.java
- **작업**: 각 스킬의 현재 신뢰도(얼마나 확실히 수행 가능한지) 계산. 샘플 수, 최근 결과, 일관성 기반
- **상수**: MIN_SAMPLES_FOR_CONFIDENCE = 5, RECENCY_WEIGHT = 0.6, CONSISTENCY_WEIGHT = 0.4
- **의존**: 없음

### 271. CombatStyleLearner 전투 스타일 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/CombatStyleLearner.java
- **작업**: 몹 타입별 최적 전투 스타일(근접/원거리/히트앤런) 학습. 성공률 기반 스타일 추천
- **상수**: STYLE_OPTIONS = 5, MIN_COMBAT_SAMPLES = 10, STYLE_SWITCH_THRESHOLD = 0.3
- **의존**: ActionOutcome

### 272. MiningEfficiencyLearner 채굴 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/MiningEfficiencyLearner.java
- **작업**: Y좌표별, 바이옴별 광석 발견 확률 학습. 최적 채굴 높이/방향 추천. 도구별 채굴 속도 기록
- **상수**: Y_LEVEL_BUCKETS = 10, BIOME_HISTORY_SIZE = 20, ORE_FIND_RATE_SMOOTHING = 0.3
- **의존**: 없음

### 273. BuildEfficiencyLearner 건축 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/BuildEfficiencyLearner.java
- **작업**: 건축 유형별 소요 시간, 자원 낭비율, 재작업 비율 학습. 효율적인 건축 순서 추천
- **상수**: BUILD_TYPE_CATEGORIES = 8, EFFICIENCY_HISTORY_SIZE = 20, WASTE_RATE_TARGET = 0.05
- **의존**: 없음

### 274. FarmEfficiencyLearner 농업 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/FarmEfficiencyLearner.java
- **작업**: 작물별 성장 시간, 수확량, 최적 심기 패턴 학습. 바이옴/날씨별 성장 보정 학습
- **상수**: CROP_TYPES = 10, GROWTH_SAMPLE_SIZE = 20, YIELD_OPTIMIZATION_TARGET = 0.9
- **의존**: 없음

### 275. GatheringEfficiencyLearner 수집 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/GatheringEfficiencyLearner.java
- **작업**: 자원 유형별 최적 수집 경로, 도구, 시간대 학습. 수집 속도(아이템/분) 추적 및 개선
- **상수**: RESOURCE_CATEGORIES = 15, ROUTE_HISTORY_SIZE = 10, SPEED_IMPROVEMENT_TARGET = 0.1
- **의존**: 없음

### 276. TradeEfficiencyLearner 거래 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/TradeEfficiencyLearner.java
- **작업**: 주민별 거래 이력, 최적 거래 순서, 이익률 학습. 가격 변동 패턴 인식
- **상수**: TRADE_HISTORY_SIZE = 50, PROFIT_SMOOTHING_FACTOR = 0.2, PRICE_PATTERN_MIN_SAMPLES = 10
- **의존**: 없음

### 277. BiomeStrategyLearner 바이옴 전략 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/BiomeStrategyLearner.java
- **작업**: 바이옴별 최적 행동 전략(사막=물 우선, 정글=전투 주의, 눈=보온) 학습. 바이옴 진입 시 전략 추천
- **상수**: BIOME_CATEGORIES = 15, STRATEGY_CONFIDENCE_MIN = 0.5, BIOME_ENTRY_DETECT_RANGE = 16.0
- **의존**: 없음

### 278. WeatherBehaviorLearner 날씨 행동 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/WeatherBehaviorLearner.java
- **작업**: 날씨 상태별 최적 행동(비=실내작업, 맑음=야외탐험, 천둥=피난) 학습. 날씨 전환 시 행동 추천
- **상수**: WEATHER_STATES = 4, BEHAVIOR_OPTIONS = 6, WEATHER_PATTERN_WINDOW = 10
- **의존**: 없음

### 279. EnvironmentalLearningTracker 환경 학습 추적
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/EnvironmentalLearningTracker.java
- **작업**: 시간대/날씨/바이옴/위치별 학습 데이터를 통합 관리. 환경 조건 조합별 최적 행동 맵 유지
- **상수**: ENVIRONMENT_COMBINATIONS = 100, MAP_MAX_SIZE = 500, UPDATE_INTERVAL_TICKS = 200
- **의존**: BiomeStrategyLearner, WeatherBehaviorLearner

### 280. CrossSessionPersistence 크로스세션 학습 지속
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/CrossSessionPersistence.java
- **작업**: 학습 데이터를 NBT로 직렬화하여 서버 재시작 후에도 유지. 저장/로드/마이그레이션 로직 구현
- **상수**: SAVE_INTERVAL_TICKS = 12000, NBT_KEY_PREFIX = "learning_", MAX_SERIALIZED_SIZE = 65536, DATA_VERSION = 1
- **의존**: NbtLearningSerializer

### 281. LearningRateAdapter 학습률 적응 조정
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningRateAdapter.java
- **작업**: 초기 학습(빠른 학습률) → 숙련(느린 학습률) 자동 조정. 새 패턴 발견 시 학습률 일시 상승
- **상수**: INITIAL_RATE = 0.3, MATURE_RATE = 0.05, NOVELTY_BOOST = 0.2, ADAPTATION_INTERVAL = 500
- **의존**: 없음

### 282. RewardReinforcer 보상 강화 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/RewardReinforcer.java
- **작업**: 플레이어의 긍정 피드백(칭찬, 보상)과 부정 피드백(꾸중, 취소)에 따른 행동 강화/약화. 피드백→패턴 신뢰도 조정
- **상수**: POSITIVE_REINFORCEMENT = 0.2, NEGATIVE_REINFORCEMENT = -0.15, FEEDBACK_DECAY = 0.01
- **의존**: 없음

### 283. PositiveFeedbackDetector 긍정 피드백 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/PositiveFeedbackDetector.java
- **작업**: 플레이어 행동에서 긍정 피드백 감지. 아이템 선물, 머리 쓰다듬기(사용 키), 칭찬 패턴 인식
- **상수**: GIFT_DETECT_RANGE = 3.0, PAT_DETECT_RANGE = 2.0, PRAISE_KEYWORDS_COUNT = 5
- **의존**: 없음

### 284. NegativeFeedbackDetector 부정 피드백 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/NegativeFeedbackDetector.java
- **작업**: 플레이어 행동에서 부정 피드백 감지. 태스크 반복 취소, "하지마" 패턴, 공격(피해) 등 인식
- **상수**: CANCEL_REPEAT_THRESHOLD = 3, NEGATIVE_KEYWORD_COUNT = 5, ATTACK_FEEDBACK_ENABLED = true
- **의존**: 없음

### 285. InstructionLearner 명령 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/InstructionLearner.java
- **작업**: 플레이어의 반복 명령 패턴 학습. "매일 아침 밀 수확해"같은 루틴 명령을 자동화 제안
- **상수**: INSTRUCTION_HISTORY_SIZE = 50, REPEAT_DETECT_THRESHOLD = 3, ROUTINE_CONFIDENCE_MIN = 0.8
- **의존**: 없음

### 286. ObservationalLearner 관찰 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/ObservationalLearner.java
- **작업**: 플레이어의 행동을 관찰하여 모방 학습. 플레이어가 반복하는 패턴(건축 순서, 전투 스타일) 기록 및 재현
- **상수**: OBSERVATION_RANGE = 16.0, MIN_OBSERVATIONS = 5, IMITATION_CONFIDENCE_THRESHOLD = 0.7
- **의존**: PlayerPatternTracker

### 287. PlayerPatternTracker 플레이어 패턴 추적
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/PlayerPatternTracker.java
- **작업**: 플레이어의 블록 배치/파괴 순서, 이동 패턴, 시간대별 활동을 추적하여 패턴 맵 생성
- **상수**: PATTERN_BUFFER_SIZE = 100, TRACK_INTERVAL_TICKS = 5, MAX_TRACKED_PATTERNS = 30
- **의존**: 없음

### 288. KnowledgeTransferEngine 지식 전이 엔진
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/KnowledgeTransferEngine.java
- **작업**: 한 영역(채굴)에서 학습한 지식을 관련 영역(건축 자원 수집)에 전이. 유사도 기반 전이율 결정
- **상수**: TRANSFER_SIMILARITY_THRESHOLD = 0.5, TRANSFER_RATE = 0.3, MAX_TRANSFER_PER_TICK = 5
- **의존**: SkillCategoryGrouper

### 289. TrialAndErrorLearner 시행착오 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/TrialAndErrorLearner.java
- **작업**: 새로운 상황에서 다양한 접근 시도 후 최적 방법 학습. 탐색(exploration) vs 활용(exploitation) 균형
- **상수**: EXPLORATION_RATE = 0.2, EXPLOITATION_THRESHOLD = 0.7, MAX_TRIALS_PER_SITUATION = 5
- **의존**: 없음

### 290. DailyLearningSummaryV2 일일 학습 요약 V2
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/DailyLearningSummaryV2.java
- **작업**: 하루 동안의 학습 성과 요약. 새 패턴 수, 스킬 향상, 실패 감소율, 효율 개선 등 보고
- **상수**: SUMMARY_INTERVAL_TICKS = 24000, TOP_IMPROVEMENTS = 5, REPORT_MAX_ITEMS = 10
- **의존**: LearningEngine

### 291. WeeklyLearningReport 주간 학습 리포트
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/WeeklyLearningReport.java
- **작업**: 7일 단위 학습 추세 분석. 성장 그래프 데이터, 약점 영역, 추천 학습 방향 생성
- **상수**: WEEKLY_TICKS = 168000, TREND_ANALYSIS_POINTS = 7, WEAKNESS_THRESHOLD = 0.4
- **의존**: DailyLearningSummaryV2

### 292. LearningMilestoneNotifier 학습 마일스톤 알림
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningMilestoneNotifier.java
- **작업**: 학습 이정표(첫 100% 성공 태스크, 스킬 레벨업, 새 전략 발견) 달성 시 플레이어에게 알림
- **상수**: MILESTONE_CHECK_INTERVAL = 600, MAX_MILESTONES_PER_DAY = 5, CELEBRATION_DURATION_TICKS = 60
- **의존**: SkillLevelTracker, LearningMilestone

### 293. PlateauDetector 학습 정체기 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/PlateauDetector.java
- **작업**: 스킬 향상이 멈춘 정체기 감지. 정체기 시 새로운 학습 전략(다른 접근, 난이도 변경) 추천
- **상수**: PLATEAU_WINDOW_SIZE = 20, PLATEAU_VARIANCE_THRESHOLD = 0.02, STRATEGY_CHANGE_ON_PLATEAU = true
- **의존**: SkillLevelTracker

### 294. AdaptiveDifficultyTuner 적응형 난이도 조정
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/AdaptiveDifficultyTuner.java
- **작업**: 동반자의 현재 역량에 맞는 태스크 난이도 자동 조정. 너무 쉬운 태스크는 도전적으로, 너무 어려운 태스크는 쉽게
- **상수**: EASY_SUCCESS_RATE = 0.95, HARD_SUCCESS_RATE = 0.3, OPTIMAL_SUCCESS_RATE = 0.7, ADJUSTMENT_STEP = 0.1
- **의존**: CompetencySelfAssessor

### 295. LearningContextProvider 학습 문맥 제공
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningContextProvider.java
- **작업**: 학습 시스템이 참조할 현재 문맥(바이옴, 시간대, 장비, 체력, 주변 환경) 수집. 구조화된 문맥 객체 제공
- **상수**: CONTEXT_UPDATE_INTERVAL = 20, CONTEXT_FIELDS = 15, CONTEXT_CACHE_TTL = 50
- **의존**: observation 패키지

### 296. LearningHealthChecker 학습 시스템 건강 검사
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningHealthChecker.java
- **작업**: 학습 데이터 무결성 검사. 손상된 패턴 제거, 과적합 감지, 메모리 사용량 확인
- **상수**: HEALTH_CHECK_INTERVAL = 6000, CORRUPTION_THRESHOLD = 0.01, OVERFITTING_VARIANCE = 0.05
- **의존**: LearningEngine

### 297. LearningDataCompressorV2 학습 데이터 압축 V2
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningDataCompressorV2.java
- **작업**: 유사 패턴 병합, 낮은 신뢰도 패턴 제거, 오래된 데이터 요약으로 압축. 데이터 크기 50% 이하 유지
- **상수**: COMPRESSION_TARGET_RATIO = 0.5, MERGE_SIMILARITY = 0.9, MIN_CONFIDENCE_KEEP = 0.1
- **의존**: PatternGeneralizer

### 298. LearningPriorityAdjuster 학습 우선순위 조정
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningPriorityAdjuster.java
- **작업**: 플레이어가 자주 요청하는 태스크 유형의 학습 우선순위 상향. 불필요한 영역 학습 축소
- **상수**: PRIORITY_BOOST_PER_REQUEST = 0.05, PRIORITY_DECAY_RATE = 0.01, MAX_PRIORITY = 1.0, MIN_PRIORITY = 0.1
- **의존**: 없음

### 299. LearningResetController 학습 리셋 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningResetController.java
- **작업**: 플레이어 요청 시 전체/부분 학습 데이터 리셋. 리셋 확인 절차, 백업 생성, 기본 학습 상태 복원
- **상수**: RESET_CONFIRMATION_TIMEOUT = 600, BACKUP_BEFORE_RESET = true, DEFAULT_PATTERNS_COUNT = 10
- **의존**: LearningDataBackup

### 300. LearningSystemIntegrator 학습 시스템 통합자
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningSystemIntegrator.java
- **작업**: 모든 학습 서브시스템(패턴/스킬/피드백/크로스세션)을 통합 관리. tick()에서 각 서브시스템 순차 실행, 데이터 동기화
- **상수**: INTEGRATOR_TICK_INTERVAL = 20, SUBSYSTEM_COUNT = 12, SYNC_INTERVAL = 100
- **의존**: 모든 learning 서브시스템
