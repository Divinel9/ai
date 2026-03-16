package dev.aicompanion.mod.network;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record VoicePlaybackS2CPayload(
    int companionEntityId,
    String transcript,
    byte[] audioBytes
) implements CustomPayload {
    public static final Id<VoicePlaybackS2CPayload> ID = new Id<>(Identifier.of(AiCompanionMod.MOD_ID, "voice_playback_s2c"));
    public static final PacketCodec<RegistryByteBuf, VoicePlaybackS2CPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.VAR_INT.cast(),
        VoicePlaybackS2CPayload::companionEntityId,
        PacketCodecs.string(4096).cast(),
        VoicePlaybackS2CPayload::transcript,
        PacketCodecs.byteArray(1024 * 1024).cast(),
        VoicePlaybackS2CPayload::audioBytes,
        VoicePlaybackS2CPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
