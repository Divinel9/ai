package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PlayerPreferenceProfile;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;

public record DialogueContext(
    CompanionEntity companion,
    ServerPlayerEntity player,
    String message,
    List<String> relevantMemories,
    List<String> runtimeContextCodes,
    EmotionState emotionState,
    double emotionIntensity,
    SocialStyle socialStyle,
    int trustLevel,
    String playerNickname
) {
    public DialogueContext(CompanionEntity companion, ServerPlayerEntity player, String message) {
        this(companion, player, message, List.of(), List.of(), EmotionState.CALM, 0.0D, SocialStyle.ADAPTIVE, 0, "");
    }

    public String normalizedMessage() {
        return this.message == null ? "" : this.message.trim();
    }

    public boolean hasCompanion() {
        return this.companion != null;
    }

    public boolean hasPlayer() {
        return this.player != null;
    }

    public DialogueContext withMemories(List<String> memories) {
        return new DialogueContext(
            this.companion,
            this.player,
            this.message,
            memories == null ? List.of() : List.copyOf(memories),
            this.runtimeContextCodes,
            this.emotionState,
            this.emotionIntensity,
            this.socialStyle,
            this.trustLevel,
            this.playerNickname
        );
    }

    public DialogueContext withRuntimeContext(List<String> runtimeContext) {
        return new DialogueContext(
            this.companion,
            this.player,
            this.message,
            this.relevantMemories,
            runtimeContext == null ? List.of() : List.copyOf(runtimeContext),
            this.emotionState,
            this.emotionIntensity,
            this.socialStyle,
            this.trustLevel,
            this.playerNickname
        );
    }

    public DialogueContext withEmotion(EmotionState emotion, double intensity) {
        return new DialogueContext(
            this.companion,
            this.player,
            this.message,
            this.relevantMemories,
            this.runtimeContextCodes,
            emotion == null ? EmotionState.CALM : emotion,
            Math.max(0.0D, Math.min(1.0D, intensity)),
            this.socialStyle,
            this.trustLevel,
            this.playerNickname
        );
    }

    public DialogueContext withSocialStyle(SocialStyle style) {
        return new DialogueContext(
            this.companion,
            this.player,
            this.message,
            this.relevantMemories,
            this.runtimeContextCodes,
            this.emotionState,
            this.emotionIntensity,
            style == null ? SocialStyle.ADAPTIVE : style,
            this.trustLevel,
            this.playerNickname
        );
    }

    public DialogueContext withRelationship(int trust, String nickname) {
        return new DialogueContext(
            this.companion,
            this.player,
            this.message,
            this.relevantMemories,
            this.runtimeContextCodes,
            this.emotionState,
            this.emotionIntensity,
            this.socialStyle,
            Math.max(0, trust),
            nickname == null ? "" : nickname
        );
    }

    public String injectPlayerPreferences(PlayerPreferenceProfile profile) {
        if (profile == null) {
            return "";
        }
        return "dialogue:preferences:storage=" + safe(profile.storagePreference())
            + "|dialogue:preferences:gather=" + safe(profile.gatherPreference())
            + "|dialogue:preferences:farming=" + safe(profile.farmingPreference())
            + "|dialogue:preferences:explore=" + safe(profile.explorationPreference());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
