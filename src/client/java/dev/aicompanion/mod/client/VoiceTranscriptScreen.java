package dev.aicompanion.mod.client;

import dev.aicompanion.mod.config.CompanionConfig;
import dev.aicompanion.mod.network.VoiceTranscriptC2SPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class VoiceTranscriptScreen extends Screen {
    private TextFieldWidget transcriptField;

    public VoiceTranscriptScreen() {
        super(Text.literal("음성 전사 입력"));
    }

    @Override
    protected void init() {
        this.transcriptField = new TextFieldWidget(this.textRenderer, this.width / 2 - 140, this.height / 2 - 10, 280, 20, Text.literal("전사 문장"));
        this.transcriptField.setMaxLength(512);
        this.transcriptField.setFocused(true);
        this.addSelectableChild(this.transcriptField);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("보내기"), button -> submit())
            .dimensions(this.width / 2 - 50, this.height / 2 + 20, 100, 20)
            .build());
        this.setInitialFocus(this.transcriptField);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 36, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("마이크 대신 전사 문장을 같은 런타임으로 보냅니다."), this.width / 2, this.height / 2 - 24, 0xB8C0CC);
        this.transcriptField.render(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
    }

    private void submit() {
        String transcript = this.transcriptField.getText().trim();
        if (!transcript.isBlank()) {
            String lang = CompanionConfig.get().getVoiceLanguage();
            ClientPlayNetworking.send(new VoiceTranscriptC2SPayload(lang != null ? lang : "ko", transcript));
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) {
                client.player.sendMessage(Text.literal("전사 문장을 동료 런타임으로 보냈어."), false);
            }
        }
        this.close();
    }
}
