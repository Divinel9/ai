package dev.aicompanion.mod.summon;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.entity.ModEntities;
import dev.aicompanion.mod.item.DataChipItem;
import dev.aicompanion.mod.ownership.OwnershipService;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class CompanionSummoner {
    private CompanionSummoner() {
    }

    public static CompanionEntity spawn(ServerWorld world, ServerPlayerEntity player, BlockPos basePos) {
        CompanionEntity existing = OwnershipService.INSTANCE.prepareExistingCompanionForSummon(player);
        if (existing != null) {
            player.sendMessage(Text.literal("이미 네 전용 동료가 활성 상태야. gamerule aiCompanionReplaceOnSummon true 로 교체 가능해."), false);
            return null;
        }

        CompanionEntity companion = ModEntities.COMPANION.create(world, SpawnReason.EVENT);
        if (companion == null) {
            return null;
        }

        companion.refreshPositionAndAngles(basePos.getX() + 0.5D, basePos.getY() + 1.0D, basePos.getZ() + 0.5D, player.getYaw(), 0.0F);
        companion.setCustomName(Text.literal(player.getName().getString() + "의 동료"));
        companion.setPersistent();
        if (!tryRestoreFromChip(companion, player)) {
            companion.beginFirstContact(player);
        }
        world.spawnEntity(companion);
        return companion;
    }

    private static boolean tryRestoreFromChip(CompanionEntity companion, ServerPlayerEntity player) {
        ItemStack offhandStack = player.getStackInHand(Hand.OFF_HAND);
        if (!DataChipItem.hasCompanionData(offhandStack)) {
            return false;
        }

        companion.restoreFromDataChip(player, DataChipItem.getCompanionData(offhandStack));
        if (companion.getCustomName() == null) {
            companion.setCustomName(Text.literal(player.getName().getString() + "의 복원된 동료"));
        }
        offhandStack.decrement(1);
        player.sendMessage(Text.literal("데이터칩에서 기억과 성향을 복구했어."), false);
        return true;
    }
}
