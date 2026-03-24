package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeAdvancedAutomationSuiteTest {
    @Test
    void tradingCycleHelpersStayStable() {
        assertEquals("trade:emerald_optimize:trade:emerald_plan:current=4:projected=12:action=farm", new TradeEmeraldOptimizer().emitCode(4, 12, true));
        assertEquals("trade:paper_cycle:stock=48:villagers=2:batches=2", new TradePaperCycler().emitCode(48, 2));
        assertEquals("trade:book_cycle:stock=24:villagers=2:batches=2:trade:enchanted_books:first=mending:count=2:rank=11", new TradeBookCycler().emitCode(24, 2, List.of("sharpness", "mending")));
        assertEquals("trade:hero_discount:active=true:remaining=1200", new TradeHeroOfVillageTracker().emitCode(true, 1200L));
        assertEquals("trade:piglin_barter:item=gold_ingot:value=9", new TradePiglinBarter().emitCode(3));
        assertEquals("trade:wandering_trader:detected=true:center=3,64,9", new TradeWanderingTraderMonitor().emitCode(true, new BlockPos(3, 64, 9)));
    }
}
