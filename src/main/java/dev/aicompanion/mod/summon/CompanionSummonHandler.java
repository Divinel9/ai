package dev.aicompanion.mod.summon;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Listens for the companion summoning structure activation.
 *
 * <p>Structure layout (3x3 bottom layer at y=0, activation at y=1):
 * <pre>
 * Bottom layer:
 *   R I R
 *   I D I
 *   R I R
 * </pre>
 * R = Redstone Block, I = Iron Block, D = Diamond Block (center).
 *
 * <p>Activation: place a Redstone Torch on top of the Diamond Block.
 */
public final class CompanionSummonHandler {
    private CompanionSummonHandler() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand != Hand.MAIN_HAND) {
                return ActionResult.PASS;
            }

            // Player must be holding a Redstone Torch
            if (player.getStackInHand(hand).getItem() != Items.REDSTONE_TORCH) {
                return ActionResult.PASS;
            }

            // Must be clicking the top face of a block
            if (hitResult.getSide() != Direction.UP) {
                return ActionResult.PASS;
            }

            BlockPos clickedPos = hitResult.getBlockPos();

            // The clicked block must be a Diamond Block (center of the structure)
            if (!world.getBlockState(clickedPos).isOf(Blocks.DIAMOND_BLOCK)) {
                return ActionResult.PASS;
            }

            // Validate the 3x3 pattern around the diamond block
            if (!matchesStructure(world, clickedPos)) {
                if (player instanceof ServerPlayerEntity serverPlayer) {
                    serverPlayer.sendMessage(Text.translatable("ai-companion.summon.structure_incomplete"), true);
                }
                return ActionResult.PASS;
            }

            // Server-side only: consume structure, spawn companion
            if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.SUCCESS;
            }

            // Consume the torch from the player's hand
            if (!serverPlayer.isCreative()) {
                serverPlayer.getStackInHand(hand).decrement(1);
            }

            // Consume all structure blocks
            consumeStructure(serverWorld, clickedPos);

            // Play summoning effects
            playSummonEffects(serverWorld, clickedPos);

            // Spawn the companion at the center of where the diamond block was
            CompanionSummoner.spawn(serverWorld, serverPlayer, clickedPos);

            // Send success message
            serverPlayer.sendMessage(Text.translatable("ai-companion.summon.success"), false);

            return ActionResult.SUCCESS_SERVER;
        });
    }

    /**
     * Validates the 3x3 structure pattern around the center diamond block.
     * <pre>
     *   R I R
     *   I D I
     *   R I R
     * </pre>
     */
    private static boolean matchesStructure(World world, BlockPos center) {
        // Center must be Diamond Block (already checked by caller, but kept for safety)
        if (!is(world, center, Blocks.DIAMOND_BLOCK)) {
            return false;
        }

        // 4 edges (N/S/E/W) must be Iron Blocks
        if (!is(world, center.north(), Blocks.IRON_BLOCK)) return false;
        if (!is(world, center.south(), Blocks.IRON_BLOCK)) return false;
        if (!is(world, center.east(), Blocks.IRON_BLOCK)) return false;
        if (!is(world, center.west(), Blocks.IRON_BLOCK)) return false;

        // 4 corners (NE/NW/SE/SW) must be Redstone Blocks
        if (!is(world, center.north().east(), Blocks.REDSTONE_BLOCK)) return false;
        if (!is(world, center.north().west(), Blocks.REDSTONE_BLOCK)) return false;
        if (!is(world, center.south().east(), Blocks.REDSTONE_BLOCK)) return false;
        if (!is(world, center.south().west(), Blocks.REDSTONE_BLOCK)) return false;

        return true;
    }

    private static boolean is(World world, BlockPos pos, Block block) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(block);
    }

    /**
     * Removes all 9 blocks of the structure (replaces with air).
     */
    private static void consumeStructure(ServerWorld world, BlockPos center) {
        // Center
        world.breakBlock(center, false);

        // 4 edges
        world.breakBlock(center.north(), false);
        world.breakBlock(center.south(), false);
        world.breakBlock(center.east(), false);
        world.breakBlock(center.west(), false);

        // 4 corners
        world.breakBlock(center.north().east(), false);
        world.breakBlock(center.north().west(), false);
        world.breakBlock(center.south().east(), false);
        world.breakBlock(center.south().west(), false);
    }

    /**
     * Spawns portal particles, enchantment particles, and plays an epic sound.
     */
    private static void playSummonEffects(ServerWorld world, BlockPos center) {
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;

        // Portal particles swirling around the summoning location
        world.spawnParticles(
            ParticleTypes.PORTAL,
            x, y + 1.0D, z,
            60,
            0.8D, 1.0D, 0.8D,
            0.2D
        );

        // Enchantment particles rising up
        world.spawnParticles(
            ParticleTypes.ENCHANT,
            x, y + 1.0D, z,
            40,
            0.6D, 0.8D, 0.6D,
            0.15D
        );

        // End rod particles for extra flair
        world.spawnParticles(
            ParticleTypes.END_ROD,
            x, y + 0.5D, z,
            20,
            0.4D, 0.6D, 0.4D,
            0.05D
        );

        // Epic summoning sound (ender dragon death)
        world.playSound(
            null,
            x, y, z,
            SoundEvents.ENTITY_ENDER_DRAGON_DEATH,
            SoundCategory.PLAYERS,
            0.6F,
            1.2F
        );

        // Secondary enchanting table sound
        world.playSound(
            null,
            x, y, z,
            SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
            SoundCategory.PLAYERS,
            1.0F,
            1.0F
        );
    }
}
