# TASK 06: 관찰 / 체력 도구 구현

## 목표
`ScanAreaTool` 과 `CheckHealthTool` 을 구현합니다.

## 구현할 파일 2개

---

### 1. `ScanAreaTool.java`

`companion.getPerceptionSnapshot()` 을 활용하여 주변 상황을 한국어 문자열로 요약합니다.

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    var snap = companion.getPerceptionSnapshot();

    StringBuilder sb = new StringBuilder();
    sb.append("=== 주변 스캔 결과 ===\n");
    sb.append("위치: ").append(companion.getBlockPos().toShortString()).append("\n");
    sb.append("시간: ").append(snap.isNight() ? "밤" : "낮")
      .append(" | 날씨: ").append(snap.weather()).append("\n");
    sb.append("체력: ").append((int)snap.companionHealth()).append("\n");

    if (snap.nearbyHostileCount() > 0) {
        sb.append("⚠ 적대 몹 ").append(snap.nearbyHostileCount()).append("마리\n");
    }
    if (snap.nearbyPassiveCount() > 0) {
        sb.append("동물 ").append(snap.nearbyPassiveCount()).append("마리\n");
    }
    if (!snap.nearbyEntities().isEmpty()) {
        sb.append("주변 엔티티: ").append(String.join(", ", snap.nearbyEntities())).append("\n");
    }
    if (!snap.nearbyInteractableBlocks().isEmpty()) {
        sb.append("상호작용 블록: ").append(String.join(", ", snap.nearbyInteractableBlocks())).append("\n");
    }
    snap.nearestContainerPos().ifPresent(p ->
        sb.append("가장 가까운 상자: ").append(p.toShortString()).append("\n"));
    snap.nearestWorkstationPos().ifPresent(p ->
        sb.append("가장 가까운 작업대: ").append(p.toShortString()).append("\n"));
    snap.nearestCropPos().ifPresent(p ->
        sb.append("가장 가까운 작물: ").append(p.toShortString()).append("\n"));
    snap.nearestDroppedItemPos().ifPresent(p ->
        sb.append("바닥 아이템: ").append(p.toShortString()).append("\n"));

    return new ToolResult("", "scan_area", true, sb.toString().trim());
}
```

---

### 2. `CheckHealthTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    StringBuilder sb = new StringBuilder();

    float cHp = companion.getHealth();
    float cMaxHp = companion.getMaxHealth();
    sb.append("동료 체력: ").append((int)cHp).append("/").append((int)cMaxHp);

    if (cHp <= cMaxHp * 0.3f) sb.append(" ⚠ 위험");
    else if (cHp <= cMaxHp * 0.6f) sb.append(" 주의");

    if (player != null) {
        float pHp = player.getHealth();
        float pMaxHp = player.getMaxHealth();
        int food = player.getHungerManager().getFoodLevel();
        sb.append(" | 플레이어 체력: ").append((int)pHp).append("/").append((int)pMaxHp);
        sb.append(" | 허기: ").append(food).append("/20");
    }

    return new ToolResult("", "check_health", true, sb.toString());
}
```
