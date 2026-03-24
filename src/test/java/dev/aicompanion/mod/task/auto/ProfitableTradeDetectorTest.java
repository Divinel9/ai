package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import org.junit.jupiter.api.Test;

final class ProfitableTradeDetectorTest {
    @Test
    void testGoodTradeDetected() {
        TradeOffer breadDeal = new TradeOffer(new TradedItem(Items.EMERALD, 1), Optional.empty(), new ItemStack(Items.BREAD, 3), 0, 12, 1, 0.05F);
        TradeOffer poorDeal = new TradeOffer(new TradedItem(Items.EMERALD, 4), Optional.empty(), new ItemStack(Items.BREAD, 1), 0, 12, 1, 0.05F);

        assertEquals(1, new ProfitableTradeDetector().findProfitableTrades(List.of(breadDeal, poorDeal)).size());
    }
}
