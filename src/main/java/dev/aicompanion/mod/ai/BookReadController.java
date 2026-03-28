package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WrittenBookContentComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Text;

/**
 * Read written books: read book contents, summarize to player, remember book contents.
 */
public final class BookReadController {
    private static final int CHECK_INTERVAL = 400;
    private static final int MAX_REMEMBERED_BOOKS = 16;

    private int cooldown;
    private final List<String> rememberedBookTitles = new ArrayList<>();

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            if (companion.getWorld().isClient()) return;

            ItemStack mainHand = companion.getMainHandStack();
            if (mainHand.isOf(Items.WRITTEN_BOOK)) {
                readBook(companion, mainHand);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[BookReadController] tick: {}", e.getMessage());
        }
    }

    private void readBook(CompanionEntity companion, ItemStack bookStack) {
        try {
            WrittenBookContentComponent content = bookStack.get(DataComponentTypes.WRITTEN_BOOK_CONTENT);
            if (content == null) return;

            String title = content.title().raw();
            if (this.rememberedBookTitles.contains(title)) return;

            StringBuilder summary = new StringBuilder();
            List<RawFilteredPair<Text>> pages = content.pages();
            for (int i = 0; i < Math.min(pages.size(), 3); i++) {
                String pageText = pages.get(i).raw().getString();
                if (summary.length() > 0) summary.append(" ");
                summary.append(pageText, 0, Math.min(pageText.length(), 50));
            }

            if (this.rememberedBookTitles.size() >= MAX_REMEMBERED_BOOKS) {
                this.rememberedBookTitles.remove(0);
            }
            this.rememberedBookTitles.add(title);

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "interaction:read_book:" + title);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                "Read book '" + title + "': " + summary,
                3, companion.getWorld().getTime(), companion.getBlockPos());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[BookReadController] readBook: {}", e.getMessage());
        }
    }

    public String execute(CompanionEntity companion) {
        try {
            ItemStack mainHand = companion.getMainHandStack();
            if (!mainHand.isOf(Items.WRITTEN_BOOK)) return "error:no_book_in_hand";
            readBook(companion, mainHand);
            return "interaction:book_read:success";
        } catch (Exception e) {
            return "error:book_read_failed";
        }
    }

    public List<String> getRememberedBookTitles() {
        return List.copyOf(this.rememberedBookTitles);
    }
}
