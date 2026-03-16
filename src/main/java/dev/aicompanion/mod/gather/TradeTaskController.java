package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.TradeOffer;

public final class TradeTaskController {
    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.TRADE_ASSIST) {
            return;
        }

        if (!"open_trade".equals(companion.getBehaviorSettings().getRequestedTradeAction())) {
            clear(companion);
            return;
        }

        MerchantEntity merchant = findNearbyMerchant(companion, companion.getBehaviorSettings().getRequestedTradeTarget());
        if (merchant == null) {
            fail(companion, "Wanted to check villager trades, but no matching nearby merchant was found", "trade:failed:no-merchant");
            companion.getMemorySystem().setActionCooldown("trade_open", companion.getWorld().getTime() + 200L);
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(merchant) > 9.0D) {
            companion.getNavigation().startMovingTo(merchant, 1.0D);
            return;
        }

        List<TradeOffer> offers = merchant.getOffers().stream().limit(3).toList();
        if (!verifyMerchantOffersVisible(offers.size())) {
            fail(companion, "Reached a nearby merchant, but there were no visible trade offers", "trade:failed:no-offers", merchant.getBlockPos());
            companion.getMemorySystem().setActionCooldown("trade_open", companion.getWorld().getTime() + 120L);
            clear(companion);
            return;
        }

        String summary = offers.stream()
            .map(offer -> offer.getSellItem().getName().getString())
            .distinct()
            .reduce((left, right) -> left + ", " + right)
            .orElse("trade offers");
        String rankedSummary = offers.stream()
            .sorted(Comparator.comparingDouble(this::tradeScore).reversed())
            .map(offer -> offer.getSellItem().getName().getString() + " score=" + String.format(java.util.Locale.ROOT, "%.1f", tradeScore(offer)))
            .limit(2)
            .reduce((left, right) -> left + ", " + right)
            .orElse(summary);
        companion.getMemorySystem().rememberPointOfInterest("merchant", merchantLabel(merchant), merchant.getBlockPos(), companion.getWorld().getTime());
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Checked nearby merchant offers: " + merchantLabel(merchant) + " -> " + summary,
            3,
            companion.getWorld().getTime(),
            merchant.getBlockPos()
        );
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Ranked nearby merchant offers: " + merchantLabel(merchant) + " -> " + rankedSummary,
            2,
            companion.getWorld().getTime(),
            merchant.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome(
            "trade_open",
            true,
            companion.getWorld().getTime(),
            merchant.getBlockPos(),
            "Observed nearby merchant offers from " + merchantLabel(merchant)
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("trade:offers-visible");
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            true,
            "Observed nearby merchant offers from " + merchantLabel(merchant),
            tradeOutcomeKind(true, "Observed nearby merchant offers from " + merchantLabel(merchant)),
            companion.getWorld().getTime()
        );
        AiCompanionMod.LOGGER.info(
            "Trade result: merchant={}, offers={}",
            merchant.getType().getTranslationKey(),
            summary
        );
        clear(companion);
    }

    private MerchantEntity findNearbyMerchant(CompanionEntity companion, String target) {
        return companion.getWorld()
            .getEntitiesByClass(MerchantEntity.class, companion.getBoundingBox().expand(8.0D), merchant -> merchant.isAlive() && matchesTarget(merchant, target))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private boolean matchesTarget(MerchantEntity merchant, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        return merchant.getType().getTranslationKey().contains(target);
    }

    private String merchantLabel(MerchantEntity merchant) {
        if (merchant instanceof VillagerEntity villager) {
            return Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
        }
        return merchant.getType().getTranslationKey();
    }

    private double tradeScore(TradeOffer offer) {
        int price = offer.getOriginalFirstBuyItem().getCount();
        int usesRemaining = Math.max(0, offer.getMaxUses() - offer.getUses());
        return usesRemaining + Math.max(0.0D, 8.0D - price) + Math.min(4.0D, offer.getSellItem().getCount() * 0.5D);
    }

    static boolean verifyMerchantOffersVisible(int visibleOfferCount) {
        return visibleOfferCount > 0;
    }

    static String tradeOutcomeKind(boolean success, String detail) {
        if (success) {
            return "offers_visible";
        }
        String normalizedDetail = detail == null ? "" : detail.toLowerCase();
        if (normalizedDetail.contains("no matching nearby merchant")) {
            return "merchant_not_found";
        }
        if (normalizedDetail.contains("no visible trade offers")) {
            return "offers_not_visible";
        }
        return "trade_failed";
    }

    private void fail(CompanionEntity companion, String summary, String workSummary) {
        fail(companion, summary, workSummary, companion.getBlockPos());
    }

    private void fail(CompanionEntity companion, String summary, String workSummary, BlockPos pos) {
        companion.getBehaviorSettings().setLastWorkCycleSummary(workSummary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            false,
            summary,
            tradeOutcomeKind(false, summary),
            companion.getWorld().getTime()
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), pos);
        AiCompanionMod.LOGGER.info("Trade result: {}", summary);
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedTradeAction("");
        companion.getBehaviorSettings().setRequestedTradeTarget("");
        companion.getBehaviorSettings().setCurrentDirective(postTaskDirective(companion));
    }

    private CompanionDirective postTaskDirective(CompanionEntity companion) {
        return companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway());
    }
}
