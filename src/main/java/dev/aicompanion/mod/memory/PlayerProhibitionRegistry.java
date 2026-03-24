package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

/**
 * Stores player-defined prohibition rules.
 * The companion will refuse to perform prohibited actions
 * (e.g. "don't pick up dirt", "never attack wolves").
 */
public final class PlayerProhibitionRegistry {
    private static final String NBT_KEY = "Prohibitions";

    public enum Category {
        PICKUP,
        ATTACK,
        GATHER,
        BUILD,
        TRADE
    }

    private final Map<Category, Set<String>> prohibitions = new EnumMap<>(Category.class);

    public void addProhibition(String category, String targetId) {
        Category cat = parseCategory(category);
        if (cat == null || targetId == null || targetId.isBlank()) {
            return;
        }
        String resolved = resolveTarget(cat, targetId);
        this.prohibitions.computeIfAbsent(cat, ignored -> new LinkedHashSet<>()).add(resolved);
    }

    public void removeProhibition(String category, String targetId) {
        Category cat = parseCategory(category);
        if (cat == null || targetId == null || targetId.isBlank()) {
            return;
        }
        String resolved = resolveTarget(cat, targetId);
        Set<String> set = this.prohibitions.get(cat);
        if (set != null) {
            set.remove(resolved);
            if (set.isEmpty()) {
                this.prohibitions.remove(cat);
            }
        }
    }

    public boolean isProhibited(String category, String targetId) {
        Category cat = parseCategory(category);
        if (cat == null || targetId == null || targetId.isBlank()) {
            return false;
        }
        Set<String> set = this.prohibitions.get(cat);
        if (set == null || set.isEmpty()) {
            return false;
        }
        String normalized = targetId.toLowerCase(Locale.ROOT).replace("minecraft:", "");
        for (String prohibited : set) {
            if (normalized.contains(prohibited) || prohibited.contains(normalized)) {
                return true;
            }
        }
        return false;
    }

    public Set<String> getProhibitions(String category) {
        Category cat = parseCategory(category);
        if (cat == null) {
            return Collections.emptySet();
        }
        Set<String> set = this.prohibitions.get(cat);
        return set == null ? Collections.emptySet() : Collections.unmodifiableSet(set);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound root = new NbtCompound();
        for (Map.Entry<Category, Set<String>> entry : this.prohibitions.entrySet()) {
            NbtList list = new NbtList();
            for (String value : entry.getValue()) {
                list.add(NbtString.of(value));
            }
            root.put(entry.getKey().name(), list);
        }
        nbt.put(NBT_KEY, root);
    }

    public void readNbt(NbtCompound nbt) {
        this.prohibitions.clear();
        if (!nbt.contains(NBT_KEY)) {
            return;
        }
        NbtCompound root = nbt.getCompound(NBT_KEY);
        for (Category cat : Category.values()) {
            if (root.contains(cat.name())) {
                NbtList list = root.getList(cat.name(), NbtElement.STRING_TYPE);
                Set<String> set = new LinkedHashSet<>();
                for (int i = 0; i < list.size(); i++) {
                    set.add(list.getString(i));
                }
                if (!set.isEmpty()) {
                    this.prohibitions.put(cat, set);
                }
            }
        }
    }

    private static Category parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        try {
            return Category.valueOf(category.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String resolveTarget(Category cat, String targetId) {
        String normalized = targetId.toLowerCase(Locale.ROOT).trim();
        // Try to resolve Korean/English names to canonical IDs via RegistryLexicon
        if (cat == Category.ATTACK) {
            String resolved = RegistryLexicon.resolveEntity(normalized);
            return resolved.isBlank() ? normalized : resolved;
        }
        String resolvedItem = RegistryLexicon.resolveItem(normalized);
        if (!resolvedItem.isBlank()) {
            return resolvedItem;
        }
        String resolvedBlock = RegistryLexicon.resolveBlock(normalized);
        if (!resolvedBlock.isBlank()) {
            return resolvedBlock;
        }
        return normalized;
    }
}
