package dev.aicompanion.mod;

import dev.aicompanion.mod.client.ProfileScreenKeybinds;
import dev.aicompanion.mod.client.VoiceInputKeybinds;
import dev.aicompanion.mod.client.VoiceClientNetworking;
import dev.aicompanion.mod.entity.ModEntities;
import dev.aicompanion.mod.entity.client.CompanionEntityRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class AiCompanionModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AiCompanionMod.LOGGER.info("AI ?숇즺 ?대씪?댁뼵?몃? 珥덇린?뷀빀?덈떎.");
        EntityRendererRegistry.register(ModEntities.COMPANION, CompanionEntityRenderer::new);
        ProfileScreenKeybinds.register();
        VoiceClientNetworking.register();
        VoiceInputKeybinds.register();
    }
}
