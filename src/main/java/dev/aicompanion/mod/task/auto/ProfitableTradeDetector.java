package dev.aicompanion.mod.task.auto;

import java.util.List;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.village.TradeOffer;

public final class ProfitableTradeDetector {
    public static final int TRADE_PROFIT_THRESHOLD = 2;

    public List<TradeOffer> findProfitableTrades(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        Box box = Box.of(center.toCenterPos(), radius * 2.0D, 8.0D, radius * 2.0D);
        List<TradeOffer> offers = world.getEntitiesByClass(VillagerEntity.class, box, VillagerEntity::isAlive).stream()
            .flatMap(villager -> villager.getOffers().stream())
            .toList();
        return findProfitableTrades(offers);
    }

    List<TradeOffer> findProfitableTrades(List<TradeOffer> offers) {
        if (offers == null || offers.isEmpty()) {
            return List.of();
        }
        return offers.stream()
            .filter(offer -> offer != null && !offer.isDisabled())
            .filter(this::isProfitable)
            .toList();
    }

    private boolean isProfitable(TradeOffer offer) {
        int sellCount = offer.getSellItem().getCount();
        int buyCount = offer.getOriginalFirstBuyItem().getCount();
        return sellCount - buyCount >= TRADE_PROFIT_THRESHOLD || (offer.getSellItem().getMaxCount() > 1 && buyCount <= TRADE_PROFIT_THRESHOLD);
    }
}
