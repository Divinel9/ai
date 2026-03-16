# CURRENT_TARGET.md

## 목표 검증
- `coordination/LAPTOP_TO_DESKTOP.md`가 비어 있어 바로 실행 가능한 구체 목표가 없습니다.

## 이번 1개 마일스톤
- `ActionRegistry`와 `DigController`가 `crafting table/작업대`를 전용 dig target으로 처리하고, self-drop 기준 `crafting_table`을 inventory/drop 추적 키로 사용하도록 연결합니다.

## 축소 이유
- mining priority 안에서 바로 보이는 가장 작은 vertical slice입니다.
- `crafting table`은 self-drop utility block이라 기존 dig terrain/inventory/drop 경로를 그대로 재사용할 수 있고, pumpkin family와 달리 별도 충돌 위험도 낮습니다.

## 완료 기준
- structured target이 `crafting table`, `작업대`이면 `dig crafting table near player`로 변환됩니다.
- `dig crafting table near player` task가 `block.minecraft.crafting_table`을 diggable target으로 인식합니다.
- 채굴 뒤 수집 검증과 인벤토리 추적이 `crafting_table` 기준으로 동작합니다.
- 관련 대상 테스트와 전체 build를 순서대로 시도하고 결과를 기록합니다.
