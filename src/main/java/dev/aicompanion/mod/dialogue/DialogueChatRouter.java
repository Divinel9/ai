package dev.aicompanion.mod.dialogue;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;

public final class DialogueChatRouter {
    private DialogueChatRouter() {
    }

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            CompanionInteractionRuntime.handleChatMessage(sender, message.getContent().getString());
        });
    }
}
