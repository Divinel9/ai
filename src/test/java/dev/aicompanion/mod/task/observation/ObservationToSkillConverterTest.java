package dev.aicompanion.mod.task.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationToSkillConverterTest {
    @Test
    void recognizeBuildPatternCreatesObservedSkill() {
        ObservationToSkillConverter converter = new ObservationToSkillConverter();
        long start = System.currentTimeMillis();
        List<PlayerAction> sequence = List.of(
            new PlayerAction(PlayerAction.ActionType.PLACE_BLOCK, new BlockPos(0, 64, 0), Items.OAK_PLANKS, null, start),
            new PlayerAction(PlayerAction.ActionType.PLACE_BLOCK, new BlockPos(1, 64, 0), Items.OAK_PLANKS, null, start + 4000L),
            new PlayerAction(PlayerAction.ActionType.PLACE_BLOCK, new BlockPos(2, 64, 0), Items.OAK_PLANKS, null, start + 9000L),
            new PlayerAction(PlayerAction.ActionType.PLACE_BLOCK, new BlockPos(3, 64, 0), Items.OAK_PLANKS, null, start + 12000L)
        );

        assertEquals(ObservationToSkillConverter.PatternType.BUILDING, converter.recognizePattern(sequence));
        SkillRecord skill = converter.convertBuildPattern(sequence);
        assertNotNull(skill);
        assertEquals(SkillRegistry.SkillCategory.BUILDING, skill.category());
        assertTrue(converter.evaluateSkillQuality(skill.code(), sequence) >= ObservationToSkillConverter.MIN_OBSERVATION_QUALITY);
    }

    @Test
    void mergeWithExistingReusesSimilarSkill() {
        SkillLibrary library = new SkillLibrary();
        SkillRecord existing = new SkillRecord(
            "observed_building_oak_planks",
            "observation:build:oak_planks",
            "status:skill.execute:observed:building:start\nset:pattern=building\nreturn:skill.execute:observed:building:done",
            Map.of(),
            0.7D,
            1,
            1L,
            1L,
            SkillRegistry.SkillCategory.BUILDING,
            Set.of("observed"),
            List.of()
        );
        library.store(existing);
        ObservationToSkillConverter converter = new ObservationToSkillConverter();
        SkillRecord candidate = new SkillRecord(
            "observed_building_oak_planks_copy",
            "observation:build:oak_planks",
            "status:skill.execute:observed:building:start\nset:pattern=building\nset:block=oak_planks\nreturn:skill.execute:observed:building:done",
            Map.of(),
            0.5D,
            1,
            2L,
            2L,
            SkillRegistry.SkillCategory.BUILDING,
            Set.of("observed"),
            List.of()
        );

        SkillRecord merged = converter.mergeWithExisting(candidate, library);
        assertNotNull(merged);
        assertEquals(existing.name(), merged.name());
        assertTrue(merged.version() >= 2);
    }
}
