# TASK 05: 농업 / 제작 / 제련 도구 구현

## 목표
농업 3개 + 제작/제련 2개 = 총 5개 도구를 구현합니다.

## 관련 Minecraft API

### 농업
```java
// 흙/잔디 → 농지로 변환
import net.minecraft.block.Blocks;
import net.minecraft.block.FarmlandBlock;

BlockState state = world.getBlockState(pos);
if (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK)) {
    // 위에 물이 있어야 농지 유지됨 (일단 무시하고 설치)
    world.setBlockState(pos, Blocks.FARMLAND.getDefaultState());
}

// 씨앗 심기 (농지 위 공기 블록에)
// 씨앗 ID → 작물 블록 매핑:
// minecraft:wheat_seeds   → Blocks.WHEAT
// minecraft:carrot        → Blocks.CARROTS
// minecraft:potato        → Blocks.POTATOES
// minecraft:beetroot_seeds → Blocks.BEETROOTS
if (world.getBlockState(pos).isOf(Blocks.FARMLAND)
    && world.getBlockState(pos.up()).isAir()) {
    world.setBlockState(pos.up(), cropBlock.getDefaultState());
}

// 작물 성숙 여부 확인
import net.minecraft.block.CropBlock;
BlockState cropState = world.getBlockState(cropPos);
if (cropState.getBlock() instanceof CropBlock crop) {
    boolean mature = crop.isMature(cropState);
}
```

### 제작
```java
// RecipeManager 에서 레시피 찾기
import net.minecraft.recipe.RecipeManager;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

RecipeManager rm = companion.getWorld().getServer().getRecipeManager();
// 모든 레시피 중 결과물이 target 인 것 찾기
Item targetItem = Registries.ITEM.get(Identifier.of(item_id));
// rm.values() 순회하여 recipe.getResult(rm).getItem() == targetItem 비교

// 재료 소비 + 결과물 추가
player.getInventory().removeStack(slot, count); // 재료 제거
player.getInventory().insertStack(new ItemStack(targetItem, count)); // 결과 추가
```

## 구현할 파일 5개

### 1. `TillSoilTool.java`
x, z, radius 범위의 흙/잔디 블록을 농지로 변환.
y 는 companion.getBlockPos().getY() 사용 (위아래 1칸 포함).

### 2. `PlantSeedTool.java`
seed_id 에 따른 작물 블록을 농지 위 공기에 심기.
씨앗 ID → 작물 블록 매핑 switch 문 작성.

### 3. `HarvestCropTool.java`
범위 내 다 자란 작물만 breakBlock(pos, true, companion) 으로 수확.
안 자란 것은 건드리지 않음.

### 4. `CraftItemTool.java`
RecipeManager 에서 레시피 찾고, 재료 확인 후 제작.
재료 부족하면 "재료 부족: 필요한 것 목록" 반환.

### 5. `SmeltItemTool.java`
가장 가까운 FurnaceBlockEntity 찾기.
input 슬롯(0번)에 아이템 투입, fuel 슬롯(1번)에 석탄 투입.
FurnaceBlockEntity 참고.

## 참고 파일
- `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`
- `src/main/java/dev/aicompanion/mod/gather/CraftingTaskController.java`
