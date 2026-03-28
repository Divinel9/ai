package dev.aicompanion.mod;

import dev.aicompanion.mod.client.CompanionStatusHudRenderer;
import dev.aicompanion.mod.client.ConfigScreenKeybinds;
import dev.aicompanion.mod.client.ProfileScreenKeybinds;
import dev.aicompanion.mod.client.VoiceInputKeybinds;
import dev.aicompanion.mod.client.VoiceTranscriptKeybinds;
import dev.aicompanion.mod.client.VoiceClientNetworking;
import dev.aicompanion.mod.config.CompanionConfig;
import dev.aicompanion.mod.entity.ModEntities;
import dev.aicompanion.mod.entity.client.CompanionEntityRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class AiCompanionModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AiCompanionMod.LOGGER.info("AI Companion client runtime initialized.");
        CompanionConfig.get(); // ensure config is loaded early
        EntityRendererRegistry.register(ModEntities.COMPANION, CompanionEntityRenderer::new);
        ProfileScreenKeybinds.register();
        ConfigScreenKeybinds.register();
        VoiceClientNetworking.register();
        VoiceInputKeybinds.register();
        VoiceTranscriptKeybinds.register();
        CompanionStatusHudRenderer.register();
        dev.aicompanion.mod.client.CompanionDevHud.register();
    }
}
