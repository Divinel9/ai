# ACCEPTANCE_NEXT.md

SLICE_ID: `mining.requested_count.progress_truthful_stop.v1`

## 성공 기준
1. 요청 수량을 자연어에서 읽어낼 수 있다
2. companion이 progress를 inventory/world state 기준으로 추적한다
3. 중간 실패가 나면 truthful stop reason을 남긴다
4. 현재 수량 / 목표 수량을 말하거나 문서화할 수 있다
5. targeted test와 build를 통과한다
