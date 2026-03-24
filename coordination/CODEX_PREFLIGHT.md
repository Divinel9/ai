# 코덱스 작업 전 필수 확인 (Pre-flight Checklist)

작업 시작 전에 반드시 이 순서대로 확인하세요:

1. `coordination/TEAM_RULES.md` 읽기 — 절대 규칙 숙지
2. `coordination/RULE_REGISTRY_LEXICON.md` 읽기 — RegistryLexicon 규칙
3. 빌드 확인: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
4. 지시서 읽기: 자신의 Phase 지시서
5. 체크리스트에서 미완료 항목 확인
6. 작업 시작

## 작업 중 수시 확인

- 5개 태스크마다 빌드 확인
- RegistryLexicon에 뭔가 추가하려는 순간 → 멈추고 전용 클래스 확인
- 다른 코덱스 파일 수정하려는 순간 → 멈추고 소유권 확인
- 자연어 문자열 넣으려는 순간 → status code로 변환

## 작업 완료 시

1. 전체 빌드 확인
2. STATE.md 업데이트
3. 체크리스트 [x] 표시
