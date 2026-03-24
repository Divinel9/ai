package dev.aicompanion.mod.dialogue;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;

public final class DialogueChatRouter {

    private DialogueChatRouter() {
    }

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String content = message.getContent().getString();
            if (shouldRoute(content)) {
                CompanionInteractionRuntime.handleChatMessage(sender, content);
            }
        });
    }

    /**
     * Route all non-blank messages to the companion.
     * LLM is the only brain — no heuristic pre-filtering.
     * {@link CompanionInteractionRuntime#looksLikeCompanionAddress} still gates
     * whether a player without a companion gets a "no companion" notice.
     */
    public static boolean shouldRoute(String message) {
        if (message == null || message.isBlank()) return false;
        // Always route: the LLM will decide if it's actionable
        return true;
    }
}
