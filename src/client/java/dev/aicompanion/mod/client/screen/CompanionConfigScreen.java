package dev.aicompanion.mod.client.screen;

import dev.aicompanion.mod.client.ClientProfileState;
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
    private String activeTab = "settings";
    private CompanionConfig editingConfig;

    // --- API fields (no key input; status-only) ---
    private ButtonWidget llmProviderButton;
    private ButtonWidget modelPresetButton;    // cycle button for OpenAI/Claude model presets
    private TextFieldWidget openaiModelField;  // kept for direct text entry (hidden when preset button active)
    private TextFieldWidget openaiBaseUrlField;

    // --- Ollama fields (visible only when provider == OLLAMA) ---
    private TextFieldWidget ollamaHostField;
    private TextFieldWidget ollamaPortField;
    private TextFieldWidget ollamaModelField;

    // --- Model preset lists ---
    private static final String[] OPENAI_MODELS = {
        "gpt-4.1-nano", "gpt-4.1-mini", "gpt-4.1", "gpt-4o-mini", "gpt-4o"
    };
    private static final String[] OPENAI_MODEL_LABELS = {
        "\ubaa8\ub378: gpt-4.1-nano (\uc800\ub834)",
        "\ubaa8\ub378: gpt-4.1-mini (\ucd94\ucc9c)",
        "\ubaa8\ub378: gpt-4.1 (\uace0\uae09)",
        "\ubaa8\ub378: gpt-4o-mini",
        "\ubaa8\ub378: gpt-4o"
    };
    private static final String[] CLAUDE_MODELS = {
        "claude-sonnet-4-6", "claude-haiku-4-5-20251001", "claude-opus-4-6"
    };
    private static final String[] CLAUDE_MODEL_LABELS = {
        "\ubaa8\ub378: Sonnet 4.6 (\ucd94\ucc9c)",
        "\ubaa8\ub378: Haiku 4.5 (\ube60\ub984)",
        "\ubaa8\ub378: Opus 4.6 (\ucd5c\uace0)"
    };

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

    // Profile panel colors (from CompanionProfileScreen)
    private static final int PANEL_BG_COLOR = 0xBB10161f;
    private static final int PANEL_BORDER_COLOR = 0xFF3A526A;
    private static final int TITLE_TEXT_COLOR = 0xFFF2E8C9;
    private static final int PROFILE_TEXT_COLOR = 0xFFF0F0F0;
    private static final int PROFILE_SUBTEXT_COLOR = 0xFFB6C6D6;

    public CompanionConfigScreen(Screen parent) {
        super(Text.translatable("screen.ai-companion.config.title"));
        this.parent = parent;
    }

    public void setActiveTab(String tab) {
        this.activeTab = tab;
    }

    @Override
    protected void init() {
        this.editingConfig = CompanionConfig.get().copy();
        this.scrollOffset = 0;
        refreshApiKeyStatus();
        rebuildWidgets();
    }

    private void refreshApiKeyStatus() {
        String openaiKey = dev.aicompanion.mod.config.CompanionConfig.resolveOpenAiApiKey();
        if (openaiKey != null && !openaiKey.isBlank()) {
            openaiKeyStatus = "OpenAI \ud0a4: \u2713 \ub4f1\ub85d\ub428";
            openaiKeyStatusColor = STATUS_OK_COLOR;
        } else {
            openaiKeyStatus = "OpenAI \ud0a4: \u2717 \ubbf8\ub4f1\ub85d";
            openaiKeyStatusColor = STATUS_MISSING_COLOR;
        }

        String claudeKey = dev.aicompanion.mod.config.CompanionConfig.resolveClaudeApiKey();
        if (claudeKey != null && !claudeKey.isBlank()) {
            claudeKeyStatus = "Claude \ud0a4: \u2713 \ub4f1\ub85d\ub428";
            claudeKeyStatusColor = STATUS_OK_COLOR;
        } else {
            claudeKeyStatus = "Claude \ud0a4: \u2717 \ubbf8\ub4f1\ub85d";
            claudeKeyStatusColor = STATUS_MISSING_COLOR;
        }
    }

    private String llmProviderLabel(String provider) {
        return switch (provider) {
            case "OPENAI" -> "AI \uc5d4\uc9c4: OpenAI";
            case "CLAUDE" -> "AI \uc5d4\uc9c4: Claude";
            case "OLLAMA" -> "AI \uc5d4\uc9c4: Ollama (\ub85c\uceec)";
            case "NONE" -> "AI \uc5d4\uc9c4: \uaebc\uc9d0";
            default -> "AI \uc5d4\uc9c4: " + provider;
        };
    }

    private boolean isOllama() {
        return "OLLAMA".equals(editingConfig.getLlmProvider());
    }

    private void rebuildWidgets() {
        this.clearChildren();

        int centerX = this.width / 2;

        // ===== Tab buttons at top =====
        int tabWidth = 100;
        int tabGap = 4;
        int tabY = 5;
        int tabStartX = centerX - tabWidth - tabGap / 2;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("settings".equals(activeTab) ? "\u00a7n\u2699 \uc124\uc815" : "\u2699 \uc124\uc815"),
                btn -> { activeTab = "settings"; rebuildWidgets(); })
            .dimensions(tabStartX, tabY, tabWidth, 20)
            .build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("profile".equals(activeTab) ? "\u00a7n\ud83d\udc64 \ub3d9\ubc18\uc790 \uc815\ubcf4" : "\ud83d\udc64 \ub3d9\ubc18\uc790 \uc815\ubcf4"),
                btn -> { activeTab = "profile"; rebuildWidgets(); })
            .dimensions(tabStartX + tabWidth + tabGap, tabY, tabWidth, 20)
            .build());

        if ("profile".equals(activeTab)) {
            rebuildProfileTab();
            return;
        }

        int labelX = centerX - 160;
        int fieldX = centerX - 10;
        int y = CONTENT_TOP - scrollOffset;

        // ===== AI Settings =====
        y += ROW_HEIGHT; // section header drawn in render

        // OpenAI key status (label only, no input)
        y += ROW_HEIGHT;

        // Claude key status (label only, no input)
        y += ROW_HEIGHT;

        // LLM Provider cycle button
        y += ROW_HEIGHT;
        this.llmProviderButton = ButtonWidget.builder(
                Text.literal(llmProviderLabel(editingConfig.getLlmProvider())),
                btn -> {
                    String current = editingConfig.getLlmProvider();
                    String next = switch (current) {
                        case "OPENAI" -> "CLAUDE";
                        case "CLAUDE" -> "OLLAMA";
                        case "OLLAMA" -> "NONE";
                        default -> "OPENAI";
                    };
                    editingConfig.setLlmProvider(next);
                    btn.setMessage(Text.literal(llmProviderLabel(next)));
                    rebuildWidgets();
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.llmProviderButton);

        // --- Model selection (provider-dependent) ---
        String provider = editingConfig.getLlmProvider();
        this.modelPresetButton = null;
        this.openaiModelField = null;
        this.ollamaHostField = null;
        this.ollamaPortField = null;
        this.ollamaModelField = null;

        if ("OPENAI".equals(provider)) {
            // OpenAI model cycle button
            y += ROW_HEIGHT;
            int openaiIdx = findModelIndex(OPENAI_MODELS, editingConfig.getOpenaiModel());
            this.modelPresetButton = ButtonWidget.builder(
                    Text.literal(OPENAI_MODEL_LABELS[openaiIdx]),
                    btn -> {
                        int cur = findModelIndex(OPENAI_MODELS, editingConfig.getOpenaiModel());
                        int next = (cur + 1) % OPENAI_MODELS.length;
                        editingConfig.setOpenaiModel(OPENAI_MODELS[next]);
                        btn.setMessage(Text.literal(OPENAI_MODEL_LABELS[next]));
                    })
                .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
                .build();
            this.addDrawableChild(this.modelPresetButton);

            // OpenAI Base URL
            y += ROW_HEIGHT;
            this.openaiBaseUrlField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
                Text.literal("\uc11c\ubc84 \uc8fc\uc18c"));
            this.openaiBaseUrlField.setText(editingConfig.getOpenaiBaseUrl());
            this.addSelectableChild(this.openaiBaseUrlField);
            this.addDrawableChild(this.openaiBaseUrlField);

        } else if ("CLAUDE".equals(provider)) {
            // Claude model cycle button
            y += ROW_HEIGHT;
            int claudeIdx = findModelIndex(CLAUDE_MODELS, editingConfig.getClaudeModel());
            this.modelPresetButton = ButtonWidget.builder(
                    Text.literal(CLAUDE_MODEL_LABELS[claudeIdx]),
                    btn -> {
                        int cur = findModelIndex(CLAUDE_MODELS, editingConfig.getClaudeModel());
                        int next = (cur + 1) % CLAUDE_MODELS.length;
                        editingConfig.setClaudeModel(CLAUDE_MODELS[next]);
                        btn.setMessage(Text.literal(CLAUDE_MODEL_LABELS[next]));
                    })
                .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
                .build();
            this.addDrawableChild(this.modelPresetButton);

            // OpenAI Base URL (hidden for Claude)
            this.openaiBaseUrlField = null;

        } else if ("OLLAMA".equals(provider)) {
            // Ollama model text field
            y += ROW_HEIGHT;
            this.ollamaModelField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
                Text.literal("Ollama \ubaa8\ub378\uba85"));
            this.ollamaModelField.setText(editingConfig.getOllamaModel());
            this.addSelectableChild(this.ollamaModelField);
            this.addDrawableChild(this.ollamaModelField);

            // Ollama host
            y += ROW_HEIGHT;
            this.ollamaHostField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
                Text.literal("Ollama \ud638\uc2a4\ud2b8"));
            this.ollamaHostField.setText(editingConfig.getOllamaHost());
            this.addSelectableChild(this.ollamaHostField);
            this.addDrawableChild(this.ollamaHostField);

            // Ollama port
            y += ROW_HEIGHT;
            this.ollamaPortField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
                Text.literal("Ollama \ud3ec\ud2b8"));
            this.ollamaPortField.setText(String.valueOf(editingConfig.getOllamaPort()));
            this.addSelectableChild(this.ollamaPortField);
            this.addDrawableChild(this.ollamaPortField);

            // OpenAI Base URL (hidden for Ollama)
            this.openaiBaseUrlField = null;

        } else {
            // NONE — no model UI
            this.openaiBaseUrlField = null;
        }

        // ===== Voice Settings =====
        y += ROW_HEIGHT + 6; // section gap
        y += ROW_HEIGHT; // section header

        // Voice enabled toggle
        y += ROW_HEIGHT;
        this.voiceEnabledButton = ButtonWidget.builder(
                Text.literal(editingConfig.isVoiceEnabled() ? "\uc74c\uc131: \ucf1c\uc9d0" : "\uc74c\uc131: \uaebc\uc9d0"),
                btn -> {
                    editingConfig.setVoiceEnabled(!editingConfig.isVoiceEnabled());
                    btn.setMessage(Text.literal(editingConfig.isVoiceEnabled() ? "\uc74c\uc131: \ucf1c\uc9d0" : "\uc74c\uc131: \uaebc\uc9d0"));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.voiceEnabledButton);

        // Voice language cycle
        y += ROW_HEIGHT;
        this.voiceLanguageButton = ButtonWidget.builder(
                Text.literal("\uc5b8\uc5b4: " + editingConfig.getVoiceLanguage()),
                btn -> {
                    String lang = editingConfig.getVoiceLanguage();
                    String next = "ko".equals(lang) ? "en" : "ko";
                    editingConfig.setVoiceLanguage(next);
                    btn.setMessage(Text.literal("\uc5b8\uc5b4: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.voiceLanguageButton);

        // TTS Voice
        y += ROW_HEIGHT;
        this.ttsVoiceField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("\ubaa9\uc18c\ub9ac"));
        this.ttsVoiceField.setText(editingConfig.getTtsVoice());
        this.addSelectableChild(this.ttsVoiceField);
        this.addDrawableChild(this.ttsVoiceField);

        // TTS Model
        y += ROW_HEIGHT;
        this.ttsModelField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("\uc74c\uc131 \ubaa8\ub378"));
        this.ttsModelField.setText(editingConfig.getTtsModel());
        this.addSelectableChild(this.ttsModelField);
        this.addDrawableChild(this.ttsModelField);

        // TTS Speed
        y += ROW_HEIGHT;
        this.ttsSpeedField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("\ub9d0\ud558\uae30 \uc18d\ub3c4"));
        this.ttsSpeedField.setText(String.valueOf(editingConfig.getTtsSpeed()));
        this.addSelectableChild(this.ttsSpeedField);
        this.addDrawableChild(this.ttsSpeedField);

        // ===== Behavior Settings =====
        y += ROW_HEIGHT + 6; // section gap
        y += ROW_HEIGHT; // section header

        // Companion default name
        y += ROW_HEIGHT;
        this.companionNameField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("\ub3d9\ubc18\uc790 \uc774\ub984"));
        this.companionNameField.setText(editingConfig.getCompanionDefaultName());
        this.addSelectableChild(this.companionNameField);
        this.addDrawableChild(this.companionNameField);

        // Autonomy level cycle
        y += ROW_HEIGHT;
        this.autonomyButton = ButtonWidget.builder(
                Text.literal("\uc790\uc728\uc131: " + editingConfig.getAutonomyLevel()),
                btn -> {
                    String current = editingConfig.getAutonomyLevel();
                    String next = switch (current) {
                        case "CLOSE_SUPPORT" -> "BALANCED";
                        case "BALANCED" -> "INDEPENDENT";
                        default -> "CLOSE_SUPPORT";
                    };
                    editingConfig.setAutonomyLevel(next);
                    btn.setMessage(Text.literal("\uc790\uc728\uc131: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.autonomyButton);

        // Talkativeness cycle
        y += ROW_HEIGHT;
        this.talkativenessButton = ButtonWidget.builder(
                Text.literal("\uc218\ub2e4: " + editingConfig.getTalkativeness()),
                btn -> {
                    String current = editingConfig.getTalkativeness();
                    String next = switch (current) {
                        case "LOW" -> "MEDIUM";
                        case "MEDIUM" -> "HIGH";
                        default -> "LOW";
                    };
                    editingConfig.setTalkativeness(next);
                    btn.setMessage(Text.literal("\uc218\ub2e4: " + next));
                })
            .dimensions(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT)
            .build();
        this.addDrawableChild(this.talkativenessButton);

        // Follow distance
        y += ROW_HEIGHT;
        this.followDistanceField = createTextField(fieldX, y, FIELD_WIDTH, FIELD_HEIGHT,
            Text.literal("\ub530\ub77c\uac00\uae30 \uac70\ub9ac"));
        this.followDistanceField.setText(String.valueOf(editingConfig.getFollowDistance()));
        this.addSelectableChild(this.followDistanceField);
        this.addDrawableChild(this.followDistanceField);

        // ===== Save / Cancel buttons =====
        y += ROW_HEIGHT + 10;
        this.contentHeight = y + scrollOffset - CONTENT_TOP + 40;

        int buttonY = this.height - 28;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("\uc800\uc7a5"), btn -> saveAndClose())
            .dimensions(centerX - 52, buttonY, 96, 20)
            .build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("\ucde8\uc18c"), btn -> this.close())
            .dimensions(centerX + 52, buttonY, 96, 20)
            .build());
    }

    private void rebuildProfileTab() {
        // Profile tab only has a close button at the bottom
        int centerX = this.width / 2;
        int buttonY = this.height - 28;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("\ub2eb\uae30"), btn -> this.close())
            .dimensions(centerX - 48, buttonY, 96, 20)
            .build());
        this.contentHeight = 0;
    }

    private TextFieldWidget createTextField(int x, int y, int w, int h, Text placeholder) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, w, h, placeholder);
        field.setMaxLength(512);
        return field;
    }

    private static int findModelIndex(String[] models, String current) {
        if (current != null) {
            for (int i = 0; i < models.length; i++) {
                if (models[i].equals(current)) {
                    return i;
                }
            }
        }
        return 0;
    }

    private void saveAndClose() {
        // Transfer field values back to the editing config (no API keys)
        // Model is already set via button click for OpenAI/Claude presets
        if (openaiBaseUrlField != null) {
            editingConfig.setOpenaiBaseUrl(openaiBaseUrlField.getText().trim());
        }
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

        // Ollama fields
        if (ollamaHostField != null) {
            editingConfig.setOllamaHost(ollamaHostField.getText().trim());
        }
        if (ollamaPortField != null) {
            try {
                editingConfig.setOllamaPort(Integer.parseInt(ollamaPortField.getText().trim()));
            } catch (NumberFormatException ignored) {
                // keep default
            }
        }
        if (ollamaModelField != null) {
            editingConfig.setOllamaModel(ollamaModelField.getText().trim());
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

        if ("profile".equals(activeTab)) {
            renderProfileTab(context, mouseX, mouseY, delta);
            return;
        }

        // Title
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);

        int centerX = this.width / 2;
        int labelX = centerX - 160;
        int fieldX = centerX - 10;
        int y = CONTENT_TOP - scrollOffset;

        // ===== AI Settings section =====
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("AI \uc124\uc815"), labelX, y + 5, SECTION_COLOR);

        // OpenAI key status
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal(openaiKeyStatus), labelX, y + 5, openaiKeyStatusColor);

        // Claude key status
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal(claudeKeyStatus), labelX, y + 5, claudeKeyStatusColor);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("AI \uc5d4\uc9c4"), labelX, y + 5, LABEL_COLOR);

        // --- Provider-dependent model labels ---
        String renderProvider = editingConfig.getLlmProvider();
        if ("OPENAI".equals(renderProvider)) {
            y += ROW_HEIGHT;
            context.drawTextWithShadow(this.textRenderer, Text.literal("OpenAI \ubaa8\ub378"), labelX, y + 5, LABEL_COLOR);

            y += ROW_HEIGHT;
            context.drawTextWithShadow(this.textRenderer, Text.literal("\uc11c\ubc84 \uc8fc\uc18c"), labelX, y + 5, LABEL_COLOR);

        } else if ("CLAUDE".equals(renderProvider)) {
            y += ROW_HEIGHT;
            context.drawTextWithShadow(this.textRenderer, Text.literal("Claude \ubaa8\ub378"), labelX, y + 5, LABEL_COLOR);

        } else if ("OLLAMA".equals(renderProvider)) {
            y += ROW_HEIGHT;
            context.drawTextWithShadow(this.textRenderer, Text.literal("Ollama \ubaa8\ub378\uba85"), labelX, y + 5, LABEL_COLOR);

            y += ROW_HEIGHT;
            context.drawTextWithShadow(this.textRenderer, Text.literal("Ollama \ud638\uc2a4\ud2b8"), labelX, y + 5, LABEL_COLOR);

            y += ROW_HEIGHT;
            context.drawTextWithShadow(this.textRenderer, Text.literal("Ollama \ud3ec\ud2b8"), labelX, y + 5, LABEL_COLOR);
        }

        // ===== Voice Settings section =====
        y += ROW_HEIGHT + 6;
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\uc74c\uc131 \uc124\uc815"), labelX, y + 5, SECTION_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\uc74c\uc131"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\uc5b8\uc5b4"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\ubaa9\uc18c\ub9ac"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\uc74c\uc131 \ubaa8\ub378"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\ub9d0\ud558\uae30 \uc18d\ub3c4"), labelX, y + 5, LABEL_COLOR);

        // ===== Behavior Settings section =====
        y += ROW_HEIGHT + 6;
        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\ud589\ub3d9 \uc124\uc815"), labelX, y + 5, SECTION_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\ub3d9\ubc18\uc790 \uc774\ub984"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\uc790\uc728\uc131"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\uc218\ub2e4"), labelX, y + 5, LABEL_COLOR);

        y += ROW_HEIGHT;
        context.drawTextWithShadow(this.textRenderer, Text.literal("\ub530\ub77c\uac00\uae30 \uac70\ub9ac"), labelX, y + 5, LABEL_COLOR);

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

    private void renderProfileTab(DrawContext context, int mouseX, int mouseY, float delta) {
        // Title
        context.drawCenteredTextWithShadow(this.textRenderer,
            Text.literal(ClientProfileState.title()), this.width / 2, 12, TITLE_TEXT_COLOR);

        int outerLeft = Math.max(16, this.width / 2 - 170);
        int outerRight = Math.min(this.width - 16, this.width / 2 + 170);
        int top = CONTENT_TOP;
        int bottom = this.height - 40;
        int gap = 8;
        int panelWidth = (outerRight - outerLeft - gap) / 2;

        // Left panel
        int leftPanelRight = outerLeft + panelWidth;
        context.fill(outerLeft, top, leftPanelRight, bottom, PANEL_BG_COLOR);
        context.drawBorder(outerLeft, top, panelWidth, bottom - top, PANEL_BORDER_COLOR);

        // Right panel
        int rightPanelLeft = outerLeft + panelWidth + gap;
        context.fill(rightPanelLeft, top, outerRight, bottom, PANEL_BG_COLOR);
        context.drawBorder(rightPanelLeft, top, outerRight - rightPanelLeft, bottom - top, PANEL_BORDER_COLOR);

        // Left panel: Status
        renderProfileSection(context, outerLeft + 10, top + 10, "\uc0c1\ud0dc", ClientProfileState.statusLines());

        // Right panel: Inventory
        renderProfileSection(context, rightPanelLeft + 10, top + 10, "\uc778\ubca4\ud1a0\ub9ac", ClientProfileState.inventoryLines());

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderProfileSection(DrawContext context, int x, int y, String title, String[] lines) {
        context.drawTextWithShadow(this.textRenderer, Text.literal(title), x, y, TITLE_TEXT_COLOR);
        int lineY = y + 16;
        for (int i = 0; i < lines.length; i++) {
            int color = i == 0 ? PROFILE_TEXT_COLOR : PROFILE_SUBTEXT_COLOR;
            context.drawText(this.textRenderer, Text.literal(lines[i]), x, lineY, color, false);
            lineY += 12;
        }
    }
}
