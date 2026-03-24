package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeOperationsSuiteTest {
    @Test
    void tradePlanningHelpersStayStable() {
        TradeHistoryLogger historyLogger = new TradeHistoryLogger();
        historyLogger.record("merchant_a", "bread", 3, 1, 100L);
        historyLogger.record("merchant_a", "bread", 3, 1, 200L);

        assertEquals("trade:offer_analyze:input=wheat:output=emerald:roi=0.00", new TradeOfferAnalyzer().emitCode("wheat", 20, "emerald", 1));
        assertEquals("trade:route_optimize:stops=2:travel=40", new TradeRouteOptimizer().emitCode(List.of(new BlockPos(10, 64, 0), new BlockPos(20, 64, 0)), BlockPos.ORIGIN));
        assertEquals("trade:emerald_cycle:trade:emerald_plan:current=4:projected=12:action=farm", new TradeEmeraldFarmCycle().emitCode(4, 12, true));
        assertEquals("trade:reputation:villager=merchant_a:score=46:hero=true", new TradeVillagerReputation().emitCode("merchant_a", 3, 0, true));
        assertEquals("trade:price_track:item=bread:price=3.60:modifier=1.20", new TradeItemPriceTracker().emitCode("bread", 3, 6, 3.0D));
        assertEquals("trade:supply_demand:item=paper:supply=12:demand=20", new TradeSupplyDemandAnalyzer().emitCode("paper", 12, 20));
        assertEquals("trade:bulk_order:item=glass_bottle:count=48:sessions=4", new TradeBulkOrderManager().emitCode("glass_bottle", 48, 4));
        assertEquals("trade:rare_detect:trade:watchlist:items=5:matched=2", new TradeRareItemDetector().emitCode(List.of("mending", "saddle", "bread")));
        assertEquals("trade:negotiation:villager=librarian:stance=press_discount:stock=3:rep=55", new TradeNegotiationStrategy().emitCode("librarian", 55, 3, false));
        assertEquals("trade:history:count=2:profit=4.0", historyLogger.emitCode());
    }

    @Test
    void workstationAndBookHelpersStayStable() {
        assertEquals("trade:job_assign:profession=farmer:catalog=trade:profession:type=farmer:items=4", new TradeVillagerJobAssigner().emitCode("farmer"));
        assertEquals("trade:workstation:profession=librarian:pos=1,0,0:radius=48", new TradeWorkstationPlacer().emitCode("librarian", BlockPos.ORIGIN));
        assertEquals("trade:enchantment_seek:trade:book_priority:book=mending:rank=1", new TradeEnchantmentSeeker().emitCode(List.of("efficiency", "mending", "sharpness")));
        assertEquals("trade:map_trade:type=ocean_monument:cost=14:unexplored=true", new TradeMapTrader().emitCode("ocean_monument", 14, true));
    }
}
