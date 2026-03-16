# PIPELINE_STATE.md

PHASE: AUTO_BUILD_DUAL_WORKER
CURRENT_SLICE_ID: mining.single_target.break_collect_verify.v1
CURRENT_SLICE_OWNER: desktop
CURRENT_SLICE_STATUS: laptop_prepared
NEXT_SLICE_ID: mining.requested_count.progress_truthful_stop.v1
NEXT_SLICE_OWNER: desktop
NEXT_SLICE_STATUS: laptop_buffered
LAST_PROMOTION_NOTE: refreshed for dual-builder overlay
LAST_DESKTOP_RESULT: pending
LAST_LAPTOP_ACTION: dual-builder overlay initialized

## phase meaning
- AUTO_BUILD_DUAL_WORKER: 두 장비가 병렬로 visible slice 를 계속 닫는 기본 모드
- MANUAL_VERIFY: runClient 수동 검증 + visible bug fix 단계
- FREEZE_RELEASE: 결과 정리/동결/다음 우선순위 확정 단계

## promotion rule
- desktop current slice 는 desktop 이 결과를 기록하기 전까지 함부로 바꾸지 않는다.
- laptop 은 next buffer 와 acceptance/utterance pack 을 미리 준비하고,
  current 완료가 확인되면 다음 slice 를 current 로 승격한다.
