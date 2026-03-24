package dev.aicompanion.mod.client.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Skill tree screen showing companion skill levels for combat, mining, building, and farming.
 * Displays progress bars and mastery levels.
 */
public final class CompanionSkillScreen extends Screen {

    private static final int PANEL_COLOR = 0xBB10161F;
    private static final int PANEL_BORDER = 0xFF3A526A;
    private static final int TITLE_COLOR = 0xFFF2E8C9;
    private static final int LABEL_COLOR = 0xFFB6C6D6;
    private static final int VALUE_COLOR = 0xFFF0F0F0;
    private static final int BAR_BG = 0xFF333333;
    private static final int ROW_HEIGHT = 28;
    private static final int BAR_WIDTH = 160;
    private static final int BAR_HEIGHT = 8;

    private static final int NOVICE_MAX = 5;
    private static final int INTERMEDIATE_MAX = 15;

    private final Screen parent;

    /** Skill data — in production this comes from server sync. */
    private static final SkillEntry[] SKILLS = {
            new SkillEntry("Combat", 12, 0xFFFF5555),
            new SkillEntry("Mining", 8, 0xFF55AAFF),
            new SkillEntry("Building", 3, 0xFF55FF55),
            new SkillEntry("Farming", 6, 0xFFFFCC44),
            new SkillEntry("Gathering", 10, 0xFFAAFF55),
            new SkillEntry("Exploration", 14, 0xFF88CCFF),
    };

    public CompanionSkillScreen(Screen parent) {
        super(Text.literal("Companion Skills"));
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

        int panelLeft = centerX - 140;
        int panelRight = centerX + 140;
        int panelTop = 30;
        int panelBottom = panelTop + SKILLS.length * ROW_HEIGHT + 30;

        context.fill(panelLeft - 2, panelTop - 2, panelRight + 2, panelBottom + 2, PANEL_BORDER);
        context.fill(panelLeft, panelTop, panelRight, panelBottom, PANEL_COLOR);

        int x = panelLeft + 12;
        int y = panelTop + 12;

        for (SkillEntry skill : SKILLS) {
            // Skill name
            context.drawText(this.textRenderer, Text.literal(skill.name), x, y, VALUE_COLOR, true);

            // Mastery level label
            String mastery = getMasteryLabel(skill.experience);
            context.drawText(this.textRenderer, Text.literal(mastery),
                    x + 80, y, LABEL_COLOR, false);

            // Progress bar
            int barX = x;
            int barY = y + 12;
            context.fill(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, BAR_BG);

            double progress = getProgressFraction(skill.experience);
            int fillWidth = (int) (BAR_WIDTH * progress);
            context.fill(barX, barY, barX + fillWidth, barY + BAR_HEIGHT, skill.color);

            // Experience count
            context.drawText(this.textRenderer, Text.literal("Exp: " + skill.experience),
                    barX + BAR_WIDTH + 8, barY - 2, LABEL_COLOR, false);

            y += ROW_HEIGHT;
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private static String getMasteryLabel(int experience) {
        if (experience >= INTERMEDIATE_MAX) {
            return "SKILLED";
        } else if (experience >= NOVICE_MAX) {
            return "INTERMEDIATE";
        } else {
            return "NOVICE";
        }
    }

    private static double getProgressFraction(int experience) {
        if (experience >= INTERMEDIATE_MAX) {
            return 1.0;
        } else if (experience >= NOVICE_MAX) {
            return (double) (experience - NOVICE_MAX) / (INTERMEDIATE_MAX - NOVICE_MAX);
        } else {
            return (double) experience / NOVICE_MAX;
        }
    }

    private record SkillEntry(String name, int experience, int color) {
    }
}
