package dev.aicompanion.mod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class CompanionProfileScreen extends Screen {
    public CompanionProfileScreen() {
        super(Text.literal("AI 동료 프로필"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int y = 30;
        for (String line : ClientProfileState.lines()) {
            context.drawText(this.textRenderer, Text.literal(line), 24, y, 0xF0F0F0, false);
            y += 14;
        }
        super.render(context, mouseX, mouseY, delta);
    }
}
