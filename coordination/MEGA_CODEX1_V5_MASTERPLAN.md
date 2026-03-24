# CODEX1 메가 지시서 V5 — 최고 수준 패스파인딩 + 시야 리얼리즘 + 명령 우선 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거") ❌ static final String[]={...}. 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V5 핵심 원칙
- **플레이어 명령 최우선**: 어떤 상황(전투/대화/자율행동)이든 플레이어 명령 감지 시 현재 작업 즉시 중단 → "알겠어" 응답 → 명령 실행. "잠깐만" 금지.
- **시야 리얼리즘**: canSee() 필터 없이 적/엔티티 감지 금지. 벽 뒤 적 모름. X-ray 제거.
- **소리 기반 감지**: 시야 밖 = 소리로만. 방향 추정 ±30도. 정확한 위치 모름.
- **텔레포트 제거**: StuckRecovery 텔레포트 금지. 실제 이동만.

---

## 메가 체크리스트
- [ ] A-001 ~ A-030: 플레이어 명령 즉시 중단
- [ ] B-031 ~ B-060: 시야 기반 전투
- [ ] C-061 ~ C-090: 소리 기반 감지
- [ ] D-091 ~ D-120: 전투 중 시야 활용
- [ ] E-121 ~ E-160: 음성/대화 자연스러움
- [ ] F-161 ~ F-200: 관계 기반 행동 변화

---

## A. 플레이어 명령 즉시 중단 (001-030)

### 001. CombatController — 플레이어 명령 감지 훅
- **파일**: combat/CombatController.java
- **작업**: tick() 시작부에 PlayerCommandDetector.hasPendingCommand(companion) 체크. true면 즉시 disengageCombat() 호출 후 return.
- **상수**: 없음
- **의존**: PlayerCommandDetector (CODEX3)

### 002. CombatController — disengageCombat() 메서드
- **파일**: combat/CombatController.java
- **작업**: 현재 타겟 해제, 공격 쿨다운 리셋, 전투 상태 false 전환, 무기 집어넣기. 전투 상태를 savedCombatState에 저장 (나중에 재개 가능).
- **상수**: 없음
- **의존**: 001

### 003. CombatController — 전투 재개 판단
- **파일**: combat/CombatController.java
- **작업**: 명령 완료 후 resumeCombatIfNeeded() — savedCombatState 존재 + 적이 아직 근처(16블록) + canSee(적) → 전투 재개. 아니면 상태 클리어.
- **상수**: `COMBAT_RESUME_RANGE = 16.0`
- **의존**: 002

### 004. CombatController — 전투 중 응답 코드 발송
- **파일**: combat/CombatController.java
- **작업**: disengageCombat() 호출 시 ResponseTemplateLoader.get("command_acknowledge_combat") 응답. 전투 중단 + 명령 수락 알림.
- **상수**: 없음
- **의존**: 002

### 005. DialogueController — 대화 중 명령 감지
- **파일**: dialogue/DialogueController.java
- **작업**: processDialogue() 시작부에 PlayerCommandDetector.hasPendingCommand() 체크. 진행 중인 대화 즉시 중단, 새 명령으로 전환.
- **상수**: 없음
- **의존**: PlayerCommandDetector (CODEX3)

### 006. DialogueController — 대화 중단 상태 저장
- **파일**: dialogue/DialogueController.java
- **작업**: interruptDialogue() — 현재 대화 컨텍스트를 savedDialogueContext에 저장. 대화 상대 NPC ID, 진행도 보존.
- **상수**: 없음
- **의존**: 005

### 007. DialogueController — 대화 재개 판단
- **파일**: dialogue/DialogueController.java
- **작업**: resumeDialogueIfNeeded() — savedDialogueContext 존재 + NPC 아직 근처(8블록) → 대화 재개 제안. 아니면 컨텍스트 클리어.
- **상수**: `DIALOGUE_RESUME_RANGE = 8.0`
- **의존**: 006

### 008. ConversationInterruptHandler — 즉시 중단 강제
- **파일**: dialogue/ConversationInterruptHandler.java
- **작업**: interruptNow() 호출 시 현재 LLM 응답 생성 중이면 취소. awaitingResponse 플래그 false. 명령 큐에 새 명령 push.
- **상수**: 없음
- **의존**: 없음

### 009. ConversationInterruptHandler — 자율 대화 중단
- **파일**: dialogue/ConversationInterruptHandler.java
- **작업**: ProactiveDialogueTrigger가 말하는 중에 플레이어 명령 감지 시 자율 대화 즉시 중단. proactiveDialogueActive 플래그 체크 후 리셋.
- **상수**: 없음
- **의존**: ProactiveDialogueTrigger

### 010. EmotionController — 명령 수신 시 감정 반영
- **파일**: ai/emotion/EmotionController.java
- **작업**: onPlayerCommand() — 플레이어 명령 수신 시 현재 감정 상태와 무관하게 NEUTRAL 이상으로 복귀. AFRAID/ANGRY 상태에서도 명령 수행 가능.
- **상수**: `COMMAND_EMOTION_FLOOR = EmotionState.NEUTRAL`
- **의존**: 없음

### 011. CombatController — 다중 적 전투 중 명령 우선
- **파일**: combat/CombatController.java
- **작업**: 다중 적 전투(MultiTargetStrategy 활성) 중에도 플레이어 명령 시 모든 타겟 해제 + 전투 완전 중단. 부분 중단 금지.
- **상수**: 없음
- **의존**: 001, 002

### 012. CombatController — 보스 전투 중 명령 처리
- **파일**: combat/CombatController.java
- **작업**: 위더/엔더드래곤 등 보스 전투 중에도 플레이어 명령 시 즉시 후퇴 + 명령 실행. 보스 전투 예외 없음.
- **상수**: 없음
- **의존**: 001, 002

### 013. VoiceController — 음성 명령 즉시 처리
- **파일**: voice/VoiceController.java
- **작업**: STT 결과 수신 시 isPlayerCommand() 판별. 명령이면 즉시 CommandPriority.IMMEDIATE로 큐 삽입. 일반 대화보다 우선.
- **상수**: `VOICE_COMMAND_PRIORITY = CommandPriority.IMMEDIATE`
- **의존**: 없음

### 014. VoiceController — 음성 인식 중 텍스트 명령 공존
- **파일**: voice/VoiceController.java
- **작업**: STT 처리 중에도 텍스트 채팅 명령 수신 가능. 텍스트 명령이 먼저 도착하면 STT 결과 무시하고 텍스트 명령 실행.
- **상수**: 없음
- **의존**: 013

### 015. RelationshipController — 명령 거부 금지
- **파일**: relationship/RelationshipController.java
- **작업**: 관계 레벨이 낮아도(STRANGER/ACQUAINTANCE) 플레이어 명령 거부 금지. 말투만 차이. shouldRefuseCommand() 항상 false 반환.
- **상수**: 없음
- **의존**: 없음

### 016. PersonalityController — 성격별 명령 반응 속도
- **파일**: ai/personality/PersonalityController.java
- **작업**: FREEBIRD 성격이어도 명령 지연 금지. 모든 성격에서 명령 수신 → 0틱 지연 실행. getCommandDelay() 항상 0 반환.
- **상수**: `COMMAND_DELAY_TICKS = 0`
- **의존**: 없음

### 017. CombatController — 전투 중단 시 안전 후퇴
- **파일**: combat/CombatController.java
- **작업**: disengageCombat() 후 적이 근접(5블록 이내)이면 2블록 후퇴 후 명령 실행. 적에게 등 돌리고 맞는 것 방지.
- **상수**: `SAFE_RETREAT_DIST = 2.0`, `ENEMY_CLOSE_DIST = 5.0`
- **의존**: 002

### 018. DialogueController — NPC 거래 중 명령 처리
- **파일**: dialogue/DialogueController.java
- **작업**: 주민과 거래 화면 열려 있는 중에 명령 수신 시 거래 화면 닫기 + 명령 실행. 거래 진행 중 아이템은 롤백.
- **상수**: 없음
- **의존**: 005

### 019. EmotionController — 명령 중단 시 감정 변화
- **파일**: ai/emotion/EmotionController.java
- **작업**: 자율 행동 중 명령으로 중단될 때 감정 페널티 없음. 이전에 HAPPY였으면 HAPPY 유지. 명령 수행은 긍정 이벤트 취급.
- **상수**: 없음
- **의존**: 010

### 020. CombatController — 플레이어 향해 이동 시작
- **파일**: combat/CombatController.java
- **작업**: disengageCombat() 후 companion.getNavigation().startMovingTo(owner) 호출. 명령 수행 전 플레이어에게 접근.
- **상수**: 없음
- **의존**: 002

### 021. VoiceController — 명령 응답 즉시 TTS
- **파일**: voice/VoiceController.java
- **작업**: 명령 수락 시 ResponseTemplateLoader.get("command_acknowledge") 텍스트를 TTS로 즉시 재생. 다른 TTS 큐보다 우선.
- **상수**: 없음
- **의존**: 013

### 022. CombatController — 팀 전투 중 명령 분기
- **파일**: combat/CombatController.java
- **작업**: 팀 전투(TeamCombatStrategy 활성) 중 플레이어 명령 시 동료만 전투 이탈. 팀원 상태는 유지. 팀 역할 해제.
- **상수**: 없음
- **의존**: 001, 011

### 023. DialogueController — LLM 응답 생성 중 중단
- **파일**: dialogue/DialogueController.java
- **작업**: AgentLoop에 LLM 요청 보낸 후 응답 대기 중 플레이어 명령 도착 시 LLM 응답 무시. pendingLLMResponse 취소 플래그 설정.
- **상수**: 없음
- **의존**: 005

### 024. RelationshipController — 명령 수행 시 신뢰도 변화
- **파일**: relationship/RelationshipController.java
- **작업**: 플레이어 명령 성공적 수행 시 cooperation += 0.5. 명령 즉시 응답 시 familiarity += 0.2. 관계 성장 기회.
- **상수**: `COMMAND_COOPERATION_BONUS = 0.5`, `COMMAND_FAMILIARITY_BONUS = 0.2`
- **의존**: 없음

### 025. CombatController — 방어 중 명령 처리
- **파일**: combat/CombatController.java
- **작업**: 방패 들고 방어 중에도 명령 감지 시 방패 해제 + 전투 중단 + 명령 실행. 방어 상태가 명령을 블록하지 않음.
- **상수**: 없음
- **의존**: 001

### 026. VoiceController — 명령 큐 정리
- **파일**: voice/VoiceController.java
- **작업**: 새 명령 수신 시 이전 미처리 명령 큐 정리. 가장 최근 명령만 실행. 오래된 명령(5초+) 자동 폐기.
- **상수**: `COMMAND_EXPIRE_TICKS = 100`
- **의존**: 013

### 027. EmotionController — 연속 명령 스트레스 방지
- **파일**: ai/emotion/EmotionController.java
- **작업**: 30초 내 5회 이상 명령 중단 시에도 감정 페널티 없음. 스트레스 축적 로직에서 플레이어 명령은 제외.
- **상수**: `COMMAND_STRESS_EXEMPT = true`
- **의존**: 010

### 028. CombatController — 크리퍼 폭발 위험 시 명령 + 회피 동시
- **파일**: combat/CombatController.java
- **작업**: 크리퍼 쉬익 소리 중 명령 수신 시 회피 우선 → 안전 거리 확보 후 명령 실행. 유일한 "명령 지연" 예외 (생존).
- **상수**: `CREEPER_SAFE_DIST = 5.0`
- **의존**: 001, 017

### 029. DialogueController — 명령 완료 후 컨텍스트 복원
- **파일**: dialogue/DialogueController.java
- **작업**: 명령 완료 후 savedDialogueContext 존재 시 "아까 얘기하던 건데" 식으로 대화 재개 제안. ResponseTemplateLoader.get("dialogue_resume_offer").
- **상수**: 없음
- **의존**: 006, 007

### 030. CombatController — 명령 중단 통계 기록
- **파일**: combat/CombatController.java
- **작업**: 전투 중 명령 중단 횟수 통계 기록. combatInterruptCount 필드. 너무 잦으면(5회+/분) 전투 자동 참여 레벨 하향 제안.
- **상수**: `INTERRUPT_THRESHOLD_PER_MIN = 5`
- **의존**: 001

---

## B. 시야 기반 전투 (031-060)

### 031. CombatController — canSee() 필터 추가
- **파일**: combat/CombatController.java
- **작업**: 적 스캔 로직에서 getOtherEntities() 결과에 companion.canSee(entity) 필터 추가. canSee() false인 엔티티는 타겟 목록에서 제외.
- **상수**: 없음
- **의존**: 없음

### 032. CombatController — 벽 뒤 적 감지 제거
- **파일**: combat/CombatController.java
- **작업**: 기존 반경 기반 적 스캔에서 레이캐스트 통과 못하는 엔티티 제거. world.raycast() 사용하여 시야 확인.
- **상수**: 없음
- **의존**: 031

### 033. CombatController — 시야 범위 상수 정의
- **파일**: combat/CombatController.java
- **작업**: COMBAT_SIGHT_RANGE = 24.0, COMBAT_FOV = 120.0 (전방 시야각). 이 범위 밖 적은 무시.
- **상수**: `COMBAT_SIGHT_RANGE = 24.0`, `COMBAT_FOV_DEGREES = 120.0`
- **의존**: 없음

### 034. CombatController — 시야각 체크 유틸
- **파일**: combat/CombatController.java
- **작업**: isInFieldOfView(Entity target) — companion의 yaw 기준 ±60도 내에 target이 있는지 각도 계산. atan2로 방향 비교.
- **상수**: 없음
- **의존**: 033

### 035. CombatController — 시야 밖 피격 시 회전
- **파일**: combat/CombatController.java
- **작업**: onDamaged(DamageSource source) — 공격자가 시야 밖이면 공격 방향으로 companion.setYaw() 회전. 회전 후 canSee() 재확인.
- **상수**: `TURN_SPEED_DEGREES = 90.0`
- **의존**: 034

### 036. CombatController — 피격 후 적 탐색
- **파일**: combat/CombatController.java
- **작업**: 시야 밖에서 피격 후 회전 → canSee(attacker) true면 즉시 전투 진입. false면 소리 방향으로 경계 모드 3초.
- **상수**: `ALERT_AFTER_HIT_TICKS = 60`
- **의존**: 035

### 037. CombatController — 원거리 공격 시야 체크
- **파일**: combat/CombatController.java
- **작업**: 활/크로스보우 사격 시 canSee(target) 필수 확인. 벽 뒤로 화살 낭비 방지. 시야 없으면 사격 보류.
- **상수**: 없음
- **의존**: 031

### 038. CombatController — 적 소실 처리
- **파일**: combat/CombatController.java
- **작업**: 추적 중 적이 canSee() false로 전환 → lastKnownPosition 저장. 마지막 위치로 이동 시작.
- **상수**: 없음
- **의존**: 031

### 039. CombatController — 소실 적 탐색 타임아웃
- **파일**: combat/CombatController.java
- **작업**: lastKnownPosition 도달 후 5초간 주변 탐색. canSee()로 재발견 못하면 전투 포기 + "놓쳤다" 응답.
- **상수**: `LOST_TARGET_SEARCH_TICKS = 100`, `LOST_TARGET_SEARCH_RADIUS = 8.0`
- **의존**: 038

### 040. CombatController — 다중 적 시야 필터
- **파일**: combat/CombatController.java
- **작업**: MultiTargetStrategy에서 적 우선순위 계산 시 canSee() true인 적에게 +50 우선순위 보너스. 보이는 적 우선 공격.
- **상수**: `VISIBLE_TARGET_BONUS = 50`
- **의존**: 031, 034

### 041. CombatController — 어둠 속 전투 패널티
- **파일**: combat/CombatController.java
- **작업**: 주변 밝기 4 이하 시 시야 범위 50% 감소. 횃불/야간투시 있으면 정상. getLightLevel() 체크.
- **상수**: `DARK_LIGHT_THRESHOLD = 4`, `DARK_SIGHT_MULTIPLIER = 0.5`
- **의존**: 033

### 042. CombatController — 투명 적 처리
- **파일**: combat/CombatController.java
- **작업**: 투명 포션 효과 있는 적은 canSee() 통과해도 시야 범위 절반으로 감지. StatusEffects.INVISIBILITY 체크.
- **상수**: `INVISIBLE_SIGHT_MULTIPLIER = 0.5`
- **의존**: 031

### 043. CombatController — 적 뒤에서 접근 감지
- **파일**: combat/CombatController.java
- **작업**: 적이 companion 뒤(시야각 밖)에서 접근 시 5블록 이내까지 모름. 소리 감지만 가능 (C 섹션 연동).
- **상수**: `BEHIND_DETECT_DIST = 5.0`
- **의존**: 034

### 044. CombatController — 전투 시작 시 시야 확인
- **파일**: combat/CombatController.java
- **작업**: engageCombat(target) 호출 시 canSee(target) 필수. false면 전투 진입 거부. 소리 기반 경계만 유지.
- **상수**: 없음
- **의존**: 031

### 045. CombatController — 시야 복원 후 전투 재진입
- **파일**: combat/CombatController.java
- **작업**: 경계 모드 중 적이 다시 시야에 들어오면 자동 전투 재진입. alertTarget 필드와 canSee() 매칭.
- **상수**: 없음
- **의존**: 036, 044

### 046. CombatController — 벽 모서리 적 부분 노출
- **파일**: combat/CombatController.java
- **작업**: 적이 벽 모서리에서 부분 노출 시 canSee() true. 히트박스 중심 레이캐스트 + 눈높이 레이캐스트 둘 다 확인.
- **상수**: 없음
- **의존**: 032

### 047. CombatController — 수중 시야 제한
- **파일**: combat/CombatController.java
- **작업**: companion이 수중에 있으면 시야 범위 8블록으로 제한. 수중 호흡 인챈트 있으면 12블록.
- **상수**: `UNDERWATER_SIGHT_RANGE = 8.0`, `UNDERWATER_RESPIRATION_RANGE = 12.0`
- **의존**: 033

### 048. CombatController — 네더 안개 시야 제한
- **파일**: combat/CombatController.java
- **작업**: 네더 차원에서 시야 범위 16블록으로 제한. 소울샌드 밸리에서 12블록.
- **상수**: `NETHER_SIGHT_RANGE = 16.0`, `SOUL_SAND_SIGHT_RANGE = 12.0`
- **의존**: 033

### 049. CombatController — 엔더맨 시선 회피
- **파일**: combat/CombatController.java
- **작업**: 엔더맨 감지 시 canSee() 체크는 하되 자동 공격 안 함. 플레이어 명령 있을 때만 공격. 시선 피하기 로직.
- **상수**: 없음
- **의존**: 031

### 050. CombatController — 화살 궤적 시야 체크
- **파일**: combat/CombatController.java
- **작업**: 원거리 공격 시 사격 경로에 블록 장애물 없는지 레이캐스트 확인. 장애물 있으면 위치 이동 후 사격.
- **상수**: 없음
- **의존**: 037

### 051. CombatController — 폭발 시야 무관 감지
- **파일**: combat/CombatController.java
- **작업**: TNT/크리퍼 폭발은 시야 무관하게 16블록 내 감지. 폭발 소리 이벤트 기반. 시야 예외 처리.
- **상수**: `EXPLOSION_DETECT_RANGE = 16.0`
- **의존**: 없음

### 052. CombatController — 방패 방향 시야 연동
- **파일**: combat/CombatController.java
- **작업**: 방패 방어 시 companion이 바라보는 방향으로만 방어 유효. 뒤에서 공격 시 방패 무효.
- **상수**: `SHIELD_FOV_DEGREES = 90.0`
- **의존**: 034

### 053. CombatController — 전투 중 주기적 시야 재스캔
- **파일**: combat/CombatController.java
- **작업**: 전투 중 매 20틱마다 시야 내 적 목록 갱신. 새 적 진입/기존 적 소실 업데이트.
- **상수**: `COMBAT_RESCAN_INTERVAL = 20`
- **의존**: 031, 040

### 054. CombatController — 적 머리 위 화살 감지
- **파일**: combat/CombatController.java
- **작업**: 화살/트라이던트 날아오는 것 감지 (ProjectileEntity). canSee() 가능하면 회피 시도.
- **상수**: `PROJECTILE_DETECT_RANGE = 16.0`
- **의존**: 031

### 055. CombatController — 크리퍼 시각적 감지
- **파일**: combat/CombatController.java
- **작업**: 크리퍼는 시야 내에서만 감지. 벽 뒤 크리퍼 쉬익 소리는 소리 감지(C섹션)로만 처리. canSee() 기반.
- **상수**: 없음
- **의존**: 031

### 056. CombatController — 스켈레톤 화살 방향 감지
- **파일**: combat/CombatController.java
- **작업**: 화살에 맞았을 때 DamageSource에서 공격자 방향 추출. 시야 밖이면 그 방향으로 회전.
- **상수**: 없음
- **의존**: 035

### 057. CombatController — 위더 스켈레톤 경고
- **파일**: combat/CombatController.java
- **작업**: 위더 스켈레톤 시야 내 감지 시 위더 효과 경고. ResponseTemplateLoader.get("wither_skeleton_warning").
- **상수**: 없음
- **의존**: 031

### 058. CombatController — 전투 종료 시 시야 스캔
- **파일**: combat/CombatController.java
- **작업**: 모든 타겟 처치 후 360도 시야 스캔 (2초간 천천히 회전). 추가 적 없으면 전투 종료 확정.
- **상수**: `POST_COMBAT_SCAN_TICKS = 40`
- **의존**: 034

### 059. CombatController — 갑옷 장착 적 위협도 시각 판단
- **파일**: combat/CombatController.java
- **작업**: canSee(적) true일 때 적의 장비 확인. 다이아/네더라이트 갑옷 적은 위협도 +30. 전략 선택에 반영.
- **상수**: `HEAVY_ARMOR_THREAT_BONUS = 30`
- **의존**: 031

### 060. CombatController — 좀비 무리 시야 카운트
- **파일**: combat/CombatController.java
- **작업**: 시야 내 동일 적 타입 3마리 이상 → "많다" 판정. 후퇴 or 플레이어 근처 유지 전략 전환.
- **상수**: `MOB_SWARM_THRESHOLD = 3`
- **의존**: 031, 034

---

## C. 소리 기반 감지 (061-090)

### 061. CombatController — SoundDetector 연동
- **파일**: combat/CombatController.java
- **작업**: SoundDetectionSystem.getRecentSounds() 결과를 전투 판단에 활용. 시야 밖 소리 → 경계 모드 전환.
- **상수**: 없음
- **의존**: SoundDetectionSystem (CODEX3 observation/*)

### 062. CombatController — 소리 방향 추정
- **파일**: combat/CombatController.java
- **작업**: 소리 이벤트에서 방향 추출. 정확도 ±30도 랜덤 오프셋 추가. estimateSoundDirection(SoundEvent) → yaw 값 반환.
- **상수**: `SOUND_DIRECTION_ACCURACY = 30.0`
- **의존**: 061

### 063. CombatController — 소리 방향으로 회전
- **파일**: combat/CombatController.java
- **작업**: 경계 모드에서 추정된 소리 방향으로 companion.setYaw() 설정. 부드러운 회전 (5틱에 걸쳐).
- **상수**: `SOUND_TURN_TICKS = 5`
- **의존**: 062

### 064. CombatController — 몹 발소리 감지
- **파일**: combat/CombatController.java
- **작업**: 좀비/스켈레톤 등 발소리 감지 시 "뭔가 있는 것 같은데?" 경계 상태. ResponseTemplateLoader.get("sound_alert_footstep").
- **상수**: `FOOTSTEP_DETECT_RANGE = 12.0`
- **의존**: 061

### 065. CombatController — 크리퍼 쉬익 소리 즉시 반응
- **파일**: combat/CombatController.java
- **작업**: 크리퍼 점화 소리(entity.creeper.primed) 감지 시 시야 무관 즉시 반대 방향 5블록 도주. 생존 최우선.
- **상수**: `CREEPER_FUSE_FLEE_DIST = 5.0`
- **의존**: 062

### 066. CombatController — 폭발 소리 반응
- **파일**: combat/CombatController.java
- **작업**: 폭발 소리 감지 시 소리 방향 경계 + "폭발이다!" 응답. ResponseTemplateLoader.get("sound_alert_explosion").
- **상수**: `EXPLOSION_ALERT_RANGE = 24.0`
- **의존**: 062

### 067. CombatController — 벽 뒤 발소리 강도
- **파일**: combat/CombatController.java
- **작업**: 벽 뒤 소리는 볼륨 50% 감쇠. 블록 수에 따라 감쇠 증가. 3블록 벽 → 거의 안 들림.
- **상수**: `WALL_SOUND_ATTENUATION = 0.5`, `MAX_WALL_BLOCKS = 3`
- **의존**: 061

### 068. CombatController — 화살 착탄 소리 감지
- **파일**: combat/CombatController.java
- **작업**: 근처 블록에 화살 박히는 소리 감지 → 사격 방향 추정 → 경계.
- **상수**: `ARROW_IMPACT_DETECT_RANGE = 16.0`
- **의존**: 062

### 069. CombatController — 적 사망 소리 감지
- **파일**: combat/CombatController.java
- **작업**: 시야 밖에서 적 사망 소리 감지 → 전투 종료 가능성 판단. 경계 레벨 하향.
- **상수**: 없음
- **의존**: 061

### 070. CombatController — 엔더맨 텔레포트 소리
- **파일**: combat/CombatController.java
- **작업**: 엔더맨 텔레포트 소리 감지 → 360도 경계. 어디서 나타날지 모름.
- **상수**: 없음
- **의존**: 062

### 071. CombatController — 가스트 화염구 소리
- **파일**: combat/CombatController.java
- **작업**: 가스트 발사 소리 감지 → 위쪽 확인 + 회피 준비. 네더 전용 반응.
- **상수**: `GHAST_DETECT_RANGE = 32.0`
- **의존**: 062

### 072. CombatController — 소리 기반 적 수 추정
- **파일**: combat/CombatController.java
- **작업**: 여러 방향에서 발소리 → 다수 적 추정. estimateEnemyCount(List<SoundEvent>) — 방향 클러스터링으로 추정.
- **상수**: `DIRECTION_CLUSTER_ANGLE = 30.0`
- **의존**: 061, 062

### 073. CombatController — 경계 모드 타이머
- **파일**: combat/CombatController.java
- **작업**: 소리 감지 후 alertModeTicks 카운터. 10초간 경계. 추가 소리 시 리셋. 타임아웃 시 정상 복귀.
- **상수**: `ALERT_MODE_DURATION_TICKS = 200`
- **의존**: 061

### 074. CombatController — 경계 모드 행동
- **파일**: combat/CombatController.java
- **작업**: 경계 모드 중: 이동 속도 60%, 무기 꺼내기, 소리 방향 주시. 전투 준비 상태.
- **상수**: `ALERT_SPEED_MULTIPLIER = 0.6`
- **의존**: 073

### 075. CombatController — 소리 + 시야 복합 판단
- **파일**: combat/CombatController.java
- **작업**: 소리로 경계 → 시야 확인 → 적 발견 시 즉시 전투. 소리 없이 시야만으로도 전투. 두 시스템 OR 조건.
- **상수**: 없음
- **의존**: 031, 061

### 076. CombatController — 문 열리는 소리 감지
- **파일**: combat/CombatController.java
- **작업**: 나무문 열리는 소리 → 경미한 경계. 철문 열리는 소리 → 중간 경계. 야간에만 활성.
- **상수**: 없음
- **의존**: 061

### 077. CombatController — 블레이즈 화염 소리
- **파일**: combat/CombatController.java
- **작업**: 블레이즈 화염 발사 소리 감지 → 방패 올리기 or 회피. 네더 요새 전용.
- **상수**: 없음
- **의존**: 062

### 078. DialogueController — 소리 감지 시 대화 반응
- **파일**: dialogue/DialogueController.java
- **작업**: 경계 모드 진입 시 ResponseTemplateLoader.get("sound_alert_generic") 응답. "뭔가 소리가 났어" 계열.
- **상수**: 없음
- **의존**: 073

### 079. DialogueController — 위험 소리 시 긴급 경고
- **파일**: dialogue/DialogueController.java
- **작업**: 크리퍼/폭발 소리 감지 시 즉시 경고 대사. 다른 대화 중이어도 끊고 경고. ResponseTemplateLoader.get("danger_sound_warning").
- **상수**: 없음
- **의존**: 065, 066

### 080. CombatController — 소리 기억 (최근 10개)
- **파일**: combat/CombatController.java
- **작업**: recentSoundEvents 큐 (최대 10개). 30초 지난 소리 자동 제거. 패턴 분석용 (같은 방향 반복 → 확신도 증가).
- **상수**: `MAX_RECENT_SOUNDS = 10`, `SOUND_MEMORY_TICKS = 600`
- **의존**: 061

### 081. CombatController — 소리 확신도 시스템
- **파일**: combat/CombatController.java
- **작업**: 같은 방향 소리 3회 → 확신도 HIGH (적극 탐색). 1회 → LOW (경계만). getSoundConfidence(direction) 반환.
- **상수**: `HIGH_CONFIDENCE_COUNT = 3`, `LOW_CONFIDENCE_COUNT = 1`
- **의존**: 080

### 082. CombatController — 높은 확신도 시 접근
- **파일**: combat/CombatController.java
- **작업**: 확신도 HIGH면 소리 방향으로 천천히 접근. 시야에 적 들어오면 전투. 10블록 접근 후 없으면 포기.
- **상수**: `SOUND_APPROACH_MAX_DIST = 10.0`
- **의존**: 081

### 083. CombatController — 지하 소리 감지
- **파일**: combat/CombatController.java
- **작업**: 발 아래 2블록 이내 소리 → "아래에 뭔가 있어" 경계. 수직 소리 감지 추가.
- **상수**: `VERTICAL_SOUND_DETECT = 2`
- **의존**: 061

### 084. EmotionController — 소리 감지 시 감정 변화
- **파일**: ai/emotion/EmotionController.java
- **작업**: 위험 소리 감지 → AFRAID 쪽으로 이동 (강도 0.3). 전투 준비 시 ALERT/FOCUSED 상태.
- **상수**: `SOUND_FEAR_INTENSITY = 0.3`
- **의존**: 073

### 085. CombatController — 위더 소환 소리 감지
- **파일**: combat/CombatController.java
- **작업**: 위더 소환 소리 감지 → 최고 경계 + 즉시 20블록 후퇴. 긴급 대응.
- **상수**: `WITHER_FLEE_DIST = 20.0`
- **의존**: 061

### 086. VoiceController — 소리 감지 중 음성 억제
- **파일**: voice/VoiceController.java
- **작업**: 경계 모드 중 동료 자체 음성(TTS) 볼륨 낮춤. 속삭임 모드. 적에게 발각 방지 RP.
- **상수**: `WHISPER_VOLUME = 0.3`
- **의존**: 073

### 087. CombatController — 소리 없는 적 (뱅/쉬커)
- **파일**: combat/CombatController.java
- **작업**: 쉬커/실버피시 등 소리 적은 몹은 소리 감지 거의 불가. 시야 의존도 높음.
- **상수**: 없음
- **의존**: 061

### 088. CombatController — 팬텀 날갯짓 소리
- **파일**: combat/CombatController.java
- **작업**: 팬텀 날갯짓 소리 감지 → 위쪽 확인. 밤하늘 경계. ResponseTemplateLoader.get("phantom_sound_alert").
- **상수**: 없음
- **의존**: 062

### 089. CombatController — 소리 감지 비활성화 조건
- **파일**: combat/CombatController.java
- **작업**: companion이 수중이면 소리 감지 90% 감소. 채굴 중이면 자체 소리로 인해 50% 감소.
- **상수**: `UNDERWATER_SOUND_PENALTY = 0.9`, `MINING_SOUND_PENALTY = 0.5`
- **의존**: 061

### 090. CombatController — 소리 감지 레벨 보고
- **파일**: combat/CombatController.java
- **작업**: 디버그/통계용 현재 소리 감지 상태 요약. getSoundStatus() → "조용함" / "경계(N방향)" / "위험감지" 코드 반환.
- **상수**: 없음
- **의존**: 061, 073, 081

---

## D. 전투 중 시야 활용 (091-120)

### 091. CombatController — 보이는 적 우선 타겟팅
- **파일**: combat/CombatController.java
- **작업**: selectTarget() 로직 수정. canSee() true인 적 중 가장 가까운 적 우선. 보이지 않는 적은 타겟 후보에서 제외.
- **상수**: 없음
- **의존**: 031, 034

### 092. CombatController — 적 벽 뒤 사라짐 추적
- **파일**: combat/CombatController.java
- **작업**: 타겟이 canSee() false 전환 시 lastSeenPosition + lastSeenTick 저장. 해당 위치로 navigation 시작.
- **상수**: 없음
- **의존**: 038

### 093. CombatController — 마지막 위치 도달 후 판단
- **파일**: combat/CombatController.java
- **작업**: lastSeenPosition 3블록 이내 도달 후 5초 탐색. canSee() 재확인. 못 찾으면 전투 해제 + "어디 갔지?" 응답.
- **상수**: `LAST_SEEN_ARRIVE_DIST = 3.0`, `SEARCH_TIMEOUT_TICKS = 100`
- **의존**: 039, 092

### 094. CombatController — 적 재발견 전투 복귀
- **파일**: combat/CombatController.java
- **작업**: 탐색 중 적이 다시 시야에 들어오면 즉시 전투 재진입. 새 타겟 위치로 업데이트.
- **상수**: 없음
- **의존**: 093

### 095. CombatController — 여러 적 시야 전환
- **파일**: combat/CombatController.java
- **작업**: 다중 적 전투 시 현재 타겟이 시야 밖으로 가면 시야 내 다른 적으로 즉시 전환. 시야 밖 적 추적보다 시야 내 적 우선.
- **상수**: 없음
- **의존**: 040, 091

### 096. CombatController — 시야 기반 위협 평가
- **파일**: combat/CombatController.java
- **작업**: 시야 내 적들의 위협도 실시간 계산. 거리 + 무기 + 체력 + 수. 가장 위협적인 적 우선.
- **상수**: 없음
- **의존**: 059, 091

### 097. CombatController — 시야 내 아군 인식
- **파일**: combat/CombatController.java
- **작업**: 시야 내 플레이어/아군 위치 파악. 아군 방향으로 공격 억제 (오인사격 방지). 아군 2블록 이내 범위공격 자제.
- **상수**: `FRIENDLY_FIRE_DIST = 2.0`
- **의존**: 034

### 098. CombatController — 시야 기반 도주 경로
- **파일**: combat/CombatController.java
- **작업**: 후퇴 시 시야 내 적이 없는 방향으로 도주. 적이 있는 방향 회피. 후퇴 방향 벡터 계산.
- **상수**: 없음
- **의존**: 034, 091

### 099. CombatController — 좁은 공간 전투 시야
- **파일**: combat/CombatController.java
- **작업**: 1블록 폭 통로에서 전투 시 전방만 확인. 후방 완전 사각. 소리 의존도 높아짐.
- **상수**: 없음
- **의존**: 034

### 100. CombatController — 고지대 시야 이점
- **파일**: combat/CombatController.java
- **작업**: companion이 적보다 3블록+ 높으면 시야 범위 20% 증가. 내려다보기 이점.
- **상수**: `HEIGHT_ADVANTAGE_BLOCKS = 3`, `HEIGHT_SIGHT_BONUS = 1.2`
- **의존**: 033

### 101. CombatController — 적 은신 감지
- **파일**: combat/CombatController.java
- **작업**: 적이 1블록 높이 뒤에 숨으면 canSee() false. 접근해야만 발견. 웅크린 적도 낮은 시선으로 확인 필요.
- **상수**: 없음
- **의존**: 032

### 102. CombatController — 전투 중 시야 회전 최적화
- **파일**: combat/CombatController.java
- **작업**: 전투 중 소리 방향으로만 회전. 불필요한 360도 스캔 금지. 성능 최적화.
- **상수**: 없음
- **의존**: 063, 091

### 103. CombatController — 연기/파티클 시야 방해
- **파일**: combat/CombatController.java
- **작업**: 캠프파이어 연기/소환사 파티클 근처에서 시야 제한 없음 (MC에서 시야 차단 안 함). 단, 역할극으로 "잘 안 보여" 대사 가능.
- **상수**: 없음
- **의존**: 034

### 104. CombatController — 시야 범위 밖 플레이어 지원 불가 알림
- **파일**: combat/CombatController.java
- **작업**: 플레이어가 전투 중인데 companion 시야 밖이면 "보이지 않아서 도울 수 없어" 알림. 플레이어 방향으로 이동 시작.
- **상수**: 없음
- **의존**: 031, 034

### 105. CombatController — 적 공격 패턴 시각적 관찰
- **파일**: combat/CombatController.java
- **작업**: canSee(적) 상태에서만 적 공격 패턴 학습. 시야 밖 적의 패턴은 모름. 관찰 기반 적응 전투.
- **상수**: 없음
- **의존**: 031

### 106. CombatController — 적 체력 바 시각적 확인
- **파일**: combat/CombatController.java
- **작업**: canSee(적) true일 때만 적 체력 상태 확인 가능. 시야 밖 적 체력 모름. 전략 수정에 활용.
- **상수**: 없음
- **의존**: 031

### 107. CombatController — 시야 내 드롭 아이템 인지
- **파일**: combat/CombatController.java
- **작업**: 전투 중 적 처치 후 드롭 아이템 시야 내에서만 인지. 전투 끝나면 드롭 위치로 이동해서 수집.
- **상수**: 없음
- **의존**: 034

### 108. CombatController — 밤 야외 전투 시야
- **파일**: combat/CombatController.java
- **작업**: 밤 야외 시야 범위 기본값 유지 (달빛). 단, 지하/실내 밝기 4 이하면 감소. 야간 야외는 정상.
- **상수**: 없음
- **의존**: 041

### 109. CombatController — 타겟 전환 시 시야 확인
- **파일**: combat/CombatController.java
- **작업**: 수동 타겟 전환(플레이어 명령) 시에도 canSee() 확인. 보이지 않으면 "안 보여" 응답 + 방향 이동.
- **상수**: 없음
- **의존**: 031

### 110. CombatController — 연속 추적 시 시야 유지
- **파일**: combat/CombatController.java
- **작업**: 적 추적 중 canSee() 매 10틱 체크. 자연 지형으로 시야 끊기면 경로 재계산해서 시야 유지 시도.
- **상수**: `CHASE_SIGHT_CHECK_INTERVAL = 10`
- **의존**: 031, 092

### 111. DialogueController — 전투 시야 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어 질문 "뭐 보여?" 시 시야 내 적 목록 보고. canSee() 기반. 벽 뒤 적은 보고 안 함.
- **상수**: 없음
- **의존**: 031, 034

### 112. CombatController — 시야 기반 원거리 전환
- **파일**: combat/CombatController.java
- **작업**: 적이 시야 내 + 원거리(12블록+)면 활 사용. 근거리(4블록-)면 근접 무기. 시야 밖이면 무기 전환 안 함.
- **상수**: `RANGED_THRESHOLD = 12.0`, `MELEE_THRESHOLD = 4.0`
- **의존**: 031

### 113. CombatController — 시야 밖 적 기억 유지 시간
- **파일**: combat/CombatController.java
- **작업**: 적이 시야 밖으로 간 후 30초간 기억 유지. 30초 후 적 존재 잊음. 기억 중엔 경계 유지.
- **상수**: `ENEMY_MEMORY_DURATION_TICKS = 600`
- **의존**: 092

### 114. CombatController — 시야 기반 전투 자동 참여
- **파일**: combat/CombatController.java
- **작업**: 자율 모드에서 시야 내 적대몹 감지 시 자동 전투 참여. 자율 레벨 2 이상. canSee() 필수.
- **상수**: `AUTO_COMBAT_AUTONOMY_LEVEL = 2`
- **의존**: 031

### 115. CombatController — 플레이어 피격 시각적 감지
- **파일**: combat/CombatController.java
- **작업**: canSee(owner) + owner HP 감소 감지 → 자동 지원. 시야 밖이면 플레이어 "도와줘" 명령 필요.
- **상수**: 없음
- **의존**: 031, 034

### 116. CombatController — 시야 기반 포지셔닝
- **파일**: combat/CombatController.java
- **작업**: 전투 중 시야 내 적 수에 따라 위치 조정. 적이 여러 방향이면 벽 등지기. 한 방향이면 측면 유지.
- **상수**: 없음
- **의존**: 040, 091

### 117. CombatController — 적 스폰 시각적 감지
- **파일**: combat/CombatController.java
- **작업**: 몹 스포너에서 적 스폰 시 시야 내에서만 감지. 벽 뒤 스포너 적 모름. 스포너 파괴는 시야 내에서만.
- **상수**: 없음
- **의존**: 031

### 118. CombatController — 전투 중 환경 시야 활용
- **파일**: combat/CombatController.java
- **작업**: 시야 내 용암/절벽/물 확인하여 적을 그쪽으로 유도 전략. 시야 밖 환경은 모름.
- **상수**: 없음
- **의존**: 034

### 119. CombatController — 시야 기반 도움 요청
- **파일**: combat/CombatController.java
- **작업**: 시야 내 적 5마리 이상 or HP 30% 이하 → 플레이어에게 도움 요청. ResponseTemplateLoader.get("combat_help_request").
- **상수**: `HELP_REQUEST_ENEMY_COUNT = 5`, `HELP_REQUEST_HP_THRESHOLD = 0.3`
- **의존**: 031, 060

### 120. CombatController — 시야 통계 기록
- **파일**: combat/CombatController.java
- **작업**: 전투 종료 시 시야 관련 통계 기록. 시야 내 처치 수, 시야 밖 피격 수, 소리 감지 횟수. 학습 시스템 연동.
- **상수**: 없음
- **의존**: 031, 061

---

## E. 음성/대화 자연스러움 (121-160)

### 121. DialogueController — 전투 중 짧은 외침 추가
- **파일**: dialogue/DialogueController.java
- **작업**: 전투 중 대사 3초 이내 짧은 문장만. ResponseTemplateLoader.get("combat_shout_*") 키 10종. "조심해!", "뒤에!", "잡았다!" 등.
- **상수**: `COMBAT_SHOUT_MAX_LENGTH = 10`
- **의존**: 없음

### 122. DialogueController — 발견 보고 다양화
- **파일**: dialogue/DialogueController.java
- **작업**: 적/자원/구조물 발견 시 보고 대사 다양화. 같은 상황에도 5개 이상 변형. ResponseTemplateLoader.get("discovery_report_*").
- **상수**: 없음
- **의존**: 없음

### 123. DialogueController — 위험 경고 톤 차등
- **파일**: dialogue/DialogueController.java
- **작업**: 위험 수준별 경고 톤 차등. 낮음(발소리) → 평온한 경고. 중간(적 발견) → 긴장. 높음(크리퍼 근접) → 급박.
- **상수**: 없음
- **의존**: 없음

### 124. VoiceController — 전투 TTS 속도 증가
- **파일**: voice/VoiceController.java
- **작업**: 전투 중 TTS speed 1.3배. 급박한 상황 반영. 비전투 시 1.0배 복귀.
- **상수**: `COMBAT_TTS_SPEED = 1.3`
- **의존**: 없음

### 125. VoiceController — 경계 TTS 톤 변경
- **파일**: voice/VoiceController.java
- **작업**: 경계 모드 시 TTS 톤 낮추기. 속삭임 느낌. speed 0.9, volume 0.5.
- **상수**: `ALERT_TTS_SPEED = 0.9`, `ALERT_TTS_VOLUME = 0.5`
- **의존**: 073

### 126. DialogueController — 상황 인지 인사
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어 접근 시 상황에 맞는 인사. 전투 후 → "힘들었다". 채굴 중 → "아 왔어?" 밤 → "어두운데 조심해".
- **상수**: 없음
- **의존**: 없음

### 127. DialogueController — 감정별 추임새
- **파일**: dialogue/DialogueController.java
- **작업**: 행동 중 감정에 따른 추임새. HAPPY → 콧노래(텍스트), TIRED → 한숨, AFRAID → 긴장 헛기침.
- **상수**: 없음
- **의존**: EmotionController

### 128. DialogueController — 피격 반응 다양화
- **파일**: dialogue/DialogueController.java
- **작업**: 피격 시 반응 10종 변형. "아야!", "아프다!", "어디서!" 등. ResponseTemplateLoader.get("hurt_reaction_*").
- **상수**: 없음
- **의존**: 없음

### 129. DialogueController — 처치 반응 다양화
- **파일**: dialogue/DialogueController.java
- **작업**: 적 처치 시 반응 10종 변형. 몹 종류별 특수 반응 포함. "크리퍼 잡았다!", "스켈레톤 처리!" 등.
- **상수**: 없음
- **의존**: 없음

### 130. DialogueController — 채굴 중 발견 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 광석 발견 시 보고 변형 추가. 다이아 → 흥분, 석탄 → 담담, 레드스톤 → 보통. 광석별 톤 차이.
- **상수**: 없음
- **의존**: 없음

### 131. DialogueController — 길찾기 실패 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 경로 탐색 실패 시 보고 대사 추가. "길이 막혔어", "돌아가야 할 것 같아", "못 가겠어" 변형.
- **상수**: 없음
- **의존**: 없음

### 132. DialogueController — 이동 중 상황 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 장거리 이동 중 30초마다 상황 보고. "거의 다 왔어", "아직 멀어", "절반 정도 왔어" 등.
- **상수**: `TRAVEL_REPORT_INTERVAL_TICKS = 600`
- **의존**: 없음

### 133. DialogueController — 위험 회피 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 용암/절벽 회피 시 "위험해서 돌아갔어", "용암이 있어서 우회할게" 등 자연 보고.
- **상수**: 없음
- **의존**: 없음

### 134. DialogueController — 인벤 가득 참 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 인벤토리 가득 차면 "인벤이 꽉 찼어", "더 못 들겠어" 등 자연스러운 보고 + 정리 제안.
- **상수**: 없음
- **의존**: 없음

### 135. DialogueController — 도구 내구도 경고
- **파일**: dialogue/DialogueController.java
- **작업**: 사용 중 도구 내구도 10% 이하 시 경고. "곡괭이 거의 다 닳았어" 등. ResponseTemplateLoader.get("tool_durability_warning").
- **상수**: `DURABILITY_WARNING_THRESHOLD = 0.1`
- **의존**: 없음

### 136. DialogueController — 체력 상태 자발적 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 체력 50% 이하 시 "좀 다쳤어", 25% 이하 시 "위험해, 치료가 필요해" 자발적 보고.
- **상수**: `HP_REPORT_THRESHOLD_MID = 0.5`, `HP_REPORT_THRESHOLD_LOW = 0.25`
- **의존**: 없음

### 137. DialogueController — 배고픔 보고
- **파일**: dialogue/DialogueController.java
- **작업**: 허기 6 이하 시 "배고파" 보고. 음식 인벤에 있으면 자동 섭취 제안.
- **상수**: `HUNGER_REPORT_THRESHOLD = 6`
- **의존**: 없음

### 138. VoiceController — 감정별 TTS 파라미터 매핑 확장
- **파일**: voice/VoiceController.java
- **작업**: AFRAID → 떨리는 톤 (speed 1.1, pitch high). ANGRY → 강한 톤 (speed 1.0, pitch low). HAPPY → 밝은 톤. 8감정 전부 매핑.
- **상수**: 없음
- **의존**: EmotionController

### 139. DialogueController — 밤 공포 대화
- **파일**: dialogue/DialogueController.java
- **작업**: 밤 야외에서 AFRAID 감정 시 "무서워", "빨리 들어가자" 등 공포 대사. 성격별 강도 다름.
- **상수**: 없음
- **의존**: 084

### 140. DialogueController — 성공 축하 대사
- **파일**: dialogue/DialogueController.java
- **작업**: 임무 완료 시 축하 대사 변형 추가. "다 했다!", "해냈어!", "완료!" 등. ResponseTemplateLoader.get("task_complete_*").
- **상수**: 없음
- **의존**: 없음

### 141. DialogueController — 실패 위로 대사
- **파일**: dialogue/DialogueController.java
- **작업**: 임무 실패 시 "다음에 다시 하자", "아쉽다", "괜찮아" 등 대사. 관계 레벨별 톤 차이.
- **상수**: 없음
- **의존**: 없음

### 142. DialogueController — 플레이어 칭찬 반응
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어가 "잘했어", "고마워" 등 말하면 감사/기쁨 반응. 관계도 +1. ResponseTemplateLoader.get("praise_reaction_*").
- **상수**: 없음
- **의존**: 없음

### 143. DialogueController — 플레이어 꾸중 반응
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어가 "왜 그래", "하지 마" 등 말하면 반성/사과 반응. ResponseTemplateLoader.get("scold_reaction_*").
- **상수**: 없음
- **의존**: 없음

### 144. DialogueController — 독백 시스템
- **파일**: dialogue/DialogueController.java
- **작업**: 혼자 작업 중(플레이어 20블록+) 가끔 독백. "이거 좋은 거 같은데...", "흠..." 등. 플레이어 가까이 오면 중단.
- **상수**: `MONOLOGUE_DIST = 20.0`, `MONOLOGUE_INTERVAL_TICKS = 2400`
- **의존**: 없음

### 145. DialogueController — 날씨 반응 대화
- **파일**: dialogue/DialogueController.java
- **작업**: 비 시작 → "비 온다", 천둥 → "무섭다", 맑음 복귀 → "날씨 좋아졌다". 변형 5종씩.
- **상수**: 없음
- **의존**: 없음

### 146. DialogueController — 바이옴 반응 대화
- **파일**: dialogue/DialogueController.java
- **작업**: 새 바이옴 진입 시 반응. 사막 → "덥다", 눈 → "춥다", 정글 → "울창하다" 등. 바이옴별 대사.
- **상수**: 없음
- **의존**: 없음

### 147. DialogueController — 귀환 중 대화
- **파일**: dialogue/DialogueController.java
- **작업**: 집으로 귀환 중 "집에 가자", "오늘 힘들었다", "내일은 뭐 하지?" 등 귀환 대사.
- **상수**: 없음
- **의존**: 없음

### 148. DialogueController — 아이템 획득 반응
- **파일**: dialogue/DialogueController.java
- **작업**: 좋은 아이템 획득 시 "오 좋다!", 필요없는 아이템 시 "이건 별로네" 등 아이템 가치별 반응.
- **상수**: 없음
- **의존**: 없음

### 149. DialogueController — 건축 감상 대사
- **파일**: dialogue/DialogueController.java
- **작업**: 건축 완료 후 감상 대사. "괜찮은데?", "잘 지은 것 같아", "여기 살고 싶다" 등 변형.
- **상수**: 없음
- **의존**: 없음

### 150. DialogueController — 동물 발견 반응
- **파일**: dialogue/DialogueController.java
- **작업**: 동물 발견 시 반응. 고양이 → "귀엽다", 늑대 → "길들일까?", 판다 → "신기하다" 등.
- **상수**: 없음
- **의존**: 없음

### 151. DialogueController — 플레이어 사망 반응
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어 사망 시 슬픈 반응 + 리스폰 후 위로. ResponseTemplateLoader.get("player_death_reaction_*").
- **상수**: 없음
- **의존**: 없음

### 152. DialogueController — 동료 부활 후 대화
- **파일**: dialogue/DialogueController.java
- **작업**: 데이터칩으로 부활 후 "어... 여기가 어디지?", "아까 뭐가 있었는데..." 등 혼란 + 기억 복구 대화.
- **상수**: 없음
- **의존**: 없음

### 153. VoiceController — 긴급 상황 TTS 우선순위
- **파일**: voice/VoiceController.java
- **작업**: 위험 경고 TTS는 다른 모든 TTS 큐보다 우선. 진행 중 TTS 중단하고 경고 재생.
- **상수**: 없음
- **의존**: 없음

### 154. DialogueController — 연속 대화 컨텍스트 유지
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어와 연속 대화 시 이전 대화 주제 기억. "아까 말한 건데" 식 이어가기. 최근 5개 대화 주제 캐시.
- **상수**: `CONVERSATION_CONTEXT_SIZE = 5`
- **의존**: 없음

### 155. DialogueController — 질문 이해 못함 응답
- **파일**: dialogue/DialogueController.java
- **작업**: NLU 해석 실패 시 "무슨 말인지 모르겠어", "다시 말해줘" 등 자연스러운 응답. LLM 폴백 전 규칙 응답.
- **상수**: 없음
- **의존**: 없음

### 156. DialogueController — 장시간 무대화 후 인사
- **파일**: dialogue/DialogueController.java
- **작업**: 10분 이상 대화 없다가 플레이어 접근 시 "오랜만이다", "어디 갔다 왔어?" 등 인사.
- **상수**: `LONG_SILENCE_TICKS = 12000`
- **의존**: 없음

### 157. DialogueController — 대화 빈도 자동 조절
- **파일**: dialogue/DialogueController.java
- **작업**: 플레이어가 대화에 반응 없으면 대화 빈도 서서히 감소. 반응하면 증가. adaptiveDialogueFrequency 필드.
- **상수**: `FREQUENCY_DECAY = 0.95`, `FREQUENCY_BOOST = 1.1`
- **의존**: 없음

### 158. VoiceController — STT 결과 자연어 보정
- **파일**: voice/VoiceController.java
- **작업**: STT 결과에서 "어", "음", "그" 등 필러 워드 제거. 명령 해석 정확도 향상.
- **상수**: 없음
- **의존**: 없음

### 159. DialogueController — 명령 확인 응답 다양화
- **파일**: dialogue/DialogueController.java
- **작업**: "알겠어" 외에 "오케이", "그래", "바로 할게", "알았어" 등 10종 변형. 랜덤 선택.
- **상수**: 없음
- **의존**: 없음

### 160. DialogueController — 대화 톤 일관성 유지
- **파일**: dialogue/DialogueController.java
- **작업**: 동일 대화 세션 내 감정 톤 급변 방지. 이전 톤에서 점진적 전환. 자연스러운 대화 흐름 유지.
- **상수**: 없음
- **의존**: EmotionController

---

## F. 관계 기반 행동 변화 (161-200)

### 161. RelationshipController — 신뢰도별 자율성 레벨 매핑
- **파일**: relationship/RelationshipController.java
- **작업**: trust 0-30 → 자율성 0 (명령만), 30-60 → 자율성 1 (기본 자율), 60-80 → 자율성 2 (제안+실행), 80+ → 자율성 3 (독립 판단).
- **상수**: `TRUST_LEVEL_1 = 30`, `TRUST_LEVEL_2 = 60`, `TRUST_LEVEL_3 = 80`
- **의존**: 없음

### 162. RelationshipController — 낮은 신뢰 시 확인 요청
- **파일**: relationship/RelationshipController.java
- **작업**: trust 30 이하에서 자율 행동 전 플레이어에게 확인. "이거 해도 돼?" 식 질문. ResponseTemplateLoader.get("permission_request_*").
- **상수**: 없음
- **의존**: 161

### 163. RelationshipController — 높은 신뢰 시 자율 실행
- **파일**: relationship/RelationshipController.java
- **작업**: trust 80 이상에서 자율 행동 확인 없이 실행. 실행 후 보고만. "다이아 캐고 있을게" 식.
- **상수**: 없음
- **의존**: 161

### 164. RelationshipController — 관계 레벨별 말투 톤 코드
- **파일**: relationship/RelationshipController.java
- **작업**: getDialogueTone() — STRANGER → "formal", ACQUAINTANCE → "polite", FRIEND → "casual", BEST_FRIEND → "intimate". 톤 코드 반환.
- **상수**: 없음
- **의존**: 없음

### 165. DialogueController — 말투 톤 적용
- **파일**: dialogue/DialogueController.java
- **작업**: ResponseTemplateLoader.get(key + "_" + tone) 로 관계별 변형 로드. formal/polite/casual/intimate 접미어.
- **상수**: 없음
- **의존**: 164

### 166. RelationshipController — STRANGER 행동 제한
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER 레벨에서 자발적 대화 금지. 명령 응답만. 자율 행동 최소한. 농담/장난 금지.
- **상수**: 없음
- **의존**: 161

### 167. RelationshipController — ACQUAINTANCE 행동
- **파일**: relationship/RelationshipController.java
- **작업**: ACQUAINTANCE에서 기본 자발적 대화 허용. 위험 경고, 상태 보고. 농담은 가끔.
- **상수**: 없음
- **의존**: 161

### 168. RelationshipController — FRIEND 행동
- **파일**: relationship/RelationshipController.java
- **작업**: FRIEND에서 자발적 대화 활발. 농담/장난 허용. 의견 제시. "이거 하면 안 될까?" 식 제안.
- **상수**: 없음
- **의존**: 161

### 169. RelationshipController — BEST_FRIEND 행동
- **파일**: relationship/RelationshipController.java
- **작업**: BEST_FRIEND에서 최대 자율성. 독립 판단. 반농담. 진심 대화. "너 요즘 맨날 채굴만 하는데 힘들지 않아?" 식.
- **상수**: 없음
- **의존**: 161

### 170. RelationshipController — 전투 중 관계별 태도
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 자기 보호 우선. FRIEND → 플레이어 보호. BEST_FRIEND → 위험해도 플레이어 방어. getCombatLoyalty() 반환.
- **상수**: 없음
- **의존**: 161

### 171. RelationshipController — 관계 성장 이벤트 추가
- **파일**: relationship/RelationshipController.java
- **작업**: 함께 전투 → cooperation +2. 함께 건축 → familiarity +1. 대화 10회 → trust +1. 이벤트별 성장 매핑.
- **상수**: `COMBAT_COOP_BONUS = 2.0`, `BUILD_FAM_BONUS = 1.0`, `CHAT_TRUST_BONUS = 1.0`
- **의존**: 없음

### 172. RelationshipController — 관계 하락 이벤트
- **파일**: relationship/RelationshipController.java
- **작업**: 플레이어가 공격 → trust -10. 무시(명령 안 함 30분) → familiarity -1. 위험에 방치 → trust -5.
- **상수**: `ATTACK_TRUST_PENALTY = -10.0`, `IGNORE_FAM_PENALTY = -1.0`, `ABANDON_TRUST_PENALTY = -5.0`
- **의존**: 없음

### 173. RelationshipController — 레벨 업 알림
- **파일**: relationship/RelationshipController.java
- **작업**: 관계 레벨 상승 시 특별 대사. "우리 이제 꽤 친해진 것 같아" 등. ResponseTemplateLoader.get("relationship_levelup_*").
- **상수**: 없음
- **의존**: 없음

### 174. RelationshipController — 레벨 다운 경고
- **파일**: relationship/RelationshipController.java
- **작업**: 관계 레벨 하락 시 경고. "요즘 좀 서먹한 것 같아..." 등. ResponseTemplateLoader.get("relationship_leveldown_*").
- **상수**: 없음
- **의존**: 없음

### 175. PersonalityController — 관계+성격 복합 행동
- **파일**: ai/personality/PersonalityController.java
- **작업**: PLAYFUL + FRIEND → 장난 빈도 최대. QUIET + STRANGER → 거의 무반응. 성격×관계 매트릭스 적용.
- **상수**: 없음
- **의존**: 161, 164

### 176. RelationshipController — 선물 수용도
- **파일**: relationship/RelationshipController.java
- **작업**: 플레이어가 아이템 줄 때 관계별 반응. STRANGER → 경계. FRIEND → 감사. BEST_FRIEND → 당연시.
- **상수**: 없음
- **의존**: 164

### 177. RelationshipController — 따라가기 거리 관계별 조절
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 5블록 거리 유지. FRIEND → 3블록. BEST_FRIEND → 2블록 (밀착 따라다님). getFollowDistance() 반환.
- **상수**: `STRANGER_FOLLOW_DIST = 5.0`, `FRIEND_FOLLOW_DIST = 3.0`, `BEST_FRIEND_FOLLOW_DIST = 2.0`
- **의존**: 없음

### 178. RelationshipController — 위험 공유 의지
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 위험 회피 우선. FRIEND → 같이 위험 감수. BEST_FRIEND → 자기 희생도 감수. getRiskTolerance() 반환.
- **상수**: 없음
- **의존**: 161

### 179. RelationshipController — 비밀 공유
- **파일**: relationship/RelationshipController.java
- **작업**: BEST_FRIEND에서만 비밀 장소/아이템 정보 공유. "아무한테도 말하지 마, 여기에 다이아가..." 식.
- **상수**: 없음
- **의존**: 169

### 180. RelationshipController — 관계별 농담 허용도
- **파일**: relationship/RelationshipController.java
- **작업**: getHumorLevel() — STRANGER → 0 (금지), ACQUAINTANCE → 1 (가벼운), FRIEND → 3, BEST_FRIEND → 5 (진한 농담).
- **상수**: 없음
- **의존**: 164

### 181. RelationshipController — 관계별 자발적 대화 빈도
- **파일**: relationship/RelationshipController.java
- **작업**: getProactiveDialogueMultiplier() — STRANGER → 0.2배, ACQUAINTANCE → 0.5배, FRIEND → 1.0배, BEST_FRIEND → 1.5배.
- **상수**: 없음
- **의존**: 164

### 182. RelationshipController — 관계별 명령 응답 톤
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → "네, 알겠습니다" (존댓말). FRIEND → "알겠어!" (반말). BEST_FRIEND → "오케이~" (친근). 톤 코드 반환.
- **상수**: 없음
- **의존**: 164

### 183. RelationshipController — 장기 관계 안정성
- **파일**: relationship/RelationshipController.java
- **작업**: 30일+ 함께한 동료는 관계 하락 속도 50% 감소. 오래된 관계는 안정적. longTermBonusDays 필드.
- **상수**: `LONG_TERM_DAYS = 30`, `STABILITY_MULTIPLIER = 0.5`
- **의존**: 없음

### 184. EmotionController — 관계별 감정 강도
- **파일**: ai/emotion/EmotionController.java
- **작업**: BEST_FRIEND → 감정 표현 강도 1.5배. STRANGER → 0.5배 (감정 숨김). getEmotionIntensityMultiplier() 반환.
- **상수**: `BEST_FRIEND_EMOTION_MULT = 1.5`, `STRANGER_EMOTION_MULT = 0.5`
- **의존**: 164

### 185. RelationshipController — 관계별 기억 공유
- **파일**: relationship/RelationshipController.java
- **작업**: FRIEND+ 에서 과거 경험 대화. "저번에 그 동굴 기억나?" 식. STRANGER에서는 과거 언급 안 함.
- **상수**: 없음
- **의존**: 164

### 186. RelationshipController — 관계별 자율 행동 범위
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 따라가기만. ACQUAINTANCE → 근처 자원 수집. FRIEND → 건축/채굴 자율. BEST_FRIEND → 단독 탐험 가능.
- **상수**: 없음
- **의존**: 161

### 187. RelationshipController — 관계별 아이템 공유
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 요청 시에만 줌. FRIEND → 필요 시 자발적 제공. BEST_FRIEND → 최고 아이템도 줌. getItemShareWillingness() 반환.
- **상수**: 없음
- **의존**: 164

### 188. RelationshipController — 관계별 전투 참여도
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 방어만. ACQUAINTANCE → 근접 적 공격. FRIEND → 적극 전투. BEST_FRIEND → 플레이어 보호 우선 전투.
- **상수**: 없음
- **의존**: 170

### 189. PersonalityController — FREEBIRD 관계 낮으면 불만
- **파일**: ai/personality/PersonalityController.java
- **작업**: FREEBIRD 성격 + STRANGER → "왜 시키는 거야?" 식 불만 대사 (실행은 함). 관계 높아지면 불만 감소.
- **상수**: 없음
- **의존**: 164, 175

### 190. PersonalityController — FAITHFUL 관계 무관 충성
- **파일**: ai/personality/PersonalityController.java
- **작업**: FAITHFUL 성격은 관계 레벨 무관 충성도 높음. 자율성은 관계에 따르되 복종도는 항상 높음.
- **상수**: 없음
- **의존**: 175

### 191. RelationshipController — 관계 데이터 NBT 저장 확장
- **파일**: relationship/RelationshipController.java
- **작업**: trust/familiarity/cooperation 외에 sharedExperiences(int), daysKnown(int) NBT 추가 저장. writeNbt()/readNbt() 확장.
- **상수**: 없음
- **의존**: 없음

### 192. RelationshipController — 관계 마일스톤 이벤트
- **파일**: relationship/RelationshipController.java
- **작업**: 첫 전투 함께, 첫 건축 함께, 첫 네더 진입 함께 등 마일스톤 기록. 해당 이벤트 시 특별 대사 + 관계 보너스.
- **상수**: 없음
- **의존**: 171

### 193. RelationshipController — 관계별 수면 행동
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 거리 두고 수면. FRIEND → 근처. BEST_FRIEND → 같은 방. getSleepProximity() 반환.
- **상수**: 없음
- **의존**: 164

### 194. RelationshipController — 관계별 위험 알림 빈도
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 위험 알림 최소한. FRIEND → 적극 알림. BEST_FRIEND → 사소한 것도 알림. getDangerAlertFrequency() 반환.
- **상수**: 없음
- **의존**: 164

### 195. RelationshipController — 관계 회복 메커니즘
- **파일**: relationship/RelationshipController.java
- **작업**: 관계 하락 후 회복 가능. 플레이어가 음식/아이템 주면 trust 회복. "미안해" 대화 시 familiarity 회복.
- **상수**: `GIFT_TRUST_RECOVERY = 3.0`, `APOLOGY_FAM_RECOVERY = 2.0`
- **의존**: 172

### 196. RelationshipController — 관계별 빌드 헬퍼 적극성
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 시킨 것만 건축. FRIEND → 부족한 블록 자동 보충. BEST_FRIEND → 건축 개선 제안. getBuildHelpLevel() 반환.
- **상수**: 없음
- **의존**: 161

### 197. RelationshipController — 관계별 탐험 범위
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 10블록 이내 체류. ACQUAINTANCE → 30블록. FRIEND → 100블록. BEST_FRIEND → 무제한. getExplorationRange() 반환.
- **상수**: `STRANGER_RANGE = 10.0`, `ACQUAINTANCE_RANGE = 30.0`, `FRIEND_RANGE = 100.0`
- **의존**: 161

### 198. RelationshipController — 관계별 채굴 공유
- **파일**: relationship/RelationshipController.java
- **작업**: STRANGER → 채굴한 것 자기 보관. FRIEND → 요청 시 공유. BEST_FRIEND → 희귀 광석 자동 공유. getMiningShareLevel() 반환.
- **상수**: 없음
- **의존**: 164

### 199. RelationshipController — 관계 통계 요약
- **파일**: relationship/RelationshipController.java
- **작업**: getRelationshipSummary() — 현재 관계 레벨, trust/familiarity/cooperation 값, 마일스톤 목록, 함께한 일수 반환.
- **상수**: 없음
- **의존**: 191

### 200. RelationshipController — 관계별 작별 인사
- **파일**: relationship/RelationshipController.java
- **작업**: 플레이어 로그아웃/멀리감 시 관계별 작별. STRANGER → 무반응. FRIEND → "잘 가!" BEST_FRIEND → "빨리 와!" ResponseTemplateLoader.get("farewell_*").
- **상수**: 없음
- **의존**: 164
