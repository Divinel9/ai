package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class SkillLifecycleNbtSerializerTest {
    @Test
    void serializeAndDeserializeRestoresUsageAndRetiredSkills() {
        SkillLifecycleManager manager = new SkillLifecycleManager();
        manager.restoreState(
            Map.of("mine_coal", 4),
            Map.of("retired_skill", new SkillRecord(
                "retired_skill",
                "retired skill",
                "status:skill.execute:mining:start\nreturn:skill.execute:mining:done",
                Map.of(),
                0.05D,
                1,
                1L,
                1L,
                SkillRegistry.SkillCategory.MINING,
                Set.of("generated"),
                List.of()
            )),
            "skill.lifecycle:health:skills=0:improve=0:retire=1:active=1"
        );

        SkillLifecycleNbtSerializer serializer = new SkillLifecycleNbtSerializer();
        NbtCompound nbt = serializer.serialize(manager);
        SkillLifecycleManager restored = new SkillLifecycleManager();
        serializer.deserialize(nbt, restored);

        assertEquals(4, restored.usageCount().get("mine_coal"));
        assertTrue(restored.retiredSkills().containsKey("retired_skill"));
        assertEquals("skill.lifecycle:health:skills=0:improve=0:retire=1:active=1", restored.lastStatus());
    }
}
