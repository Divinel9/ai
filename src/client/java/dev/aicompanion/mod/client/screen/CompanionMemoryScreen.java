package dev.aicompanion.mod.client.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Memory browser screen that displays recent companion memories.
 * Supports filtering by type and searching by keyword.
 */
public final class CompanionMemoryScreen extends Screen {

    private static final int PANEL_COLOR = 0xBB10161F;
    private static final int PANEL_BORDER = 0xFF3A526A;
    private static final int TITLE_COLOR = 0xFFF2E8C9;
    private static final int LABEL_COLOR = 0xFFB6C6D6;
    private static final int ENTRY_COLOR = 0xFFF0F0F0;
    private static final int TYPE_COLOR = 0xFF88CCFF;
    private static final int TIME_COLOR = 0xFF999999;
    private static final int ROW_HEIGHT = 14;
    private static final int MAX_VISIBLE_ENTRIES = 15;

    private final Screen parent;
    private TextFieldWidget searchField;
    private int scrollOffset;
    private String filterType = "ALL";

    /** Memory entries for display. In production these come from the server; here we use placeholder data. */
    private final List<MemoryEntry> allEntries = new ArrayList<>();
    private List<MemoryEntry> filteredEntries = new ArrayList<>();

    private static final String[] FILTER_TYPES = {
            "ALL", "COMBAT", "GATHER", "EXPLORE", "BUILD", "OBSERVATION", "HAZARD", "COMMAND"
    };

    public CompanionMemoryScreen(Screen parent) {
        super(Text.literal("Companion Memories"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.scrollOffset = 0;

        // Search field
        int centerX = this.width / 2;
        this.searchField = new TextFieldWidget(this.textRenderer, centerX - 90, 28, 180, 16,
                Text.literal("Search..."));
        this.searchField.setMaxLength(64);
        this.searchField.setChangedListener(text -> applyFilters());
        this.addSelectableChild(this.searchField);
        this.addDrawableChild(this.searchField);

        // Filter type cycle button
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Filter: " + filterType), btn -> {
            int idx = 0;
            for (int i = 0; i < FILTER_TYPES.length; i++) {
                if (FILTER_TYPES[i].equals(filterType)) {
                    idx = i;
                    break;
                }
            }
            filterType = FILTER_TYPES[(idx + 1) % FILTER_TYPES.length];
            btn.setMessage(Text.literal("Filter: " + filterType));
            applyFilters();
        }).dimensions(centerX + 96, 28, 80, 16).build());

        // Back button
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), btn -> this.close())
                .dimensions(centerX - 50, this.height - 28, 100, 20)
                .build());

        // Populate sample entries if empty (in production, fetched from server)
        if (allEntries.isEmpty()) {
            populateSampleEntries();
        }
        applyFilters();
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxScroll = Math.max(0, filteredEntries.size() - MAX_VISIBLE_ENTRIES);
        this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset - (int) verticalAmount));
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, 10, TITLE_COLOR);

        int panelLeft = centerX - 180;
        int panelRight = centerX + 180;
        int panelTop = 50;
        int panelBottom = this.height - 38;

        context.fill(panelLeft - 2, panelTop - 2, panelRight + 2, panelBottom + 2, PANEL_BORDER);
        context.fill(panelLeft, panelTop, panelRight, panelBottom, PANEL_COLOR);

        if (filteredEntries.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("No memories found"), centerX, panelTop + 20, LABEL_COLOR);
        } else {
            int y = panelTop + 6;
            int end = Math.min(filteredEntries.size(), scrollOffset + MAX_VISIBLE_ENTRIES);
            for (int i = scrollOffset; i < end; i++) {
                MemoryEntry entry = filteredEntries.get(i);
                int x = panelLeft + 8;

                // Type tag
                context.drawText(this.textRenderer, Text.literal("[" + entry.type + "]"),
                        x, y, TYPE_COLOR, false);
                // Summary
                String summary = entry.summary.length() > 40
                        ? entry.summary.substring(0, 37) + "..."
                        : entry.summary;
                context.drawText(this.textRenderer, Text.literal(summary),
                        x + 80, y, ENTRY_COLOR, false);
                // Time
                context.drawText(this.textRenderer, Text.literal(entry.timeLabel),
                        panelRight - 50, y, TIME_COLOR, false);

                y += ROW_HEIGHT;
            }

            // Scroll indicator
            int total = filteredEntries.size();
            String scrollInfo = (scrollOffset + 1) + "-" + end + " / " + total;
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(scrollInfo),
                    centerX, panelBottom + 4, LABEL_COLOR);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void applyFilters() {
        String keyword = searchField != null ? searchField.getText().toLowerCase(Locale.ROOT).trim() : "";
        filteredEntries = new ArrayList<>();
        for (MemoryEntry entry : allEntries) {
            boolean typeMatch = "ALL".equals(filterType) || entry.type.equals(filterType);
            boolean keywordMatch = keyword.isEmpty()
                    || entry.summary.toLowerCase(Locale.ROOT).contains(keyword)
                    || entry.type.toLowerCase(Locale.ROOT).contains(keyword);
            if (typeMatch && keywordMatch) {
                filteredEntries.add(entry);
            }
        }
        scrollOffset = 0;
    }

    private void populateSampleEntries() {
        allEntries.add(new MemoryEntry("COMBAT", "Defeated zombie near village", "2m ago"));
        allEntries.add(new MemoryEntry("GATHER", "Collected 16 oak logs", "5m ago"));
        allEntries.add(new MemoryEntry("EXPLORE", "Discovered cave at -120, 64, 340", "8m ago"));
        allEntries.add(new MemoryEntry("OBSERVATION", "Player built shelter", "12m ago"));
        allEntries.add(new MemoryEntry("HAZARD", "Lava pool detected below", "15m ago"));
        allEntries.add(new MemoryEntry("COMMAND", "Ordered to follow", "20m ago"));
        allEntries.add(new MemoryEntry("BUILD", "Assisted building wall", "25m ago"));
        allEntries.add(new MemoryEntry("COMBAT", "Fought skeleton archer", "30m ago"));
    }

    private record MemoryEntry(String type, String summary, String timeLabel) {
    }
}
