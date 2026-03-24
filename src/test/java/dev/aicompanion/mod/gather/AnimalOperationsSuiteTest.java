package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalOperationsSuiteTest {
    @Test
    void herdPlanningHelpersStayStable() {
        AnimalBreedingHistory breedingHistory = new AnimalBreedingHistory();
        breedingHistory.record("cow", 100L);
        breedingHistory.record("cow", 220L);

        AnimalNameRegistry nameRegistry = new AnimalNameRegistry();
        nameRegistry.register("cow:1", "Butter");

        assertEquals("animal:breeding_optimize:type=cow:pairs=2:feed=4:ready=true", new AnimalBreedingOptimizer().emitCode(new AnimalBreedingOptimizer().plan("cow", 6, 8, 0L, 7000L)));
        assertEquals("animal:diet:type=cow:primary=wheat:days=3", new AnimalDietManager().emitCode(new AnimalDietManager().plan("cow", 12, 4)));
        assertEquals("animal:pen_builder:type=sheep:width=5:depth=4:blocks=17", new AnimalPenBuilder().emitCode("sheep", 5));
        assertEquals("animal:health_dashboard:type=sheep:status=injured:score=40", new AnimalHealthDashboard().emitCode("sheep", 0.5D, false));
        assertEquals("animal:production_optimize:type=chicken:herd=8:daily=12:score=150", new AnimalProductionOptimizer().emitCode("chicken", 8, 12));
        assertEquals("animal:behavior_analyze:type=horse:state=alert:range=10:hostiles=1", new AnimalBehaviorAnalyzer().emitCode("horse", 10, 1));
        assertEquals("animal:feeding_schedule:type=pig:interval=1200:deliveries=3", new AnimalFeedingSchedule().emitCode("pig", 1200, 3));
        assertEquals("animal:breeding_history:entries=2:last=cow@220", breedingHistory.emitCode());
        assertEquals("animal:naming:id=cow:1", nameRegistry.emitCode("cow:1"));
        assertEquals("animal:population_control:type=cow:current=6:projected=7:ticks=6000", new AnimalPopulationController().emitCode("cow", 6, 1, 0, 6000));
    }

    @Test
    void collectionAndCompanionHelpersStayStable() {
        assertEquals("animal:wool_schedule:ready=true:sheep=4:next=7000", new AnimalWoolCollector().emitCode(4, 0L, 7000L));
        assertEquals("animal:milk_schedule:ready=true:cows=3:next=7000", new AnimalMilkCollector().emitCode(3, 0L, 7000L));
        assertEquals("animal:egg_collect:routes=2", new AnimalEggCollector().emitCode(List.of(BlockPos.ORIGIN, new BlockPos(4, 64, 2)), BlockPos.ORIGIN));
        assertEquals("animal:mount:id=horse:1:tame_ready=false:saddle_ready=true:armor_ready=false:attempts_remaining=8:training=animal:training:id=horse:1:skill=ride:progress=30:mastered=false", new AnimalHorseTrainer().emitCode("horse:1", 60, 3));
        assertEquals("animal:wolf:count=4:escort=12:command=escort", new AnimalWolfCommander().emitCode(4, 12));
        assertEquals("animal:cat:count=2:creeper_buffer=6:guard=base", new AnimalCatManager().emitCode(2, 6));
        assertEquals("animal:bee:count=5:hives=2:honey=7:mode=keeper", new AnimalBeeKeeper().emitCode(5, 2, 7));
        assertEquals("animal:fox:count=3:collected=9:interaction=trusted", new AnimalFoxInteraction().emitCode(3, 9));
        assertEquals("animal:parrot:count=2:alert_range=14:role=companion", new AnimalParrotCompanion().emitCode(2, 14));
        assertEquals("animal:llama_caravan:llamas=3:carriers=2:storage=30", new AnimalLlamaCaravan().emitCode(3, 2, 30));
    }
}
