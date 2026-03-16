package dev.aicompanion.mod.summon;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class CompanionSummonHandler {
    private CompanionSummonHandler() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand != Hand.MAIN_HAND || player.getStackInHand(hand).getItem() != Items.REDSTONE) {
                return ActionResult.PASS;
            }

            BlockPos pos = hitResult.getBlockPos();
            if (!world.getBlockState(pos).isOf(Blocks.LIGHTNING_ROD)) {
                return ActionResult.PASS;
            }

            if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.SUCCESS;
            }

            if (!matchesStructure(world, pos)) {
                serverPlayer.sendMessage(Text.literal("구조물이 완성되지 않았어. 활성화하기 전에 레드스톤 코어를 먼저 만들어 줘."), true);
                return ActionResult.SUCCESS;
            }

            spawnCompanion(serverWorld, serverPlayer, pos.down(2));
            consumeStructure(serverWorld, pos);
            if (!serverPlayer.isCreative()) {
                serverPlayer.getStackInHand(hand).decrement(1);
            }
            return ActionResult.SUCCESS_SERVER;
        });
    }

    private static boolean matchesStructure(World world, BlockPos topPos) {
        BlockPos redstoneCore = topPos.down();
        BlockPos ironBase = topPos.down(2);
        return is(world, redstoneCore, Blocks.REDSTONE_BLOCK)
            && is(world, ironBase, Blocks.IRON_BLOCK)
            && is(world, ironBase.north(), Blocks.COPPER_BLOCK)
            && is(world, ironBase.south(), Blocks.COPPER_BLOCK)
            && is(world, ironBase.east(), Blocks.COPPER_BLOCK)
            && is(world, ironBase.west(), Blocks.COPPER_BLOCK);
    }

    private static boolean is(World world, BlockPos pos, Block block) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(block);
    }

    private static void consumeStructure(ServerWorld world, BlockPos topPos) {
        world.breakBlock(topPos, false);
        world.breakBlock(topPos.down(), false);
        BlockPos base = topPos.down(2);
        world.breakBlock(base, false);
        world.breakBlock(base.north(), false);
        world.breakBlock(base.south(), false);
        world.breakBlock(base.east(), false);
        world.breakBlock(base.west(), false);
    }

    private static void spawnCompanion(ServerWorld world, ServerPlayerEntity player, BlockPos basePos) {
        CompanionSummoner.spawn(world, player, basePos);
    }
}
