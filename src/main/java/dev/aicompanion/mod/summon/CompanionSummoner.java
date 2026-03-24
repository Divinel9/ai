package dev.aicompanion.mod.summon;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.entity.ModEntities;
import dev.aicompanion.mod.item.DataChipItem;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.ownership.OwnershipService;
import dev.aicompanion.mod.task.command.CompanionCommand;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class CompanionSummoner {
    private CompanionSummoner() {
    }

    public static CompanionEntity spawn(ServerWorld world, ServerPlayerEntity player, BlockPos basePos) {
        CompanionEntity existing = OwnershipService.INSTANCE.prepareExistingCompanionForSummon(player);
        if (existing != null) {
            player.sendMessage(Text.literal(ResponseTemplateLoader.get("summon.already_active", "이미 네 전용 동료가 활성 상태야. gamerule aiCompanionReplaceOnSummon true 로 교체 가능해.")), false);
            return null;
        }

        CompanionEntity companion = ModEntities.COMPANION.create(world, SpawnReason.EVENT);
        if (companion == null) {
            return null;
        }

        companion.refreshPositionAndAngles(basePos.getX() + 0.5D, basePos.getY() + 1.0D, basePos.getZ() + 0.5D, player.getYaw(), 0.0F);
        companion.setCustomName(Text.literal(player.getName().getString() + "의 동료"));
        companion.setPersistent();
        if (!tryRestoreFromChip(companion, player, world)) {
            companion.beginFirstContact(player);
        }
        world.spawnEntity(companion);
        CompanionCommand.triggerSummoned(player, companion);
        return companion;
    }

    private static boolean tryRestoreFromChip(CompanionEntity companion, ServerPlayerEntity player, ServerWorld world) {
        ItemStack offhandStack = player.getStackInHand(Hand.OFF_HAND);
        if (!DataChipItem.hasCompanionData(offhandStack)) {
            return false;
        }

        String previousName = DataChipItem.getCompanionName(offhandStack);

        companion.restoreFromDataChip(player, DataChipItem.getCompanionData(offhandStack));
        if (companion.getCustomName() == null) {
            companion.setCustomName(Text.literal(player.getName().getString() + "의 복원된 동료"));
        }

        // Record the revival event in memory
        companion.getMemorySystem().record(
            MemoryEventType.RELATIONSHIP_CHANGE,
            "데이터칩을 통해 기억이 복원되었다. 이전 이름: " + previousName,
            10,
            world.getTime(),
            companion.getBlockPos()
        );

        offhandStack.decrement(1);

        // Play memory restoration effects
        playRevivalEffects(world, companion);

        // Send revival messages
        player.sendMessage(Text.literal(ResponseTemplateLoader.get("summon.chip_restored", "데이터칩에서 기억과 성향을 복구했어.")).formatted(Formatting.GREEN), false);

        // Delayed companion dialogue acknowledging revival
        String companionDisplayName = companion.getDisplayName().getString();
        String revivalDialogue = ResponseTemplateLoader.get("summon.chip_restored_dialogue", "기억이... 돌아오고 있어. {player}, 다시 만나서 반가워.")
            .replace("{player}", player.getName().getString());
        player.sendMessage(
            Text.literal("<" + companionDisplayName + "> " + revivalDialogue)
                .formatted(Formatting.LIGHT_PURPLE),
            false
        );

        return true;
    }

    private static void playRevivalEffects(ServerWorld world, CompanionEntity companion) {
        double x = companion.getX();
        double y = companion.getY();
        double z = companion.getZ();

        // Enchant particles spiraling around the companion
        world.spawnParticles(
            ParticleTypes.ENCHANT,
            x, y + 1.0D, z,
            30,  // count
            0.5D, 0.8D, 0.5D,  // spread
            0.1D  // speed
        );

        // End rod particles for a "data transfer" look
        world.spawnParticles(
            ParticleTypes.END_ROD,
            x, y + 0.5D, z,
            15,
            0.3D, 0.5D, 0.3D,
            0.05D
        );

        // Soul particles for the "memory returning" feel
        world.spawnParticles(
            ParticleTypes.SOUL,
            x, y + 1.2D, z,
            8,
            0.2D, 0.3D, 0.2D,
            0.02D
        );

        // Play experience orb sound for the "restoration" audio cue
        world.playSound(
            null,
            x, y, z,
            SoundEvents.ENTITY_PLAYER_LEVELUP,
            SoundCategory.PLAYERS,
            0.7F,
            1.2F
        );

        // Secondary enchanting table sound
        world.playSound(
            null,
            x, y, z,
            SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
            SoundCategory.PLAYERS,
            0.5F,
            1.0F
        );
    }
}
