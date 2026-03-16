package dev.aicompanion.mod.network;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record VoiceAudioC2SPayload(
    String locale,
    byte[] audioBytes
) implements CustomPayload {
    public static final Id<VoiceAudioC2SPayload> ID = new Id<>(Identifier.of(AiCompanionMod.MOD_ID, "voice_audio_c2s"));
    public static final PacketCodec<RegistryByteBuf, VoiceAudioC2SPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.string(16).cast(),
        VoiceAudioC2SPayload::locale,
        PacketCodecs.byteArray(512 * 1024).cast(),
        VoiceAudioC2SPayload::audioBytes,
        VoiceAudioC2SPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
