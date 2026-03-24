package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.network.VoicePlaybackS2CPayload;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ServerVoicePlaybackAdapter implements VoicePlaybackAdapter {
    private final ConcurrentMap<UUID, StreamingSpeechHandle> activeByPlayer = new ConcurrentHashMap<>();

    @Override
    public void play(CompanionEntity companion, StreamingSpeechHandle handle) {
        if (!(handle instanceof GeneratedSpeechHandle generatedHandle)) {
            return;
        }

        StreamingSpeechHandle previous = replaceActiveHandle(generatedHandle.playerUuid(), generatedHandle);
        if (previous != null && previous != generatedHandle) {
            previous.cancel();
        }

        generatedHandle.future().whenComplete((audio, throwable) -> {
            if (!isCurrentHandle(generatedHandle.playerUuid(), generatedHandle)) {
                return;
            }
            clearIfCurrent(generatedHandle.playerUuid(), generatedHandle);
            if (throwable != null) {
                Throwable cause = throwable instanceof CompletionException && throwable.getCause() != null
                    ? throwable.getCause()
                    : throwable;
                AiCompanionMod.LOGGER.warn("Voice playback synthesis failed.", cause);
                // TTS failed — fallback to text chat
                sendTextChatFallback(companion, generatedHandle.playerUuid(), generatedHandle.intendedText());
                return;
            }
            if (audio == null || audio.audioBytes() == null || audio.audioBytes().length == 0) {
                // TTS returned no audio — fallback to text chat
                String transcript = audio != null ? audio.transcript() : null;
                String fallbackText = transcript != null && !transcript.isBlank() ? transcript : generatedHandle.intendedText();
                sendTextChatFallback(companion, generatedHandle.playerUuid(), fallbackText);
                return;
            }
            if (companion.getServer() == null) {
                return;
            }

            ServerPlayerEntity player = companion.getServer().getPlayerManager().getPlayer(audio.playerUuid());
            if (player == null) {
                return;
            }

            ServerPlayNetworking.send(player, new VoicePlaybackS2CPayload(
                companion.getId(),
                audio.transcript(),
                audio.audioBytes()
            ));
        });
    }

    StreamingSpeechHandle replaceActiveHandle(UUID playerUuid, StreamingSpeechHandle handle) {
        return this.activeByPlayer.put(playerUuid, handle);
    }

    boolean isCurrentHandle(UUID playerUuid, StreamingSpeechHandle handle) {
        return this.activeByPlayer.get(playerUuid) == handle;
    }

    void clearIfCurrent(UUID playerUuid, StreamingSpeechHandle handle) {
        this.activeByPlayer.remove(playerUuid, handle);
    }

    private void sendTextChatFallback(CompanionEntity companion, UUID playerUuid, String replyText) {
        if (companion == null || companion.getServer() == null || playerUuid == null) {
            return;
        }
        ServerPlayerEntity player = companion.getServer().getPlayerManager().getPlayer(playerUuid);
        if (player == null) {
            return;
        }
        String displayName = companion.getDisplayName() != null
            ? companion.getDisplayName().getString()
            : "Companion";
        String message = replyText != null && !replyText.isBlank()
            ? replyText
            : "";
        if (message.isEmpty()) {
            return;
        }
        player.sendMessage(
            Text.literal("<" + displayName + "> " + message),
            false
        );
        AiCompanionMod.LOGGER.info("TTS fallback: sent text chat to player={}, text={}", player.getName().getString(), message);
    }
}