package dev.aicompanion.mod.entity;

import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.MiningToolItem;
import net.minecraft.util.Hand;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Display held items correctly.
 * Switch between tool/weapon/food. Show using animation.
 */
public final class CompanionHandItemDisplay {

    public enum DisplayMode {
        NONE, TOOL, WEAPON, FOOD, BLOCK, GENERIC
    }

    private DisplayMode mainHandMode = DisplayMode.NONE;
    private DisplayMode offHandMode = DisplayMode.NONE;
    private int useAnimationTicks;
    private Hand usingHand;

    public void update(ItemStack mainHand, ItemStack offHand) {
        try {
            this.mainHandMode = classifyItem(mainHand);
            this.offHandMode = classifyItem(offHand);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionHandItemDisplay] Swallowed exception", ignored); // safety
        }
    }

    public void startUseAnimation(Hand hand, int durationTicks) {
        try {
            this.usingHand = hand;
            this.useAnimationTicks = Math.max(0, durationTicks);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionHandItemDisplay] Swallowed exception", ignored); // safety
        }
    }

    public void tick() {
        try {
            if (this.useAnimationTicks > 0) {
                this.useAnimationTicks--;
                if (this.useAnimationTicks <= 0) {
                    this.usingHand = null;
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionHandItemDisplay] Swallowed exception", ignored); // safety
        }
    }

    private DisplayMode classifyItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return DisplayMode.NONE;
        if (stack.getItem() instanceof SwordItem) return DisplayMode.WEAPON;
        if (stack.getItem() instanceof MiningToolItem) return DisplayMode.TOOL;
        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) return DisplayMode.FOOD;
        return DisplayMode.GENERIC;
    }

    public DisplayMode mainHandMode() {
        return this.mainHandMode;
    }

    public DisplayMode offHandMode() {
        return this.offHandMode;
    }

    public boolean isUsingItem() {
        return this.useAnimationTicks > 0;
    }

    public Hand usingHand() {
        return this.usingHand;
    }

    public int useAnimationTicks() {
        return this.useAnimationTicks;
    }

    public String statusCode() {
        return "hand_display:main=" + this.mainHandMode.name().toLowerCase(Locale.ROOT)
                + ",off=" + this.offHandMode.name().toLowerCase(Locale.ROOT)
                + ",using=" + isUsingItem();
    }
}
