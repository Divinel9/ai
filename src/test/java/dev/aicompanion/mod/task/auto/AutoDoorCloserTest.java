package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class AutoDoorCloserTest {
    @Test
    void testOpenDoorAtNightDetected() {
        BlockState openDoor = Blocks.OAK_DOOR.getDefaultState().with(net.minecraft.block.DoorBlock.OPEN, true);
        assertTrue(AutoDoorCloser.isOpenDoor(openDoor));
    }
}
