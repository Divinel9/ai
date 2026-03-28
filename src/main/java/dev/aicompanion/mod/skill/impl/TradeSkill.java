package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Finds a nearby villager/merchant, approaches, reads trade offers,
 * and executes the requested trade (buy item for emeralds).
 */
public final class TradeSkill implements Skill {
    private static final double SEARCH_RANGE = 32.0D;
    private static final double TRADE_RANGE_SQ = 9.0D;
    private static final int SESSION_TIMEOUT_TICKS = 600;
    private static final int MAX_TRADES_PER_SESSION = 8;

    private final String targetItem;
    private final int targetCount;
    private int tradedCount;
    private MerchantEntity merchant;
    private State state = State.FIND_MERCHANT;
    private int ticksElapsed;

    private enum State {
        FIND_MERCHANT, APPROACH, TRADE, DONE
    }

    public TradeSkill(String item, int count) {
        this.targetItem = item;
        this.targetCount = Math.max(1, count);
    }

    @Override
    public String name() { return "trade"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("trade")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.TARGET_GONE, FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // Resolve item/count from ctx.args if present
        String resolvedItem = this.targetItem;
        int resolvedCount = this.targetCount;
        JsonObject args = ctx.args();
        if (args != null) {
            if (args.has("item")) resolvedItem = args.get("item").getAsString();
            if (args.has("count")) resolvedCount = Math.max(1, args.get("count").getAsInt());
        }
        if (resolvedItem == null || resolvedItem.isEmpty()) {
            resolvedItem = this.targetItem;
            resolvedCount = this.targetCount;
        }

        this.ticksElapsed++;
        if (this.ticksElapsed > SESSION_TIMEOUT_TICKS) {
            return SkillResult.failed(FailureCode.TIMEOUT, "trade_timeout", true);
        }

        final String itemForTrade = resolvedItem;
        final int countForTrade = resolvedCount;

        return switch (this.state) {
            case FIND_MERCHANT -> {
                // If ctx has a targetEntityId, try to use that specific merchant
                if (ctx.hasTargetEntity()) {
                    var entity = serverWorld.getEntity(ctx.targetEntityId());
                    if (entity instanceof MerchantEntity m && m.isAlive()) {
                        this.merchant = m;
                    }
                }
                if (this.merchant == null) {
                    this.merchant = findNearbyMerchant(companion, serverWorld);
                }
                if (this.merchant == null) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "no_merchant_found", true);
                }
                this.state = State.APPROACH;
                yield SkillResult.running("found merchant", 0.1f);
            }
            case APPROACH -> {
                if (this.merchant == null || !this.merchant.isAlive()) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "merchant_gone", true);
                }
                double distSq = companion.squaredDistanceTo(this.merchant);
                if (distSq > TRADE_RANGE_SQ) {
                    companion.getNavigation().startMovingTo(
                        this.merchant.getX(), this.merchant.getY(), this.merchant.getZ(), 1.0);
                    companion.getLookControl().lookAt(this.merchant, 30.0F, 30.0F);
                    yield SkillResult.running("approaching merchant", 0.2f);
                }
                companion.getNavigation().stop();
                this.state = State.TRADE;
                yield SkillResult.running("at merchant, reading offers", 0.3f);
            }
            case TRADE -> {
                if (this.merchant == null || !this.merchant.isAlive()) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "merchant_gone", true);
                }
                if (companion.squaredDistanceTo(this.merchant) > TRADE_RANGE_SQ * 2) {
                    this.state = State.APPROACH;
                    yield SkillResult.running("merchant moved, re-approaching", Math.min(0.99f, (float) this.tradedCount / countForTrade));
                }

                TradeOfferList offers = this.merchant.getOffers();
                if (offers == null || offers.isEmpty()) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_trade_offers", true);
                }

                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }
                TradeOffer bestOffer = findMatchingOffer(offers, inv, itemForTrade);
                if (bestOffer == null) {
                    if (this.tradedCount > 0) {
                        yield SkillResult.success("traded " + this.tradedCount + " " + itemForTrade);
                    }
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_matching_offer_or_insufficient_currency", true);
                }

                if (bestOffer.isDisabled()) {
                    if (this.tradedCount > 0) {
                        yield SkillResult.success("traded " + this.tradedCount + " " + itemForTrade + " (offer depleted)");
                    }
                    yield SkillResult.failed(FailureCode.NO_ITEM, "trade_offer_disabled", true);
                }

                // Execute trade: consume cost, give result
                ItemStack firstBuy = bestOffer.getFirstBuyItem().itemStack();
                Optional<net.minecraft.village.TradedItem> secondBuyOpt = bestOffer.getSecondBuyItem();

                if (!inv.consume(firstBuy.getItem(), firstBuy.getCount())) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "cannot_afford_first_buy: " + Registries.ITEM.getId(firstBuy.getItem()).getPath(), true);
                }
                if (secondBuyOpt.isPresent()) {
                    ItemStack secondBuy = secondBuyOpt.get().itemStack();
                    if (!inv.consume(secondBuy.getItem(), secondBuy.getCount())) {
                        // Refund first buy
                        inv.add(firstBuy.copy());
                        yield SkillResult.failed(FailureCode.NO_ITEM, "cannot_afford_second_buy", true);
                    }
                }

                ItemStack result = bestOffer.getSellItem().copy();
                inv.add(result);
                bestOffer.use();
                companion.swingHand(Hand.MAIN_HAND);
                companion.getLookControl().lookAt(this.merchant, 30.0F, 30.0F);

                this.tradedCount += result.getCount();
                if (this.tradedCount >= countForTrade || this.tradedCount >= MAX_TRADES_PER_SESSION) {
                    yield SkillResult.success("traded " + this.tradedCount + " " + itemForTrade);
                }
                yield SkillResult.running("traded " + this.tradedCount + "/" + countForTrade, Math.min(0.99f, (float) this.tradedCount / countForTrade));
            }
            case DONE -> SkillResult.success("traded " + this.tradedCount + " " + this.targetItem);
        };
    }

    @Override
    public void cancel() {
        this.merchant = null;
        this.state = State.FIND_MERCHANT;
        this.ticksElapsed = 0;
        this.tradedCount = 0;
    }

    private MerchantEntity findNearbyMerchant(CompanionEntity companion, ServerWorld world) {
        Box searchBox = companion.getBoundingBox().expand(SEARCH_RANGE);
        return world.getEntitiesByClass(MerchantEntity.class, searchBox,
                m -> m.isAlive() && companion.canSee(m))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private TradeOffer findMatchingOffer(TradeOfferList offers, InventoryController inv, String item) {
        for (TradeOffer offer : offers) {
            if (offer.isDisabled()) continue;
            String sellId = Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
            if (!sellId.contains(item) && !item.contains(sellId)
                && !"any".equals(item)) {
                continue;
            }
            // Check if we can afford it
            ItemStack firstBuy = offer.getFirstBuyItem().itemStack();
            if (inv.getCount(firstBuy.getItem()) < firstBuy.getCount()) continue;
            Optional<net.minecraft.village.TradedItem> secondBuyOpt = offer.getSecondBuyItem();
            if (secondBuyOpt.isPresent()) {
                ItemStack secondBuy = secondBuyOpt.get().itemStack();
                if (inv.getCount(secondBuy.getItem()) < secondBuy.getCount()) continue;
            }
            return offer;
        }
        return null;
    }
}
