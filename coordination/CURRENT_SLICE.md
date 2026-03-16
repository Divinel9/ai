# CURRENT_SLICE.md

ID: `mining.single_target.break_collect_verify.v1`
OWNER: desktop
PREPARED_BY: laptop
FAMILY: mining
STATUS: ready_for_implementation

## 목표
플레이어 명령으로 **도달 가능한 목표 블록 1개를 실제로 부수고, 드롭을 주우며, 월드 상태 또는 인벤토리 상태로 성공/실패를 truthfully 보고**하는 가장 작은 end-to-end mining slice 를 만든다.

## 이번 slice에서 허용되는 최소 범위
- target count는 1개여도 됨
- 모든 광물 전체를 한 번에 지원할 필요 없음
- 하나 이상의 실제 채굴 가능한 target class만 end-to-end로 성공하면 됨
- missing tool / unreachable / danger 는 최소 truthful abort만 되면 됨

## 이번 slice에서 금지
- memory/citation/family-group 확장
- mining 대가족 전체를 한 번에 완성하려는 작업
- 문서/테스트만 늘리고 Java 수정 없이 끝내는 cycle
