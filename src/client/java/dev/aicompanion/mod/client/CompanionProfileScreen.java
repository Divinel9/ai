package dev.aicompanion.mod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class CompanionProfileScreen extends Screen {
    private static final int PANEL_COLOR = 0xBB10161f;
    private static final int PANEL_BORDER = 0xFF3A526A;
    private static final int TITLE_COLOR = 0xFFF2E8C9;
    private static final int TEXT_COLOR = 0xFFF0F0F0;
    private static final int SUBTEXT_COLOR = 0xFFB6C6D6;

    public CompanionProfileScreen() {
        super(Text.literal("AI Companion Profile"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int outerLeft = Math.max(16, this.width / 2 - 170);
        int outerRight = Math.min(this.width - 16, this.width / 2 + 170);
        int top = 24;
        int bottom = this.height - 24;
        int gap = 8;
        int panelWidth = (outerRight - outerLeft - gap) / 2;

        drawPanel(context, outerLeft, top, outerLeft + panelWidth, bottom);
        drawPanel(context, outerLeft + panelWidth + gap, top, outerRight, bottom);

        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(ClientProfileState.title()), this.width / 2, 10, TITLE_COLOR);
        renderSection(context, outerLeft + 10, top + 10, "Status", ClientProfileState.statusLines());
        renderSection(context, outerLeft + panelWidth + gap + 10, top + 10, "Inventory", ClientProfileState.inventoryLines());

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderSection(DrawContext context, int x, int y, String title, String[] lines) {
        context.drawTextWithShadow(this.textRenderer, Text.literal(title), x, y, TITLE_COLOR);
        int lineY = y + 16;
        for (int i = 0; i < lines.length; i++) {
            int color = i == 0 ? TEXT_COLOR : SUBTEXT_COLOR;
            context.drawText(this.textRenderer, Text.literal(lines[i]), x, lineY, color, false);
            lineY += 12;
        }
    }

    private void drawPanel(DrawContext context, int left, int top, int right, int bottom) {
        context.fill(left, top, right, bottom, PANEL_COLOR);
        context.drawBorder(left, top, right - left, bottom - top, PANEL_BORDER);
    }
}
