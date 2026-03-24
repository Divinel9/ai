package dev.aicompanion.mod.client.screen;

import dev.aicompanion.mod.client.ClientProfileState;
import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Personality configuration screen allowing players to view and change
 * personality type, social style, autonomy level, and talkativeness.
 */
public final class CompanionPersonalityScreen extends Screen {

    private static final int PANEL_COLOR = 0xBB10161F;
    private static final int PANEL_BORDER = 0xFF3A526A;
    private static final int TITLE_COLOR = 0xFFF2E8C9;
    private static final int LABEL_COLOR = 0xFFB6C6D6;
    private static final int VALUE_COLOR = 0xFFF0F0F0;
    private static final int SECTION_COLOR = 0xFF55FFFF;
    private static final int ROW_HEIGHT = 30;
    private static final int BUTTON_WIDTH = 140;
    private static final int BUTTON_HEIGHT = 20;

    private static final String[] PERSONALITY_TYPES = {"BRAVE", "CAUTIOUS", "CURIOUS", "LOYAL"};
    private static final String[] SOCIAL_STYLES = {"PLAYFUL", "FAITHFUL", "QUIET", "FREEBIRD", "ADAPTIVE"};
    private static final String[] AUTONOMY_LEVELS = {"CLOSE_SUPPORT", "BALANCED", "INDEPENDENT"};
    private static final String[] TALKATIVENESS_LEVELS = {"LOW", "MEDIUM", "HIGH"};

    private final Screen parent;

    private String selectedPersonality = "BRAVE";
    private String selectedSocialStyle = "FAITHFUL";
    private String selectedAutonomy = "BALANCED";
    private String selectedTalkativeness = "MEDIUM";

    public CompanionPersonalityScreen(Screen parent) {
        super(Text.literal("Companion Personality"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // Load current values from HUD data
        Optional<HudData> focused = ClientProfileState.focusedHudData();
        if (focused.isPresent()) {
            HudData data = focused.get();
            if (data.socialStyle() != null && !data.socialStyle().isEmpty()) {
                selectedSocialStyle = data.socialStyle().toUpperCase();
            }
            if (data.talkativeness() != null && !data.talkativeness().isEmpty()) {
                selectedTalkativeness = data.talkativeness().toUpperCase();
            }
            if (data.autonomy() != null && !data.autonomy().isEmpty()) {
                selectedAutonomy = data.autonomy().toUpperCase();
            }
        }

        int centerX = this.width / 2;
        int buttonX = centerX + 10;
        int y = 60;

        // Personality Type cycle
        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("Type: " + selectedPersonality),
                        btn -> {
                            selectedPersonality = cycleValue(PERSONALITY_TYPES, selectedPersonality);
                            btn.setMessage(Text.literal("Type: " + selectedPersonality));
                        })
                .dimensions(buttonX, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
        y += ROW_HEIGHT;

        // Social Style cycle
        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("Style: " + selectedSocialStyle),
                        btn -> {
                            selectedSocialStyle = cycleValue(SOCIAL_STYLES, selectedSocialStyle);
                            btn.setMessage(Text.literal("Style: " + selectedSocialStyle));
                        })
                .dimensions(buttonX, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
        y += ROW_HEIGHT;

        // Autonomy Level cycle
        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("Autonomy: " + selectedAutonomy),
                        btn -> {
                            selectedAutonomy = cycleValue(AUTONOMY_LEVELS, selectedAutonomy);
                            btn.setMessage(Text.literal("Autonomy: " + selectedAutonomy));
                        })
                .dimensions(buttonX, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
        y += ROW_HEIGHT;

        // Talkativeness Level cycle
        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("Talk: " + selectedTalkativeness),
                        btn -> {
                            selectedTalkativeness = cycleValue(TALKATIVENESS_LEVELS, selectedTalkativeness);
                            btn.setMessage(Text.literal("Talk: " + selectedTalkativeness));
                        })
                .dimensions(buttonX, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());

        // Back button
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), btn -> this.close())
                .dimensions(centerX - 50, this.height - 28, 100, 20)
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

        int panelLeft = centerX - 160;
        int panelRight = centerX + 160;
        int panelTop = 30;
        int panelBottom = this.height - 38;

        context.fill(panelLeft - 2, panelTop - 2, panelRight + 2, panelBottom + 2, PANEL_BORDER);
        context.fill(panelLeft, panelTop, panelRight, panelBottom, PANEL_COLOR);

        int labelX = panelLeft + 12;
        int y = 60;

        // Labels next to buttons
        context.drawText(this.textRenderer, Text.literal("Personality Type"), labelX, y + 5, LABEL_COLOR, false);
        y += ROW_HEIGHT;
        context.drawText(this.textRenderer, Text.literal("Social Style"), labelX, y + 5, LABEL_COLOR, false);
        y += ROW_HEIGHT;
        context.drawText(this.textRenderer, Text.literal("Autonomy Level"), labelX, y + 5, LABEL_COLOR, false);
        y += ROW_HEIGHT;
        context.drawText(this.textRenderer, Text.literal("Talkativeness"), labelX, y + 5, LABEL_COLOR, false);
        y += ROW_HEIGHT + 10;

        // Description area
        context.drawText(this.textRenderer, Text.literal("Descriptions:"), labelX, y, SECTION_COLOR, true);
        y += 14;
        context.drawText(this.textRenderer, Text.literal(getPersonalityDesc(selectedPersonality)),
                labelX + 4, y, VALUE_COLOR, false);
        y += 12;
        context.drawText(this.textRenderer, Text.literal(getSocialStyleDesc(selectedSocialStyle)),
                labelX + 4, y, VALUE_COLOR, false);

        super.render(context, mouseX, mouseY, delta);
    }

    private static String cycleValue(String[] values, String current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                return values[(i + 1) % values.length];
            }
        }
        return values[0];
    }

    private static String getPersonalityDesc(String type) {
        return switch (type) {
            case "BRAVE" -> "Fearless in combat, charges ahead";
            case "CAUTIOUS" -> "Careful, avoids danger when possible";
            case "CURIOUS" -> "Loves exploring, investigates everything";
            case "LOYAL" -> "Stays close, protects the owner";
            default -> "";
        };
    }

    private static String getSocialStyleDesc(String style) {
        return switch (style) {
            case "PLAYFUL" -> "Joking, exaggerating, sometimes cowardly";
            case "FAITHFUL" -> "Reliable, report-focused, stable";
            case "QUIET" -> "Few words, action-oriented";
            case "FREEBIRD" -> "Independent, sometimes rebellious";
            case "ADAPTIVE" -> "Adapts to player's style over time";
            default -> "";
        };
    }
}
