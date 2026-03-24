# RegistryLexicon 규칙 (절대 위반 금지)

## RegistryLexicon.java는 뭐 하는 파일?

**아이템/블록/엔티티의 한국어 동의어 → Minecraft canonical ID 매핑만 합니다.**

예시:
- "검" → "iron_sword"
- "소" → "cow"
- "참나무" → "oak_log"

## 절대 넣으면 안 되는 것

다음은 RegistryLexicon에 넣으면 안 됩니다:

- ❌ 인텐트 감지 키워드 리스트 (FILLER_PHRASES, HIGH_URGENCY_KEYWORDS 등)
- ❌ 문법 패턴 (NEGATION_SUFFIXES, SEQUENCE_CONJUNCTIONS 등)
- ❌ 감탄사/욕설 리스트 (EXCLAMATION_PATTERNS)
- ❌ 의문문 감지 (INTERROGATIVE_SUFFIXES)

이런 것들은 **dialogue/ 패키지의 전용 클래스**에 넣어야 합니다:
- UrgencyExtractor.java ← 긴급도 키워드
- SentenceTypeDetector.java ← 의문문/명령문 판별
- ExclamationFilter.java ← 감탄사/필러 필터
- RepeatRequestDetector.java ← 반복 요청 감지

## 왜 이 규칙이 중요한가?

RegistryLexicon에 인텐트 키워드를 넣으면:
1. 책임 분리가 깨짐 (동의어 매핑 ≠ 의도 파악)
2. 다른 코덱스가 수정할 때 충돌 발생
3. 이전에 이미 2번 걸려서 전부 제거한 적 있음

## 코덱스 체크리스트

작업 전에 반드시 확인:
- [ ] RegistryLexicon.java에 인텐트 키워드/문법 패턴을 추가하지 않았는가?
- [ ] 새 키워드 리스트가 필요하면 dialogue/ 내 전용 클래스에 넣었는가?
