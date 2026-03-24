package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class SkillLibraryTest {
    @Test
    void libraryStoresSearchesAndExecutesSkills() {
        SkillLibrary library = new SkillLibrary();
        SkillRecord record = new SkillRecord(
            "mine_diamond",
            "mine diamond ore safely",
            "status:skill.execute:running\nset:result=diamond\nreturn:skill.execute:diamond",
            Map.of(),
            0.6D,
            1,
            1L,
            1L,
            SkillRegistry.SkillCategory.MINING,
            java.util.Set.of("ore"),
            java.util.List.of()
        );
        assertTrue(library.store(record));
        SkillExecutionResult result = library.findAndExecute("diamond mining", Map.of("query", "diamond mining"));
        assertNotNull(result);
        assertTrue(result.success());
        assertEquals("skill.execute:diamond", result.output());
    }

    @Test
    void libraryReturnsNullWhenSimilarityIsTooLow() {
        SkillLibrary library = new SkillLibrary();
        library.store(new SkillRecord("farm_wheat", "farm wheat", "status:ok", Map.of(), 0.8D, 1, 1L, 1L));
        assertNull(library.findAndExecute("nether combat portal", Map.of("query", "nether combat portal")));
    }
}
