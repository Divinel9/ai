package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class VillagerInteractionDialogue {
    public TradeLine describeTrade(
        String villagerRole,
        boolean tradeAvailable,
        int emeralds,
        boolean discounted,
        SocialStyle style
    ) {
        String role = villagerRole == null || villagerRole.isBlank() ? "villager" : villagerRole.trim().toLowerCase();
        String action = !tradeAvailable ? "wait" : discounted ? "buy_now" : emeralds > 0 ? "compare" : "gather_emeralds";
        String message = "dialogue:trade:role=" + role
            + ":available=" + tradeAvailable
            + ":emeralds=" + emeralds
            + ":discounted=" + discounted
            + styleSuffix(style);
        int valueBand = discounted ? 3 : tradeAvailable ? 2 : 1;
        return new TradeLine(message, action, valueBand);
    }

    private String styleSuffix(SocialStyle style) {
        return switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> "|tone=playful";
            case FAITHFUL -> "|tone=plain";
            case QUIET -> "|tone=brief";
            case FREEBIRD -> "|tone=casual";
            case ADAPTIVE -> "|tone=adaptive";
        };
    }

    public record TradeLine(String message, String action, int valueBand) {
    }
}
