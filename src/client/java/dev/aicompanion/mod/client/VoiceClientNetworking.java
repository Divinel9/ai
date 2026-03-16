package dev.aicompanion.mod.client;

import dev.aicompanion.mod.network.VoicePlaybackS2CPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class VoiceClientNetworking {
    private VoiceClientNetworking() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(VoicePlaybackS2CPayload.ID, (payload, context) ->
            context.client().execute(() -> ClientVoicePlaybackManager.play(payload))
        );
    }
}
