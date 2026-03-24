package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalAdvancedAutomationSuiteTest {
    @Test
    void tamingAndEquipmentHelpersStayStable() {
        assertEquals("animal:mount:id=horse:2:tame_ready=false:saddle_ready=true:armor_ready=false:attempts_remaining=10:training=animal:training:id=horse:2:skill=tame:progress=20:mastered=false", new AnimalTamingController().emitCode("horse:2", 50, 2));
        assertEquals("animal:mount:id=horse:2:tame_ready=false:saddle_ready=true:armor_ready=true:attempts_remaining=4:training=animal:training:id=horse:2:skill=armor:progress=30:mastered=false:armor=diamond_horse_armor", new AnimalArmorEquipper().emitCode("horse:2", 80, 3, "diamond_horse_armor"));
        assertEquals("animal:naming:id=wolf:1:name=fenrir", new AnimalNameTagManager().emitCode("wolf:1", "Fenrir"));
        assertEquals("animal:lead:type=llama:leads=2:followers=3:status=shortage", new AnimalLeadManager().emitCode("llama", 2, 3));
    }

    @Test
    void collectionAndBreedingHelpersStayStable() {
        assertEquals("animal:milk_schedule:ready=true:cows=4:next=7000", new AnimalMilkingSchedule().emitCode(4, 0L, 7000L));
        assertEquals("animal:egg_route:length=2", new AnimalEggRoute().emitCode(List.of(BlockPos.ORIGIN, new BlockPos(4, 64, 2)), BlockPos.ORIGIN));
        assertEquals("animal:harvest:product=feather:count=6:chickens=5", new AnimalFeatherCollector().emitCode(5, 6));
        assertEquals("animal:population_predict:type=horse:ticks=6000:count=6", new AnimalHorseBreeder().emitCode(4, 2, 6000));
        assertEquals("animal:allay:allays=2:tasks=5:noteblock=true", new AnimalAllayManager().emitCode(2, 5, true));
    }
}
