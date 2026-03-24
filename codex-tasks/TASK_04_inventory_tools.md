# TASK 04: 인벤토리 관련 도구 구현

## 목표
인벤토리 관련 5가지 도구를 구현합니다.

## 관련 Minecraft API

```java
// 플레이어 인벤토리 순회
PlayerInventory inv = player.getInventory();
for (int i = 0; i < inv.size(); i++) {
    ItemStack stack = inv.getStack(i);
    if (!stack.isEmpty()) {
        String itemId = Registries.ITEM.getId(stack.getItem()).toString();
        // 예: "minecraft:diamond"
    }
}

// 인벤토리에서 아이템 찾기 (슬롯 인덱스 반환)
int slot = inv.getSlotWithStack(targetStack); // -1 이면 없음
// 또는 직접 순회

// 핫바 선택 변경 (0~8)
inv.selectedSlot = slotIndex;

// 아이템 드롭
player.dropItem(stack, false);

// 바닥 아이템 엔티티 탐색
List<ItemEntity> items = world.getEntitiesByClass(
    ItemEntity.class, searchBox, e -> true
);
// 아이템 줍기
player.getInventory().insertStack(itemEntity.getStack().copy());
itemEntity.discard();

// 상자 열기 (ChestBlockEntity)
BlockEntity be = world.getBlockEntity(chestPos);
if (be instanceof ChestBlockEntity chest) {
    for (int i = 0; i < chest.size(); i++) {
        ItemStack s = chest.getStack(i);
        chest.setStack(i, ItemStack.EMPTY); // 꺼내기
    }
}
// BarrelBlockEntity 도 동일 인터페이스
```

## 구현할 파일 5개

---

### 1. `CheckInventoryTool.java`
인벤토리 모든 아이템을 "아이템명 x개수" 형식으로 나열하여 반환.

---

### 2. `PickUpItemTool.java`
- searchBox 로 ItemEntity 탐색
- item_id 파라미터 있으면 해당 아이템만, 없으면 가장 가까운 것
- 거리 2.5 이내면 즉시 줍기, 멀면 이동 후 "접근 중" 반환

---

### 3. `DropItemTool.java`
- inv 에서 item_id 에 해당하는 스택 찾기
- count 만큼 나눠서 `player.dropItem()` 호출
- count = -1 이면 전부 드롭

---

### 4. `EquipItemTool.java`
- 핫바(0~8번 슬롯)에서 item_id 찾기
- `inv.selectedSlot = slotIndex` 설정
- 핫바에 없으면 "핫바에 해당 아이템 없음" 반환

---

### 5. `StoreInChestTool.java`
- chest_pos 파라미터 있으면 해당 위치, 없으면 perception snapshot 의 nearestContainerPos 사용
- ChestBlockEntity 또는 BarrelBlockEntity 확인
- 아이템을 chest 에 빈 슬롯에 insertStack

## 참고 파일
- `src/main/java/dev/aicompanion/mod/gather/InventoryController.java` (상자 접근 예시)
- `src/main/java/dev/aicompanion/mod/gather/GatherController.java` (아이템 줍기 예시)
