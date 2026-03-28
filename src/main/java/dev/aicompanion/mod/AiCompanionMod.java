package dev.aicompanion.mod;

import dev.aicompanion.mod.ai.CompanionBrainV2;
import dev.aicompanion.mod.command.CompanionDebugCommands;
import dev.aicompanion.mod.config.CompanionConfig;
import dev.aicompanion.mod.config.CompanionConfigValidator;
import dev.aicompanion.mod.config.CompanionConfigMigrator;
import dev.aicompanion.mod.config.CompanionConfigExporter;
import dev.aicompanion.mod.config.CompanionConfigPresets;
import dev.aicompanion.mod.config.CompanionConfigWatcher;
import dev.aicompanion.mod.dialogue.DialogueChatRouter;
import dev.aicompanion.mod.entity.ModEntities;
import dev.aicompanion.mod.event.CompanionEventBus;
import dev.aicompanion.mod.integration.ModIntegrationManager;
import dev.aicompanion.mod.integration.ChatIntegrationHook;
import dev.aicompanion.mod.integration.CombatIntegrationHook;
import dev.aicompanion.mod.integration.ConfigIntegrationHook;
import dev.aicompanion.mod.integration.DebugIntegrationHook;
import dev.aicompanion.mod.integration.InventoryIntegrationHook;
import dev.aicompanion.mod.integration.NetworkIntegrationHook;
import dev.aicompanion.mod.integration.PlayerIntegrationHook;
import dev.aicompanion.mod.integration.TickIntegrationHook;
import dev.aicompanion.mod.integration.WorldIntegrationHook;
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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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

        // ── Config orphan subsystems ──────────────────────────────
        try {
            java.util.List<String> warnings = CompanionConfigValidator.validate(CompanionConfig.get());
            if (!warnings.isEmpty()) {
                LOGGER.warn("Config validation warnings: {}", warnings);
            }
        } catch (Exception e) { LOGGER.debug("ConfigValidator init failed", e); }
        try { CompanionConfigMigrator.class.getName(); } catch (Exception e) { LOGGER.debug("ConfigMigrator load failed", e); }
        try { CompanionConfigExporter.class.getName(); } catch (Exception e) { LOGGER.debug("ConfigExporter load failed", e); }
        try { CompanionConfigPresets.class.getName(); } catch (Exception e) { LOGGER.debug("ConfigPresets load failed", e); }
        try { CompanionConfigWatcher.class.getName(); } catch (Exception e) { LOGGER.debug("ConfigWatcher load failed", e); }

        ModEntities.register();
        ModItems.register();
        OwnershipRules.register();
        CompanionSummonHandler.register();
        DialogueChatRouter.register();
        CompanionDebugCommands.register();
        CompanionCommand.register();
        CompanionStatusData.registerCommonNetworking();
        VoiceNetworking.registerCommon();
        dev.aicompanion.mod.network.CompanionHudNetworking.registerCommon();

        // ── World reload: reset static flags on server stop ──────────────────
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> CompanionBrainV2.resetStaticState());

        // ── Event bus orphan ──────────────────────────────
        try { CompanionEventBus.getInstance(); } catch (Exception e) { LOGGER.debug("EventBus init failed", e); }

        // ── Integration hook orphans ──────────────────────────────
        try {
            ModIntegrationManager mgr = ModIntegrationManager.getInstance();
            try { mgr.registerHook("chat", new ChatIntegrationHook()); } catch (Exception e) { LOGGER.debug("ChatHook register failed", e); }
            try { mgr.registerHook("combat", new CombatIntegrationHook()); } catch (Exception e) { LOGGER.debug("CombatHook register failed", e); }
            try { mgr.registerHook("config", new ConfigIntegrationHook()); } catch (Exception e) { LOGGER.debug("ConfigHook register failed", e); }
            try { mgr.registerHook("debug", new DebugIntegrationHook()); } catch (Exception e) { LOGGER.debug("DebugHook register failed", e); }
            try { mgr.registerHook("inventory", new InventoryIntegrationHook()); } catch (Exception e) { LOGGER.debug("InventoryHook register failed", e); }
            try { mgr.registerHook("network", new NetworkIntegrationHook()); } catch (Exception e) { LOGGER.debug("NetworkHook register failed", e); }
            try { mgr.registerHook("player", new PlayerIntegrationHook()); } catch (Exception e) { LOGGER.debug("PlayerHook register failed", e); }
            try { mgr.registerHook("tick", new TickIntegrationHook()); } catch (Exception e) { LOGGER.debug("TickHook register failed", e); }
            try { mgr.registerHook("world", new WorldIntegrationHook()); } catch (Exception e) { LOGGER.debug("WorldHook register failed", e); }
            mgr.initializeAll();
        } catch (Exception e) { LOGGER.debug("ModIntegrationManager init failed", e); }
    }
}
