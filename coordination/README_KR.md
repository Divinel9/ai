# coordination 폴더 설명

이 폴더는 두 장비가 공유하는 **운영 계약층**입니다.
여기서 중요한 점은 **감독/작업 분리**가 아니라 **두 구현자의 충돌 방지와 handoff 표준화** 입니다.

## 핵심 원칙
- 데스크탑과 노트북은 둘 다 구현자입니다.
- 서로 다른 기능군을 깊게 파되, shared core 는 정말 필요할 때만 건드립니다.
- shared folder 는 source code 동기화가 아니라 **coordination docs / prompt assets / ledgers 동기화** 용도로만 씁니다.
- current/next slice 문서는 lane 우선순위와 acceptance 를 고정하는 용도입니다.

## 중요한 파일
- `PIPELINE_STATE.md` : 반복 운영 상태
- `CURRENT_SLICE.md` : 지금 current 로 밀고 있는 visible slice
- `NEXT_SLICE_BUFFER.md` : 다음 slice buffer
- `ACCEPTANCE_CURRENT.md` / `ACCEPTANCE_NEXT.md` : 완료 기준
- `UTTERANCE_PACK_CURRENT_KR.md` / `UTTERANCE_PACK_NEXT_KR.md` : 발화 팩
- `DESKTOP_RESULT.md` / `LAPTOP_RESULT.md` : 최신 역할별 결과
- `BLOCKER.md` : 현재 외부 blocker
- `MANUAL_TEST_CHECKLIST.md` : runClient 수동 체크
- `ROLE_SPLIT_KR.md` : 역할 분리 규칙
- `SHARED_FOLDER_PROTOCOL_KR.md` : 공유 폴더 사용 규칙
