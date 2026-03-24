package dev.aicompanion.mod.task.observation;

import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;

public record PlayerAction(
    ActionType type,
    BlockPos position,
    Item item,
    Entity target,
    long timestamp
) {
    public enum ActionType {
        BREAK_BLOCK,
        PLACE_BLOCK,
        USE_ITEM,
        ATTACK,
        CRAFT,
        MOVE
    }

    public PlayerAction {
        type = type == null ? ActionType.MOVE : type;
        position = position == null ? BlockPos.ORIGIN : position.toImmutable();
        timestamp = Math.max(0L, timestamp);
    }
}
