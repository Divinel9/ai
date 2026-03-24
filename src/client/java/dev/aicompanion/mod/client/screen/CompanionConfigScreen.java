package dev.aicompanion.mod.client.screen;

import dev.aicompanion.mod.client.CompanionProfileScreen;
import dev.aicompanion.mod.config.CompanionConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/**
 * In-game settings GUI for the AI Companion mod.
 * Organized into three categories: API, Voice, and Behavior.
 * API keys are never entered through the GUI; the API section shows
 * environment-variable status only.
 */
public final class CompanionConfigScreen extends Screen {

    private static final int LABEL_COLOR = 0xF0F0F0;
    private static final int SECTION_COLOR = 0x55FFFF;
    private static final int HINT_COLOR = 0xA0A0A0;
    private static final int STATUS_OK_COLOR = 0x55FF55;
    private static final int STATUS_MISSING_COLOR = 0xFF5555;
    private static final int FIELD_WIDTH = 200;
    private static final int FIELD_HEIGHT = 20;
    private static final int ROW_HEIGHT = 26;

    private final Screen parent;
    private CompanionConfig editingConfig;

    // --- API fields (no key input; status-only) ---
    private ButtonWidget llmProviderButton;
    private TextFieldWidget openaiModelField;
    private TextFieldWidget openaiBaseUrlField;

    // --- Voice fields ---
    private ButtonWidget voiceEnabledButton;
    private ButtonWidget voiceLanguageButton;
    private TextFieldWidget ttsVoiceField;
    private TextFieldWidget ttsModelField;
    private TextFieldWidget ttsSpeedField;

    // --- Behavior fields ---
    private TextFieldWidget companionNameField;
    private ButtonWidget autonomyButton;
    private ButtonWidget talkativenessButton;
    private TextFieldWidget followDistanceField;

    // Scroll state
    private int scrollOffset;
    private static final int CONTENT_TOP = 36;
    private int contentHeight;

    private String statusMessage = "";
    private long statusMessageExpiry;

    // Cached env-var status strings
    private String openaiKeyStatus;
    private int openaiKeyStatusColor;
    private String claudeKeyStatus;
    private int claudeKeyStatusColor;

    public CompanionConfigScreen(Screen parent) {
        super(Text.translatable("screen.ai-companion.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.editingConfig = CompanionConfig.get().copy();
        this.scrollOffset = 0;
        refreshApiKeyStatus();
        rebuildWidgets();
    }

    private void refreshApiKeyStatus() {
        String openaiEnv = System.getenv("OPENAI_API_KEY");
        if (openaiEnv != null && !openaiEnv.isBlank()) {
            openaiKeyStatus = "OpenAI: \u2705 \uc5f0\uacb0\ub428";
            openaiKeyStatusColor = STATUS_OK_COLOR;
        } else {
            openaiKeyStatus = "OpenAI: \u274c \ubbf8\uc124\uc815 (OPENAI_API_KEY \ud658\uacbd\ubcc0\uc218\ub97c \uc124\uc815\ud558\uc138\uc694)";
            openaiKeyStatusColor = STATUS_MISSING_COLOR;
        }

        String claudeEnv = System.getenv("ANTHROPIC_API_KEY");
        if (claudeEnv != null && !claudeEnv.isBlank()) {
            claudeKeyStatus = "Claude: \u2705 \uc5f0\uacb0\ub428";
            claudeKeyStatusColor = STATUS_OK_COLOR;
        } else {
            claudeKeyStatus = "Claude: \u274c \ubbf8\uc124\uc815 (ANTHROPIC_API_KEY \ud658\uacbd\ubcc0\uc218\ub97c \uc124\uc815\ud558\uc138\uc694)";
            claudeKeyStatusColor = STATUS_MISSING_COLOR;
        }
    }

    private void rebuildWidgets() {
        this.clearChildren();

        int centerX = this.width / 2;
        int labelX = centerX - 160;
        int fieldX = centerX - 10;
        int y = CONTENT_TOP - scrollOffset;

        // ===== API Settings =====
        y += ROW_HEIGHT; // section header drawn in render

        // OpenAI key status (label only, no input)
        y += ROW_HEIGHT;

        // Claude key status (label only, no input)
        y += ROW_HEIGHT;

        // LLM Provider cycle button
        y += ROW_HEIGHT;
        this.llmProviderButton = ButtonWidget.builder(
                Text.literal("LLM: " + editingConfig.getLlmProvider()),
                btn -> {
                    String current = editingConfig.getLlmProvider();
                    String next = switch (current) {
                        case "OPENAI" -> "CLAUDE";
                        case "CLAUDE" -> "NONE";
                        default -> "OPENAI";
                    };
                    editingConfig.setLlmProvider(next);
                    btn.setMessage(Text.literal("LLM: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.llmProviderButton);

        // OpenAI Model
        y += ROW_HEIGHT;
        this.openaiModelField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("Model"));
        this.openaiModelField.setText(editingConfig.getOpenaiModel());
        this.addSelectableChild(this.openaiModelField);
        this.addDrawableChild(this.openaiModelField);

        // OpenAI Base URL
        y += ROW_HEIGHT;
        this.openaiBaseUrlField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("Base URL"));
        this.openaiBaseUrlField.setText(editingConfig.getOpenaiBaseUrl());
        this.addSelectableChild(this.openaiBaseUrlField);
        this.addDrawableChild(this.openaiBaseUrlField);

        // ===== Voice Settings =====
        y += ROW_HEIGHT + 6; // section gap
        y += ROW_HEIGHT; // section header

        // Voice enabled toggle
        y += ROW_HEIGHT;
        this.voiceEnabledButton = ButtonWidget.builder(
                Text.literal(editingConfig.isVoiceEnabled() ? "Voice: ON" : "Voice: OFF"),
                btn -> {
                    editingConfig.setVoiceEnabled(!editingConfig.isVoiceEnabled());
                    btn.setMessage(Text.literal(editingConfig.isVoiceEnabled() ? "Voice: ON" : "Voice: OFF"));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.voiceEnabledButton);

        // Voice language cycle
        y += ROW_HEIGHT;
        this.voiceLanguageButton = ButtonWidget.builder(
                Text.literal("Language: " + editingConfig.getVoiceLanguage()),
                btn -> {
                    String lang = editingConfig.getVoiceLanguage();
                    String next = "ko".equals(lang) ? "en" : "ko";
                    editingConfig.setVoiceLanguage(next);
                    btn.setMessage(Text.literal("Language: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.voiceLanguageButton);

        // TTS Voice
        y += ROW_HEIGHT;
        this.ttsVoiceField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("TTS Voice"));
        this.ttsVoiceField.setText(editingConfig.getTtsVoice());
        this.addSelectableChild(this.ttsVoiceField);
        this.addDrawableChild(this.ttsVoiceField);

        // TTS Model
        y += ROW_HEIGHT;
        this.ttsModelField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("TTS Model"));
        this.ttsModelField.setText(editingConfig.getTtsModel());
        this.addSelectableChild(this.ttsModelField);
        this.addDrawableChild(this.ttsModelField);

        // TTS Speed
        y += ROW_HEIGHT;
        this.ttsSpeedField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("TTS Speed"));
        this.ttsSpeedField.setText(String.valueOf(editingConfig.getTtsSpeed()));
        this.addSelectableChild(this.ttsSpeedField);
        this.addDrawableChild(this.ttsSpeedField);

        // ===== Behavior Settings =====
        y += ROW_HEIGHT + 6; // section gap
        y += ROW_HEIGHT; // section header

        // Companion default name
        y += ROW_HEIGHT;
        this.companionNameField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("Companion Name"));
        this.companionNameField.setText(editingConfig.getCompanionDefaultName());
        this.addSelectableChild(this.companionNameField);
        this.addDrawableChild(this.companionNameField);

        // Autonomy level cycle
        y += ROW_HEIGHT;
        this.autonomyButton = ButtonWidget.builder(
                Text.literal("Autonomy: " + editingConfig.getAutonomyLevel()),
                btn -> {
                    String current = editingConfig.getAutonomyLevel();
                    String next = switch (current) {
                        case "CLOSE_SUPPORT" -> "BALANCED";
                        case "BALANCED" -> "INDEPENDENT";
                        default -> "CLOSE_SUPPORT";
                    };
                    editingConfig.setAutonomyLevel(next);
                    btn.setMessage(Text.literal("Autonomy: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.autonomyButton);

        // Talkativeness cycle
        y += ROW_HEIGHT;
        this.talkativenessButton = ButtonWidget.builder(
                Text.literal("Talkativeness: " + editingConfig.getTalkativeness()),
                btn -> {
                    String current = editingConfig.getTalkativeness();
                    String next = switch (current) {
                        case "LOW" -> "MEDIUM";
                        case "MEDIUM" -> "HIGH";
                        default -> "LOW";
                    };
                    editingConfig.setTalkativeness(next);
                    btn.setMessage(Text.literal("Talkativeness: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.talkativenessButton);

        // Follow distance
        y += ROW_HEIGHT;
        this.followDistanceField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("Follow Distance"));
        this.followDistanceField.setText(String.valueOf(editingConfig.getFollowDistance()));
        this.addSelectableChild(this.followDistanceField);
        this.addDrawableChild(this.followDistanceField);

        // ===== Save / Cancel buttons =====
        y += ROW_HEIGHT + 10;
        this.contentHeight = y + scrollOffset - CONTENT_TOP + 40;

        int buttonY = this.height - 28;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Live Status"), btn -> {
                if (this.client != null) {
                    this.client.setScreen(new CompanionProfileScreen());
                }
            })
            .dimensions(centerX - 152, buttonY, 96, 20)
            .build());
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ai-companion.config.save"), btn -> saveAndClose())
            .dimensions(centerX - 50, buttonY, 96, 20)
            .build());
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ai-companion.config.cancel"), btn -> this.close())
            .dimensions(centerX + 52, buttonY, 96, 20)
            .build());
    }

    private TextFieldWidget createTextField(int x, int y, int w, int h, Text placeholder) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, w, h, placeholder);
        field.setMaxLength(512);
        return field;
    }

    private void saveAndClose() {
        // Transfer field values back to the editing config (no API keys)
        editingConfig.setOpenaiModel(openaiModelField.getText().trim());
        editingConfig.setOpenaiBaseUrl(openaiBaseUrlField.getText().trim());
        editingConfig.setTtsVoice(ttsVoiceField.getText().trim());
        editingConfig.setTtsModel(ttsModelField.getText().trim());

        try {
            editingConfig.setTtsSpeed(Double.parseDouble(ttsSpeedField.getText().trim()));
        } catch (NumberFormatException ignored) {
            // keep default
        }

        editingConfig.setCompanionDefaultName(companionNameField.getText().trim());

        try {
            editingConfig.setFollowDistance(Double.parseDouble(followDistanceField.getText().trim()));
        } catch (NumberFormatException ignored) {
            // keep default
        }

        CompanionConfig.apply(editingConfig);
        this.close();
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxScroll = Math.max(0, contentHeight - (this.height - CONTENT_TOP - 40));
        this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset - (int) (verticalAmount * 10)));
        rebuildWidgets();
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        // Title
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);

        int centerX = this.width / 2;
        int labelX = centerX - 160;
        int fieldX = centerX - 10;
        int y = CONTENT_TOP - scrollOffset;

        // ===== API Settings section =====
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("screen.ai-companion.config.section.api"), labelX, y + 5, SECTION_COLOR);

        // OpenAI key status
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal(openaiKeyStatus), labelX, y + 5, openaiKeyStatusColor);

        // Claude key status
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal(claudeKeyStatus), labelX, y + 5, claudeKeyStatusColor);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("LLM Provider"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("OpenAI Model"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Base URL"), labelX, y + 5, LABEL_COLOR);

        // ===== Voice Settings section =====
        y += ROW_HEIGHT + 6;
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("screen.ai-companion.config.section.voice"), labelX, y + 5, SECTION_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Voice Enabled"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Language"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("TTS Voice"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("TTS Model"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("TTS Speed"), labelX, y + 5, LABEL_COLOR);

        // ===== Behavior Settings section =====
        y += ROW_HEIGHT + 6;
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("screen.ai-companion.config.section.behavior"), labelX, y + 5, SECTION_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Default Name"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Autonomy"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Talkativeness"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Follow Distance"), labelX, y + 5, LABEL_COLOR);

        // Hint at the bottom
        context.drawCenteredTextWithShadow(this.textRenderer,
            Text.translatable("screen.ai-companion.config.hint"),
            this.width / 2, this.height - 42, HINT_COLOR);

        // Status message
        if (!statusMessage.isEmpty() && System.currentTimeMillis() < statusMessageExpiry) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(statusMessage),
                this.width / 2, this.height - 54, 0x55FF55);
        }

        super.render(context, mouseX, mouseY, delta);
    }
}
