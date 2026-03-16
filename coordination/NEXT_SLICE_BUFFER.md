# NEXT_SLICE_BUFFER.md

ID: `mining.requested_count.progress_truthful_stop.v1`
OWNER: desktop
PREPARED_BY: laptop
FAMILY: mining
STATUS: buffered_by_laptop

## 목표
현재 mining single target slice가 완료되면,
다음으로 **요청 수량까지 반복 진행하며 inventory/world state 기준 progress와 truthful stop reason을 보고**하는 slice 를 current 로 승격한다.

## 준비 방향
- progress tracking
- requested count interpretation
- truthful stop reason
- 수량형 한국어 발화 variant
