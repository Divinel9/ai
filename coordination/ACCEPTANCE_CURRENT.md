# ACCEPTANCE_CURRENT.md

SLICE_ID: `mining.single_target.break_collect_verify.v1`

## 성공 기준
1. 플레이어 명령 또는 디버그 경로로 트리거 가능
2. companion이 실제 reachable target block 하나를 향해 움직이거나 작업을 시작한다
3. 실제로 block break path를 사용한다
4. 가능하면 드롭을 줍거나, 못 주우면 truthful reason을 말한다
5. 결과를 world state 또는 inventory delta로 검증한다
6. 성공/실패 보고에 허위가 없다

## 이번 slice의 최소 허용 truthful outcomes
- 성공: "블록 1개를 실제로 캤다 / 주웠다"
- 부분 성공: "부쉈지만 드롭 회수는 못 했다"
- 실패: "도달할 수 없다 / 적절한 도구가 없다 / 위험해서 중단했다"

## 이번 slice에서 아직 요구하지 않는 것
- 요청 수량까지 연속 채굴
- 여러 광물 family 전체 지원
- sophisticated memory learning
