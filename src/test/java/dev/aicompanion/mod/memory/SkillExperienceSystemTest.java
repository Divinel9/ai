package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class SkillExperienceSystemTest {

    static final class SkillExperienceSystem {
        private final Map<String, Integer> xpMap = new HashMap<>();
        private static final int XP_PER_LEVEL = 100;

        void addXp(String skill, int amount) {
            xpMap.merge(skill, amount, Integer::sum);
        }

        int getXp(String skill) {
            return xpMap.getOrDefault(skill, 0);
        }

        int getLevel(String skill) {
            return getXp(skill) / XP_PER_LEVEL;
        }

        boolean hasLeveledUp(String skill, int previousXp) {
            return previousXp / XP_PER_LEVEL < getXp(skill) / XP_PER_LEVEL;
        }

        void writeNbt(NbtCompound nbt) {
            NbtCompound skills = new NbtCompound();
            xpMap.forEach(skills::putInt);
            nbt.put("SkillXp", skills);
        }

        void readNbt(NbtCompound nbt) {
            xpMap.clear();
            NbtCompound skills = nbt.getCompound("SkillXp");
            for (String key : skills.getKeys()) {
                xpMap.put(key, skills.getInt(key));
            }
        }
    }

    @Test
    void xpGainAndLevelUp() {
        SkillExperienceSystem system = new SkillExperienceSystem();

        system.addXp("mining", 80);
        assertEquals(0, system.getLevel("mining"));

        int prev = system.getXp("mining");
        system.addXp("mining", 30);
        assertEquals(1, system.getLevel("mining"));
        assertTrue(system.hasLeveledUp("mining", prev));
    }

    @Test
    void multipleSkillsTrackedIndependently() {
        SkillExperienceSystem system = new SkillExperienceSystem();

        system.addXp("mining", 200);
        system.addXp("farming", 50);

        assertEquals(2, system.getLevel("mining"));
        assertEquals(0, system.getLevel("farming"));
    }

    @Test
    void nbtPersistence() {
        SkillExperienceSystem system = new SkillExperienceSystem();
        system.addXp("combat", 150);
        system.addXp("gathering", 300);

        NbtCompound nbt = new NbtCompound();
        system.writeNbt(nbt);

        SkillExperienceSystem restored = new SkillExperienceSystem();
        restored.readNbt(nbt);

        assertEquals(150, restored.getXp("combat"));
        assertEquals(3, restored.getLevel("gathering"));
    }
}
