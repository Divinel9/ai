package dev.aicompanion.mod;

import dev.aicompanion.mod.command.CompanionDebugCommands;
import dev.aicompanion.mod.config.CompanionConfig;
import dev.aicompanion.mod.dialogue.DialogueChatRouter;
import dev.aicompanion.mod.entity.ModEntities;
import dev.aicompanion.mod.item.ModItems;
import dev.aicompanion.mod.network.VoiceNetworking;
import dev.aicompanion.mod.ownership.OwnershipRules;
import dev.aicompanion.mod.summon.CompanionSummonHandler;
import dev.aicompanion.mod.task.command.CompanionCommand;
import dev.aicompanion.mod.task.status.CompanionStatusData;
import dev.aicompanion.mod.voice.OpenAiSpeechToTextProvider;
import dev.aicompanion.mod.voice.OpenAiTextToSpeechProvider;
import dev.aicompanion.mod.voice.RoutedVoiceSystem;
import dev.aicompanion.mod.voice.ServerVoicePlaybackAdapter;
import dev.aicompanion.mod.voice.VoiceSystem;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AiCompanionMod implements ModInitializer {
    public static final String MOD_ID = "ai-companion";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final VoiceSystem VOICE_SYSTEM = new RoutedVoiceSystem(
        new OpenAiSpeechToTextProvider(),
        new OpenAiTextToSpeechProvider(),
        new ServerVoicePlaybackAdapter()
    );

    @Override
    public void onInitialize() {
        LOGGER.info("AI ?숇즺 紐⑤뱶瑜?珥덇린?뷀빀?덈떎.");
        CompanionConfig.get(); // load config early
        ModEntities.register();
        ModItems.register();
        OwnershipRules.register();
        CompanionSummonHandler.register();
        DialogueChatRouter.register();
        CompanionDebugCommands.register();
        CompanionCommand.register();
        CompanionStatusData.registerCommonNetworking();
        VoiceNetworking.registerCommon();
    }
}
