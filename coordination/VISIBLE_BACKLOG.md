# VISIBLE_BACKLOG.md

우선순위는 항상 gameplay-visible 기준입니다.

## A. mining family
1. `mining.single_target.break_collect_verify.v1`
   - 명령으로 reachable target block 1개를 부수고 드롭을 줍고 truthful report
2. `mining.requested_count.progress_truthful_stop.v1`
   - 요청 수량까지 진행하고 inventory/world state로 중간 progress와 중단 이유를 truthfully report
3. `mining.missing_tool_or_unreachable.truthful_abort.v1`
   - 도구 없음 / unreachable / danger 에 대한 truthful abort

## B. combat family
4. `combat.single_hostile.approach_hit_abort.v1`
   - 가까운 hostile 1개 접근/타격/abort
5. `combat.low_health_or_unreachable.disengage_truthful.v1`
   - unsafe 조건 시 disengage 및 truthful reason

## C. gathering family
6. `gather.wood.basic_tree_count.v1`
   - 나무/목재 요청 수량 채우기
7. `gather.food_or_crop.basic_cycle.v1`
   - 익은 작물/기본 식량 수집

## D. building family
8. `build.simple_line_or_wall.place_verify.v1`
   - 간단한 일자/벽 배치 + verify
9. `build.small_shell.from_instruction.v1`
   - 아주 작은 구조 껍데기 구현

## E. exploration family
10. `explore.directed_move_status_truthful.v1`
    - 방향/좌표/근처 지형 기준 이동 + status report

## F. autonomy family
11. `autonomy.idle_help_near_owner.safe_only.v1`
    - 주인 주변 안전한 보조행동 1종

## G. learning family
12. `learning.failure_avoidance_after_visible_stability.v1`
    - 1~11 안정화 후 재개
