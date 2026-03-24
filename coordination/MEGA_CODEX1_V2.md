# CODEX1 메가 지시서 V2 (001-300)

## 절대 규칙
1. 질문하지 마라. 2. RegistryLexicon 키워드 금지. 3. 자연어 문자열 금지.
4. 5개마다 빌드: GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*
6. 하드코딩 금지. 7. 멈추지 마라. 8. 에러 시 TODO 남기고 다음.

## V1과의 차이: V1은 기반 클래스 생성. V2는 실제 연동+심화.

---

## A. 멀티플레이어 대화 실제 연동 (001-040)

### 001. PlayerConversationHistory → AsyncDialogueOrchestrator 연결
- 파일: dialogue/AsyncDialogueOrchestrator.java
- 대화 처리 시 PlayerConversationHistory에 턴 추가
- 테스트: 대화 후 히스토리 크기 증가

### 002. 대화 히스토리 → AgentContextBuilder 포함
- 파일: agent/AgentContextBuilder.java
- "conversation_history" 필드에 최근 3턴 포함
- 테스트: JSON에 conversation_history 존재

### 003. 플레이어 선호 아이템 학습 기록
- 파일: relationship/PlayerPreferenceTracker.java (신규)
- 플레이어가 자주 요청하는 아이템 top3 추적
- 테스트: 3회 요청 → top1 등록

### 004. 플레이어 선호 → AgentContextBuilder 포함
### 005. 오랜만 반응 (lastInteraction > 6000틱)
### 006. 선물 감지 (플레이어가 아이템 드랍 → 동료 줍기)
### 007. 선물 → trust +3 연동
### 008. 닉네임 축약 (familiarity > 60일 때)
### 009. NicknameGenerator → 실제 호칭 적용
### 010. 다중 플레이어 동시 대화 큐
### 011-020. 대화 문맥 참조, 감정 공유, 플레이어별 말투 조절 등 10개
### 021-040. 대화 다양성 (인사/성공/실패/발견/위험 각 4가지 변형) 20개

## B. NLU 실제 연동 (041-090)

### 041. CompoundCommandSplitter → TaskQueue에 2개 태스크 등록
### 042. NegationDetector → 현재 태스크 중단 트리거
### 043. ContextReferenceResolver → lastAction/lastLocation 실제 참조
### 044. UrgencyLevel → TaskPriority HIGH/NORMAL/LOW 매핑
### 045. QuestionDetector → 자동 상태보고 발행
### 046. EmotionKeyword → RelationshipState.onPlayerPraise/onPlayerCriticism 연동
### 047. RepeatCommandDetector → 짜증 감정 전이 (3회 반복 → SAD)
### 048. TimeExpressionParser → 태스크 타임아웃 설정
### 049. DirectionExpressionParser → move_to 방향 연동
### 050. "배고파" → 음식 찾기 자발적 제안
### 051-060. 간접 명령 10가지 패턴 구현
### 061-070. 복합 의도 해석 10가지
### 071-080. 조건부 명령 실제 등록 10가지
### 081-090. 문맥 기반 응답 생성 10가지

## C. 음성 실제 연동 (091-150)

### 091. VoiceEmotionToneMapper → OpenAiTextToSpeechProvider 실제 연동
### 092. VoiceCombatCallout → CombatCalloutController 연결
### 093. VoiceIdleMumble → IdleBehaviorController 연결 (BORED 시 발화)
### 094. VoiceGreetingSelector → PlayerProximityReactor 연결 (돌아올 때 인사)
### 095. 음성 큐 VoicePriorityQueue 실제 적용
### 096. 전투 시작 음성 실제 출력
### 097. 전투 승리 음성 실제 출력
### 098. 위험 경고 음성 실제 출력
### 099. 독백 실제 출력 (300틱마다)
### 100. 발견 보고 음성 실제 출력
### 101-120. 감정별 음성 변형 20가지 실제 적용
### 121-140. 상황별 대사 20가지 실제 트리거
### 141-150. 음성 캐싱/중복방지/타임아웃 10가지

## D. 전투 AI 심화 연동 (151-210)

### 151. EmotionState AFRAID → CombatMode DEFENSIVE 자동 전환
### 152. PersonalityType BRAVE → 전투 진입 딜레이 0
### 153. PersonalityType CAUTIOUS → 전투 진입 딜레이 60틱
### 154. confidence > 0.7 → 적극적 공격
### 155. confidence < 0.3 → 후퇴 임계값 상향
### 156-170. 몹별 특수 전략 15가지 실제 구현
### 171-180. 팀 전투 패턴 10가지
### 181-190. 전투 지형 활용 10가지
### 191-200. 전투 통계/경험/학습 10가지
### 201-210. 전투 후 행동 (회복/수거/보고) 10가지

## E. 감정/개성 심화 (211-260)

### 211-230. 감정 전이 세분화 규칙 20가지
### 231-240. 감정 강도 시스템 10가지
### 241-250. 개성 성장 실제 구현 10가지
### 251-260. 개성별 자율 행동 결정 10가지

## F. 관계 심화 (261-300)

### 261-270. 관계 이벤트 → MemorySystem 기록 10가지
### 271-280. 관계 레벨별 행동 변화 10가지
### 281-290. 관계 마일스톤 실제 알림 10가지
### 291-300. 관계 → LLM 컨텍스트 반영 확장 10가지

---

## 체크리스트

- [ ] 001. PlayerConversationHistory → AsyncDialogueOrchestrator 연결
- [ ] 002. 대화 히스토리 → AgentContextBuilder
... (300개 — 위 섹션의 모든 태스크)
- [ ] 300. 관계 → LLM 컨텍스트 반영 확장 #10
- [ ] 빌드 통과
- [ ] STATE.md 업데이트
