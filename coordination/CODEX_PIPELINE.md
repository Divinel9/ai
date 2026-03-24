# 코덱스 작업 파이프라인

## 현재 진행 상태 (2026-03-19)

### MEGA 지시서 진행 현황

| 버전 | CODEX1 | CODEX2 | CODEX3 | CODEX4 |
|------|--------|--------|--------|--------|
| V1 | 완료 | 완료 | 완료 | 완료 |
| V2 | 완료 | 완료 | 완료 | 완료 |
| V3 (300태스크) | ~100% | 100% | 100% | ~100% |
| V4 (현재) | ~18% → **재작성** | ~68% | ~55% | ~54% → **재작성** |

### V4 현재 작업 (2026-03-19)
| 코덱스 | 태스크 수 | 지시서 | 프롬프트 | 비고 |
|--------|----------|--------|---------|------|
| CODEX1 | 300 | MEGA_CODEX1_V4_MASTERPLAN.md | MEGA-codex1-v4-prompt.txt | **재작성 완료** - CODEX2/3 포맷 적용 |
| CODEX2 | 390 | MEGA_CODEX2_V4_MASTERPLAN.md | MEGA-codex2-v4-prompt.txt | E,F,G 섹션 진행 중 |
| CODEX3 | 400 | MEGA_CODEX3_V4_MASTERPLAN.md | MEGA-codex3-v4-prompt.txt | D,E,F 섹션 진행 중 |
| CODEX4 | 200 | MEGA_CODEX4_V4_MASTERPLAN.md | MEGA-codex4-v4-prompt.txt | **재작성 완료** - 미완료분만 200태스크 |

### 팀장 직접 수정 (2026-03-19)
- [x] 빌드 컴파일 에러 수정 (UtilitySurvival 10파일 + EventBus + MemoryCapacityManager)
- [x] 테스트 실패 수정 (20개 → 0개, 56파일 :pressure= 접미사 정리)
- [x] C-1: 엔티티 텍스처 생성 (companion.png)
- [x] C-2: 설정 GUI (CompanionConfig + ConfigScreen + Mod Menu)
- [x] C-3: 커스텀 렌더러 (ArmorFeatureRenderer 추가)
- [x] C-4: DataChip 사망/부활 흐름 (NBT 포맷, 드롭, 부활 연출)
- [x] output_schema.json 정리 (643줄 → ~230줄)
- [x] responses.json 완성 (19→57 카테고리)
- [x] 틱 스태거링 구현 (70+ 디텍터 → 7그룹 순환)
- [x] ActionRegistry 와이어링 (PROTECT_PLAYER, STOP_COMBAT, PICKUP_DROPS + 관찰 4종)
- [ ] AgentLoop 피드백 루프 완성
- [ ] 컴파일 에러 정리 (에이전트 동시 수정 충돌)

---

## 코덱스 소유권

| 코덱스 | 패키지 |
|--------|--------|
| CODEX1 | combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/* |
| CODEX2 | build/*, gather/GatherController, memory/MemorySystem |
| CODEX3 | observation/*, task/*, dialogue/ContextResolver, build/validation |
| CODEX4 | gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility* |

---

## V4 CODEX1/4 재작성 사유

CODEX2,3은 잘 진행되는 반면 CODEX1,4가 뒤처짐. 원인 분석:
1. CODEX1: 마이크로 태스크 체인 (1파일에 27태스크), 상대 경로, 테스트 명세 없음
2. CODEX4: 구조는 양호했으나 체크리스트 관리 부실

재작성 방향 (CODEX2/3 성공 패턴 적용):
- 1태스크 = 독립된 클래스/기능 1개
- 절대 경로 명시
- 상수/의존 관계 명확
- 깊은 의존 체인 제거 (max 1-2)

---

## 남은 CRITICAL 이슈

| # | 이슈 | 상태 |
|---|------|------|
| C-1 | 엔티티 텍스처 없음 | **해결** |
| C-2 | 설정 GUI 없음 | **해결** |
| C-3 | 커스텀 렌더러 없음 | **해결** |
| C-4 | DataChip 흐름 미완성 | **해결** |

## 남은 HIGH 이슈

| # | 이슈 | 상태 |
|---|------|------|
| H-1 | 퍼포먼스 (틱 스태거링) | **해결** |
| H-2 | AgentLoop 스레드 안전성 | 미착수 |
| H-3 | 빌드 검증 | **해결** (BUILD SUCCESSFUL) |
| H-4 | 멀티플레이어 설계 | 미착수 |
| H-5 | 오프라인 음성 fallback | 미착수 |
| H-6 | AgentLoop 피드백 루프 | **진행 중** |
