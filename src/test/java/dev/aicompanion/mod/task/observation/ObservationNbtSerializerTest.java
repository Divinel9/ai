package dev.aicompanion.mod.task.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationNbtSerializerTest {
    @Test
    void serializeAndDeserializeRestoresObservationHistory() {
        ObservationToSkillConverter source = new ObservationToSkillConverter();
        source.restoreState(
            List.of(new ObservationToSkillConverter.ObservationRecord(
                ObservationToSkillConverter.PatternType.MINING,
                List.of(new PlayerAction(PlayerAction.ActionType.BREAK_BLOCK, new BlockPos(1, 20, 1), Items.STONE_PICKAXE, null, 100L)),
                100L,
                0.6D,
                "observed_mining_stone"
            )),
            List.of(new ObservationToSkillConverter.ObservationEventRecord(
                ObservationToSkillConverter.ObservationEvent.SKILL_GENERATED,
                "observation:skill:generated:observed_mining_stone",
                100L
            )),
            Set.of("observed_mining_stone"),
            100L,
            "observation:skill:observed_mining_stone"
        );

        ObservationNbtSerializer serializer = new ObservationNbtSerializer();
        NbtCompound nbt = serializer.serialize(source);
        ObservationToSkillConverter restored = new ObservationToSkillConverter();
        serializer.deserialize(nbt, restored);

        assertEquals(1, restored.observationHistory().size());
        assertEquals(1, restored.events().size());
        assertTrue(restored.generatedSkills().contains("observed_mining_stone"));
        assertEquals("observation:skill:observed_mining_stone", restored.lastStatus());
    }
}
