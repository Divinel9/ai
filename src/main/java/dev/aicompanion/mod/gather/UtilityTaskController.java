package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.JukeboxPlayableComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public final class UtilityTaskController {
    private final InventoryController inventoryController;

    public UtilityTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.UTILITY_ASSIST) {
            return;
        }

        String action = companion.getBehaviorSettings().getRequestedUtilityAction();
        if (!"toggle_block".equals(action) && !"ring_bell".equals(action) && !"play_jukebox".equals(action)) {
            clear(companion);
            return;
        }

        BlockPos targetPos = switch (action) {
            case "ring_bell" -> findNearbyBell(companion, companion.getBehaviorSettings().getRequestedUtilityTarget());
            case "play_jukebox" -> findNearbyJukebox(companion);
            default -> findNearbyToggleableBlock(companion, companion.getBehaviorSettings().getRequestedUtilityTarget());
        };
        if (targetPos == null) {
            fail(companion, switch (action) {
                case "ring_bell" -> "Wanted to ring a nearby bell, but no matching bell was found";
                case "play_jukebox" -> "Wanted to use a nearby jukebox, but no jukebox was found";
                default -> "Wanted to use a nearby utility block, but no matching toggleable block was found";
            }, "utility:failed:no-target");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D, 1.0D);
            return;
        }

        BlockState state = companion.getWorld().getBlockState(targetPos);
        if ("ring_bell".equals(action)) {
            if (!verifyBellInteraction(state.isOf(Blocks.BELL))) {
                fail(companion, "Reached a nearby bell target, but the bell state was no longer valid", "utility:failed:bell-invalid", targetPos);
                clear(companion);
                return;
            }
            companion.getWorld().playSound(null, targetPos, SoundEvents.BLOCK_BELL_USE, SoundCategory.BLOCKS, 2.0F, 1.0F);
            companion.getBehaviorSettings().setLastWorkCycleSummary("utility:rung-bell");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Rang nearby bell at " + targetPos.toShortString(),
                utilityOutcomeKind("ring_bell", true, "Rang nearby bell at " + targetPos.toShortString()),
                companion.getWorld().getTime()
            );
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Rang nearby bell: " + state.getBlock().getName().getString(),
                2,
                companion.getWorld().getTime(),
                targetPos
            );
            AiCompanionMod.LOGGER.info("Utility result: rang bell at={}", targetPos.toShortString());
            clear(companion);
            return;
        }

        if ("play_jukebox".equals(action)) {
            ItemStack disc = this.inventoryController.extractJukeboxDisc(companion.getBehaviorSettings().getRequestedUtilityTarget());
            if (disc.isEmpty()) {
                fail(companion, "Wanted to play a nearby jukebox, but no carried music disc was available", "utility:failed:no-disc");
                clear(companion);
                return;
            }

            ActionResult result = JukeboxPlayableComponent.tryPlayStack(
                companion.getWorld(),
                targetPos,
                disc,
                companion.getOwnerPlayer()
            );
            BlockState updatedState = companion.getWorld().getBlockState(targetPos);
            if (!verifyJukeboxInteraction(result.isAccepted(), updatedState.isOf(Blocks.JUKEBOX))) {
                this.inventoryController.returnStack(disc);
                fail(companion, "Reached a nearby jukebox, but it could not start playing a carried disc", "utility:failed:jukebox-play", targetPos);
                clear(companion);
                return;
            }

            companion.getBehaviorSettings().setLastWorkCycleSummary("utility:played-jukebox");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Started nearby jukebox playback at " + targetPos.toShortString(),
                utilityOutcomeKind("play_jukebox", true, "Started nearby jukebox playback at " + targetPos.toShortString()),
                companion.getWorld().getTime()
            );
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Started nearby jukebox playback: " + disc.getName().getString(),
                2,
                companion.getWorld().getTime(),
                targetPos
            );
            AiCompanionMod.LOGGER.info("Utility result: started jukebox at={} disc={}", targetPos.toShortString(), disc.getName().getString());
            clear(companion);
            return;
        }

        BlockState updated = toggle(state);
        if (updated == state) {
            fail(companion, "Reached a nearby utility block, but it could not be toggled safely", "utility:failed:not-toggleable", targetPos);
            clear(companion);
            return;
        }

        companion.getWorld().setBlockState(targetPos, updated);
        BlockState verifiedState = companion.getWorld().getBlockState(targetPos);
        if (!verifyToggleApplied(state, verifiedState)) {
            fail(companion, "Reached a nearby utility block, but the toggled state did not verify", "utility:failed:toggle-not-verified", targetPos);
            clear(companion);
            return;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("utility:toggled");
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            true,
            "Toggled nearby utility block at " + targetPos.toShortString(),
            utilityOutcomeKind("toggle_block", true, "Toggled nearby utility block at " + targetPos.toShortString()),
            companion.getWorld().getTime()
        );
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Toggled nearby utility block: " + state.getBlock().getName().getString(),
            2,
            companion.getWorld().getTime(),
            targetPos
        );
        AiCompanionMod.LOGGER.info("Utility result: toggled block={} at={}", state.getBlock().getTranslationKey(), targetPos.toShortString());
        clear(companion);
    }

    private BlockPos findNearbyBell(CompanionEntity companion, String target) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!state.isOf(Blocks.BELL) || !matchesTarget(state, target)) {
                continue;
            }
            return pos.toImmutable();
        }
        return null;
    }

    private BlockPos findNearbyJukebox(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.JUKEBOX)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyToggleableBlock(CompanionEntity companion, String target) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!isToggleable(state) || !matchesTarget(state, target)) {
                continue;
            }
            return pos.toImmutable();
        }
        return null;
    }

    private boolean matchesTarget(BlockState state, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        String key = state.getBlock().getTranslationKey();
        return key.contains(target) || ("bell".equals(target) && state.isOf(Blocks.BELL));
    }

    private boolean isToggleable(BlockState state) {
        return state.contains(Properties.OPEN)
            || state.contains(Properties.POWERED)
            || state.isOf(Blocks.LEVER)
            || state.isOf(Blocks.STONE_BUTTON)
            || state.isOf(Blocks.OAK_BUTTON);
    }

    private BlockState toggle(BlockState state) {
        if (state.contains(Properties.OPEN)) {
            return state.cycle(Properties.OPEN);
        }
        if (state.contains(Properties.POWERED)) {
            return state.cycle(Properties.POWERED);
        }
        return state;
    }

    static boolean verifyToggleApplied(BlockState before, BlockState after) {
        if (before == null || after == null) {
            return false;
        }
        boolean sameBlock = before.getBlock() == after.getBlock();
        boolean openChanged = before.contains(Properties.OPEN) && after.contains(Properties.OPEN) && before.get(Properties.OPEN) != after.get(Properties.OPEN);
        boolean poweredChanged = before.contains(Properties.POWERED) && after.contains(Properties.POWERED) && before.get(Properties.POWERED) != after.get(Properties.POWERED);
        return verifyToggleApplied(sameBlock, openChanged, poweredChanged);
    }

    static boolean verifyToggleApplied(boolean sameBlock, boolean openChanged, boolean poweredChanged) {
        return sameBlock && (openChanged || poweredChanged);
    }

    static boolean verifyJukeboxInteraction(boolean actionAccepted, boolean stillJukebox) {
        return actionAccepted && stillJukebox;
    }

    static boolean verifyBellInteraction(boolean stillBell) {
        return stillBell;
    }

    static String utilityOutcomeKind(String action, boolean success, String detail) {
        String normalizedAction = action == null ? "" : action;
        String normalizedDetail = detail == null ? "" : detail.toLowerCase();
        if ("toggle_block".equals(normalizedAction)) {
            if (success) {
                return "toggle_verified";
            }
            if (normalizedDetail.contains("no matching toggleable block")) {
                return "toggle_target_not_found";
            }
            if (normalizedDetail.contains("could not be toggled safely")) {
                return "toggle_not_supported";
            }
            if (normalizedDetail.contains("did not verify")) {
                return "toggle_unverified";
            }
            return "toggle_failed";
        }
        if ("ring_bell".equals(normalizedAction)) {
            if (success) {
                return "bell_rung";
            }
            if (normalizedDetail.contains("no matching bell was found")) {
                return "bell_not_found";
            }
            if (normalizedDetail.contains("bell state was no longer valid")) {
                return "bell_state_invalid";
            }
            return "bell_failed";
        }
        if ("play_jukebox".equals(normalizedAction)) {
            if (success) {
                return "jukebox_started";
            }
            if (normalizedDetail.contains("no jukebox was found")) {
                return "jukebox_not_found";
            }
            if (normalizedDetail.contains("no carried music disc")) {
                return "jukebox_disc_missing";
            }
            if (normalizedDetail.contains("could not start playing")) {
                return "jukebox_playback_rejected";
            }
            return "jukebox_failed";
        }
        return success ? "utility_action_completed" : "utility_action_failed";
    }

    private void fail(CompanionEntity companion, String summary, String workSummary) {
        fail(companion, summary, workSummary, companion.getBlockPos());
    }

    private void fail(CompanionEntity companion, String summary, String workSummary, BlockPos pos) {
        companion.getBehaviorSettings().setLastWorkCycleSummary(workSummary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            false,
            summary,
            utilityOutcomeKind(companion.getBehaviorSettings().getRequestedUtilityAction(), false, summary),
            companion.getWorld().getTime()
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), pos);
        AiCompanionMod.LOGGER.info("Utility result: {}", summary);
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedUtilityAction("");
        companion.getBehaviorSettings().setRequestedUtilityTarget("");
        companion.getBehaviorSettings().setCurrentDirective(
            companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway())
        );
    }
}
