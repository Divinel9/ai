package dev.aicompanion.mod.network;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record VoiceTranscriptC2SPayload(
    String locale,
    String transcript
) implements CustomPayload {
    public static final Id<VoiceTranscriptC2SPayload> ID = new Id<>(Identifier.of(AiCompanionMod.MOD_ID, "voice_transcript_c2s"));
    public static final PacketCodec<RegistryByteBuf, VoiceTranscriptC2SPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.string(16).cast(),
        VoiceTranscriptC2SPayload::locale,
        PacketCodecs.string(4096).cast(),
        VoiceTranscriptC2SPayload::transcript,
        VoiceTranscriptC2SPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
