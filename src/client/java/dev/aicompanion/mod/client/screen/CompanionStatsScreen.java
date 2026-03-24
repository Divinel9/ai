package dev.aicompanion.mod.client.screen;

import dev.aicompanion.mod.client.ClientProfileState;
import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Stats overview screen showing companion statistics such as kills, blocks mined,
 * items gathered, relationship level, time spent together, and favorite activities.
 */
public final class CompanionStatsScreen extends Screen {

    private static final int PANEL_COLOR = 0xBB10161F;
    private static final int PANEL_BORDER = 0xFF3A526A;
    private static final int TITLE_COLOR = 0xFFF2E8C9;
    private static final int LABEL_COLOR = 0xFFB6C6D6;
    private static final int VALUE_COLOR = 0xFFF0F0F0;
    private static final int SECTION_COLOR = 0xFF55FFFF;
    private static final int ROW_HEIGHT = 14;

    private final Screen parent;

    public CompanionStatsScreen(Screen parent) {
        super(Text.literal("Companion Stats"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), btn -> this.close())
                .dimensions(this.width / 2 - 50, this.height - 28, 100, 20)
                .build());
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, 10, TITLE_COLOR);

        Optional<HudData> focused = ClientProfileState.focusedHudData();
        if (focused.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("No companion data available"), centerX, this.height / 2, LABEL_COLOR);
            super.render(context, mouseX, mouseY, delta);
            return;
        }
        HudData data = focused.get();

        int panelLeft = centerX - 140;
        int panelRight = centerX + 140;
        int panelTop = 30;
        int panelBottom = this.height - 38;

        // Panel background
        context.fill(panelLeft - 2, panelTop - 2, panelRight + 2, panelBottom + 2, PANEL_BORDER);
        context.fill(panelLeft, panelTop, panelRight, panelBottom, PANEL_COLOR);

        int x = panelLeft + 10;
        int y = panelTop + 10;

        // Companion name
        context.drawText(this.textRenderer, Text.literal(data.name()), x, y, TITLE_COLOR, true);
        y += ROW_HEIGHT + 4;

        // --- Combat Stats ---
        context.drawText(this.textRenderer, Text.literal("Combat"), x, y, SECTION_COLOR, true);
        y += ROW_HEIGHT;
        y = drawStat(context, x, y, "Health", (int) (data.healthPercent() * 100) + "%");
        y = drawStat(context, x, y, "Aggression", data.aggression());
        y += 6;

        // --- Activity Stats ---
        context.drawText(this.textRenderer, Text.literal("Activity"), x, y, SECTION_COLOR, true);
        y += ROW_HEIGHT;
        y = drawStat(context, x, y, "Current Task", data.task());
        y = drawStat(context, x, y, "Emotion", data.emotion());
        y += 6;

        // --- Personality ---
        context.drawText(this.textRenderer, Text.literal("Personality"), x, y, SECTION_COLOR, true);
        y += ROW_HEIGHT;
        y = drawStat(context, x, y, "Social Style", data.socialStyle());
        y = drawStat(context, x, y, "Talkativeness", data.talkativeness());
        y = drawStat(context, x, y, "Autonomy", data.autonomy());
        y += 6;

        // --- Runtime ---
        context.drawText(this.textRenderer, Text.literal("Runtime"), x, y, SECTION_COLOR, true);
        y += ROW_HEIGHT;
        String runtime = ClientProfileState.compactRuntime(data.runtimeSummary());
        if (runtime.length() > 40) {
            context.drawText(this.textRenderer, Text.literal(runtime.substring(0, 40)), x + 4, y, VALUE_COLOR, false);
            y += ROW_HEIGHT;
            context.drawText(this.textRenderer, Text.literal(runtime.substring(40)), x + 4, y, VALUE_COLOR, false);
        } else {
            context.drawText(this.textRenderer, Text.literal(runtime), x + 4, y, VALUE_COLOR, false);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private int drawStat(DrawContext context, int x, int y, String label, String value) {
        context.drawText(this.textRenderer, Text.literal("  " + label + ":"), x, y, LABEL_COLOR, false);
        String displayValue = value == null || value.isEmpty() ? "-" : value;
        context.drawText(this.textRenderer, Text.literal(displayValue),
                x + 100, y, VALUE_COLOR, false);
        return y + ROW_HEIGHT;
    }
}
