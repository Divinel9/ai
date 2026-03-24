package dev.aicompanion.mod.client.screen;

import dev.aicompanion.mod.client.ClientProfileState;
import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Emotion history graph screen showing emotion changes over time.
 * Marks significant events and shows an average mood indicator.
 */
public final class CompanionEmotionHistoryScreen extends Screen {

    private static final int PANEL_COLOR = 0xBB10161F;
    private static final int PANEL_BORDER = 0xFF3A526A;
    private static final int TITLE_COLOR = 0xFFF2E8C9;
    private static final int LABEL_COLOR = 0xFFB6C6D6;
    private static final int AXIS_COLOR = 0xFF666666;
    private static final int GRID_COLOR = 0xFF333333;
    private static final int ROW_HEIGHT = 14;

    private static final Map<String, Integer> EMOTION_COLORS = new LinkedHashMap<>();

    static {
        EMOTION_COLORS.put("CALM", 0xFF88CC88);
        EMOTION_COLORS.put("ALERT", 0xFFFFAA00);
        EMOTION_COLORS.put("EXCITED", 0xFFFFDD44);
        EMOTION_COLORS.put("TIRED", 0xFF8888AA);
        EMOTION_COLORS.put("AFRAID", 0xFFFF4444);
        EMOTION_COLORS.put("HAPPY", 0xFFFF88AA);
        EMOTION_COLORS.put("SAD", 0xFF6688CC);
        EMOTION_COLORS.put("BORED", 0xFF999999);
    }

    private static final String[] EMOTION_ORDER = {
            "HAPPY", "EXCITED", "CALM", "BORED", "ALERT", "TIRED", "SAD", "AFRAID"
    };

    private final Screen parent;

    /** Timeline entries — in production these come from server-synced emotion history. */
    private final List<EmotionTimelineEntry> timeline = new ArrayList<>();

    public CompanionEmotionHistoryScreen(Screen parent) {
        super(Text.literal("Emotion History"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), btn -> this.close())
                .dimensions(this.width / 2 - 50, this.height - 28, 100, 20)
                .build());

        if (timeline.isEmpty()) {
            populateSampleTimeline();
        }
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

        // Current emotion from HUD
        Optional<HudData> focused = ClientProfileState.focusedHudData();
        String currentEmotion = focused.map(HudData::emotion).orElse("Unknown");
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Current: " + currentEmotion), centerX, 24, LABEL_COLOR);

        // Graph area
        int graphLeft = centerX - 160;
        int graphRight = centerX + 160;
        int graphTop = 44;
        int graphBottom = this.height - 100;

        // Panel
        context.fill(graphLeft - 2, graphTop - 2, graphRight + 2, graphBottom + 2, PANEL_BORDER);
        context.fill(graphLeft, graphTop, graphRight, graphBottom, PANEL_COLOR);

        // Draw grid lines
        int graphHeight = graphBottom - graphTop;
        int emotionCount = EMOTION_ORDER.length;
        int rowH = graphHeight / emotionCount;

        for (int i = 0; i <= emotionCount; i++) {
            int lineY = graphTop + i * rowH;
            context.fill(graphLeft, lineY, graphRight, lineY + 1, GRID_COLOR);
            if (i < emotionCount) {
                String label = EMOTION_ORDER[i];
                int color = EMOTION_COLORS.getOrDefault(label, 0xFFCCCCCC);
                context.drawText(this.textRenderer, Text.literal(label.toLowerCase(Locale.ROOT)),
                        graphLeft - 40, lineY + rowH / 2 - 4, color, false);
            }
        }

        // Draw timeline bars
        if (!timeline.isEmpty()) {
            int graphWidth = graphRight - graphLeft;
            int barWidth = Math.max(2, graphWidth / timeline.size());

            for (int i = 0; i < timeline.size(); i++) {
                EmotionTimelineEntry entry = timeline.get(i);
                int emotionIdx = getEmotionIndex(entry.emotion);
                int barX = graphLeft + i * barWidth;
                int barY = graphTop + emotionIdx * rowH + 2;
                int barBottomY = barY + rowH - 4;
                int color = EMOTION_COLORS.getOrDefault(entry.emotion.toUpperCase(Locale.ROOT), 0xFFCCCCCC);

                context.fill(barX, barY, barX + barWidth - 1, barBottomY, color);

                // Mark significant events
                if (entry.significant) {
                    context.fill(barX, graphTop - 4, barX + barWidth - 1, graphTop, 0xFFFFFF00);
                }
            }
        }

        // Average mood indicator
        String avgMood = calculateAverageMood();
        int avgColor = EMOTION_COLORS.getOrDefault(avgMood.toUpperCase(Locale.ROOT), 0xFFCCCCCC);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Average Mood: " + avgMood.toLowerCase(Locale.ROOT)),
                centerX, graphBottom + 10, avgColor);

        // Legend
        int legendY = graphBottom + 24;
        int legendX = graphLeft;
        for (Map.Entry<String, Integer> entry : EMOTION_COLORS.entrySet()) {
            context.fill(legendX, legendY, legendX + 8, legendY + 8, entry.getValue());
            context.drawText(this.textRenderer, Text.literal(entry.getKey().toLowerCase(Locale.ROOT)),
                    legendX + 10, legendY, LABEL_COLOR, false);
            legendX += 50;
            if (legendX > graphRight - 40) {
                legendX = graphLeft;
                legendY += 12;
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private int getEmotionIndex(String emotion) {
        String upper = emotion.toUpperCase(Locale.ROOT);
        for (int i = 0; i < EMOTION_ORDER.length; i++) {
            if (EMOTION_ORDER[i].equals(upper)) {
                return i;
            }
        }
        return EMOTION_ORDER.length / 2; // default to middle
    }

    private String calculateAverageMood() {
        if (timeline.isEmpty()) {
            return "CALM";
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (EmotionTimelineEntry entry : timeline) {
            String key = entry.emotion.toUpperCase(Locale.ROOT);
            counts.put(key, counts.getOrDefault(key, 0) + 1);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("CALM");
    }

    private void populateSampleTimeline() {
        timeline.add(new EmotionTimelineEntry("CALM", false));
        timeline.add(new EmotionTimelineEntry("CALM", false));
        timeline.add(new EmotionTimelineEntry("HAPPY", false));
        timeline.add(new EmotionTimelineEntry("HAPPY", false));
        timeline.add(new EmotionTimelineEntry("EXCITED", true));
        timeline.add(new EmotionTimelineEntry("ALERT", false));
        timeline.add(new EmotionTimelineEntry("ALERT", false));
        timeline.add(new EmotionTimelineEntry("AFRAID", true));
        timeline.add(new EmotionTimelineEntry("CALM", false));
        timeline.add(new EmotionTimelineEntry("TIRED", false));
        timeline.add(new EmotionTimelineEntry("BORED", false));
        timeline.add(new EmotionTimelineEntry("CALM", false));
        timeline.add(new EmotionTimelineEntry("HAPPY", true));
        timeline.add(new EmotionTimelineEntry("HAPPY", false));
        timeline.add(new EmotionTimelineEntry("CALM", false));
    }

    private record EmotionTimelineEntry(String emotion, boolean significant) {
    }
}
