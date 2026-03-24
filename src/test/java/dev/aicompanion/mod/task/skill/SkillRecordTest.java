package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class SkillRecordTest {
    @Test
    void successRateUsesEma() {
        SkillRecord record = new SkillRecord(
            "mine_diamond",
            "skill.mine_diamond",
            "status:skill.execute:ok",
            Map.of("depth", "int:required"),
            0.5D,
            1,
            10L,
            20L,
            SkillRegistry.SkillCategory.MINING,
            Set.of("ore"),
            List.of()
        );
        SkillRecord updated = record.withUpdatedSuccessRate(true);
        assertEquals(0.65D, updated.successRate(), 0.0001D);
    }

    @Test
    void validateParametersChecksRequiredAndTypes() {
        SkillRecord record = new SkillRecord(
            "move_safe",
            "skill.move",
            "status:skill.execute:ok",
            Map.of("radius", "double:required", "mode", "string:optional"),
            0.5D,
            1,
            10L,
            20L,
            SkillRegistry.SkillCategory.MOVEMENT,
            Set.of(),
            List.of()
        );
        assertThrows(SkillRecord.MissingParameterException.class, () -> record.validateParameters(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> record.validateParameters(Map.of("radius", "bad")));
        record.validateParameters(Map.of("radius", "3.5"));
    }

    @Test
    void newVersionUpdatesCodeAndVersion() {
        SkillRecord record = new SkillRecord("skill", "desc", "status:a", Map.of(), 0.5D, 1, 10L, 20L);
        SkillRecord updated = record.withNewVersion("status:b");
        assertEquals(2, updated.version());
        assertEquals("status:b", updated.code());
        assertTrue(updated.createdAt() >= record.createdAt());
    }
}
