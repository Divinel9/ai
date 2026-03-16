package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.ownership.OwnershipService;
import java.util.Locale;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class CompanionInteractionRuntime {
    private static final KoreanTextNormalizer NORMALIZER = new KoreanTextNormalizer();
    private static final AsyncDialogueOrchestrator ASYNC_DIALOGUE = new AsyncDialogueOrchestrator();
    private static final DialogueSystem DIALOGUE_SYSTEM = new IntentDrivenDialogueSystem(
        new NaturalLanguageInterpreter(
            new OpenAiDialogueModelClient(),
            NORMALIZER,
            new KoreanIntentHeuristics(),
            new RuleBasedDialogueInterpreter()
        ),
        new DialogueStateUpdater(),
        new DynamicResponseGenerationAdapter()
    );

    private CompanionInteractionRuntime() {
    }

    public static boolean handleChatMessage(ServerPlayerEntity sender, String text) {
        CompanionEntity companion = CompanionLocator.findOwnedCompanion(sender);
        if (companion == null) {
            if (looksLikeCompanionAddress(text)) {
                notifyNoCompanion(sender);
            }
            return false;
        }
        return handlePlayerUtterance(companion, sender, text, "chat");
    }

    public static boolean handleVoiceTranscript(ServerPlayerEntity sender, String transcript) {
        CompanionEntity companion = CompanionLocator.findOwnedCompanion(sender);
        if (companion == null) {
            notifyNoCompanion(sender);
            return false;
        }
        return handlePlayerUtterance(companion, sender, transcript, "voice");
    }

    public static boolean handlePlayerUtterance(CompanionEntity companion, ServerPlayerEntity sender, String text, String source) {
        String normalizedText = text == null ? "" : text.trim();
        if (normalizedText.isBlank()) {
            return false;
        }
        if (!OwnershipService.INSTANCE.canPlayerInteract(companion, sender)) {
            sender.sendMessage(Text.literal("동료가 지금은 네 명령을 받을 수 없어."), false);
            return false;
        }

        AiCompanionMod.LOGGER.info("Companion {} input routed: player={}, message={}", source, sender.getName().getString(), normalizedText);
        if (!ASYNC_DIALOGUE.tryHandle(companion, sender, normalizedText, source)) {
            DIALOGUE_SYSTEM.handlePlayerChat(companion, sender, normalizedText);
        }
        return true;
    }

    public static boolean looksLikeCompanionAddress(String message) {
        String normalized = NORMALIZER.normalize(message).toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return false;
        }
        return normalized.equals("동료")
            || normalized.equals("컴패니언")
            || normalized.equals("companion")
            || normalized.equals("ai")
            || normalized.startsWith("동료")
            || normalized.startsWith("컴패니언")
            || normalized.startsWith("companion")
            || containsAny(normalized,
                "따라와",
                "따라",
                "기다려",
                "멈춰",
                "공격",
                "상태",
                "인벤토리",
                "인벤",
                "모아줘",
                "지켜",
                "파줘",
                "캐줘",
                "말해줘"
            );
    }

    public static void notifyNoCompanion(ServerPlayerEntity sender) {
        sender.sendMessage(
            Text.literal("아직 소환된 동료가 없어. `/aicompanion summon`으로 먼저 불러줘."),
            false
        );
    }

    private static boolean containsAny(String text, String... parts) {
        for (String part : parts) {
            if (text.contains(part)) {
                return true;
            }
        }
        return false;
    }
}