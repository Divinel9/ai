package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class DialoguePatternSkill {
    public static final int PATTERN_SUCCESS_THRESHOLD = 3;
    public static final double PATTERN_MATCH_THRESHOLD = 0.7D;

    private static final String NBT_PATTERNS = "Patterns";
    private static final String NBT_LAST_MATCH = "LastMatchStatus";

    public record DialoguePattern(
        String key,
        Set<String> tags,
        String response,
        int successCount,
        int totalCount,
        long lastUsedTick
    ) {
        public DialoguePattern {
            key = sanitize(key);
            tags = tags == null ? Set.of() : Set.copyOf(new LinkedHashSet<>(tags));
            response = response == null ? "" : response.trim();
            successCount = Math.max(0, successCount);
            totalCount = Math.max(successCount, totalCount);
            lastUsedTick = Math.max(0L, lastUsedTick);
        }

        public double successRate() {
            return this.totalCount <= 0 ? 0.0D : this.successCount / (double) this.totalCount;
        }
    }

    private final Map<String, DialoguePattern> patterns = new LinkedHashMap<>();
    private String lastMatchStatus = "dialogue.pattern:idle";

    public void recordPattern(
        CompanionEntity companion,
        String situationKey,
        Set<String> tags,
        String response,
        boolean success,
        long tick
    ) {
        String key = sanitize(situationKey);
        if (key.isBlank() || response == null || response.isBlank()) {
            return;
        }
        DialoguePattern existing = this.patterns.get(key);
        int successCount = existing == null ? 0 : existing.successCount();
        int totalCount = existing == null ? 0 : existing.totalCount();
        if (success) {
            successCount++;
        }
        totalCount++;
        DialoguePattern updated = new DialoguePattern(
            key,
            tags == null || tags.isEmpty() ? existing == null ? Set.of() : existing.tags() : tags,
            response,
            successCount,
            totalCount,
            tick
        );
        this.patterns.put(key, updated);
        this.lastMatchStatus = "dialogue.pattern:record:key=" + key + ":success=" + successCount + "/" + totalCount;
        if (companion != null && successCount >= PATTERN_SUCCESS_THRESHOLD) {
            registerAsSkill(companion, updated, tick);
        }
    }

    public String matchBestResponse(String situationKey, Set<String> currentTags, long tick) {
        String normalizedKey = sanitize(situationKey);
        Set<String> safeTags = currentTags == null ? Set.of() : Set.copyOf(currentTags);
        DialoguePattern best = null;
        double bestScore = 0.0D;
        for (DialoguePattern pattern : this.patterns.values()) {
            double score = similarity(normalizedKey, safeTags, pattern);
            if (score >= PATTERN_MATCH_THRESHOLD && score > bestScore) {
                best = pattern;
                bestScore = score;
            }
        }
        if (best == null) {
            this.lastMatchStatus = "dialogue.pattern:miss";
            return "";
        }
        this.patterns.put(best.key(), new DialoguePattern(best.key(), best.tags(), best.response(), best.successCount(), best.totalCount(), tick));
        this.lastMatchStatus = "dialogue.pattern:match:key=" + best.key() + ":score=" + formatDouble(bestScore);
        return best.response();
    }

    public int learnedPatternCount() {
        return this.patterns.size();
    }

    public String lastMatchStatus() {
        return this.lastMatchStatus;
    }

    public void decayUnused(long currentTick, long intervalTicks, double rate) {
        List<String> keys = new ArrayList<>(this.patterns.keySet());
        for (String key : keys) {
            DialoguePattern pattern = this.patterns.get(key);
            if (pattern == null || currentTick - pattern.lastUsedTick() < intervalTicks) {
                continue;
            }
            int decayedSuccess = (int) Math.max(0.0D, Math.round(pattern.successCount() * Math.max(0.0D, 1.0D - rate)));
            this.patterns.put(key, new DialoguePattern(key, pattern.tags(), pattern.response(), decayedSuccess, pattern.totalCount(), pattern.lastUsedTick()));
        }
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtList list = new NbtList();
        for (DialoguePattern pattern : this.patterns.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Key", pattern.key());
            entry.putString("Response", pattern.response());
            entry.putInt("SuccessCount", pattern.successCount());
            entry.putInt("TotalCount", pattern.totalCount());
            entry.putLong("LastUsedTick", pattern.lastUsedTick());
            NbtList tags = new NbtList();
            for (String tag : pattern.tags()) {
                tags.add(NbtString.of(tag));
            }
            entry.put("Tags", tags);
            list.add(entry);
        }
        nbt.put(NBT_PATTERNS, list);
        nbt.putString(NBT_LAST_MATCH, this.lastMatchStatus);
    }

    public void readNbt(NbtCompound nbt) {
        this.patterns.clear();
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_PATTERNS, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(NBT_PATTERNS, NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < list.size(); index++) {
                NbtCompound entry = list.getCompound(index);
                NbtList tags = entry.getList("Tags", NbtElement.STRING_TYPE);
                LinkedHashSet<String> restoredTags = new LinkedHashSet<>();
                for (int tagIndex = 0; tagIndex < tags.size(); tagIndex++) {
                    restoredTags.add(tags.getString(tagIndex));
                }
                DialoguePattern pattern = new DialoguePattern(
                    entry.getString("Key"),
                    restoredTags,
                    entry.getString("Response"),
                    entry.getInt("SuccessCount"),
                    entry.getInt("TotalCount"),
                    entry.getLong("LastUsedTick")
                );
                this.patterns.put(pattern.key(), pattern);
            }
        }
        this.lastMatchStatus = nbt.contains(NBT_LAST_MATCH) ? sanitize(nbt.getString(NBT_LAST_MATCH)) : "dialogue.pattern:idle";
    }

    public static Set<String> buildTags(CompanionEntity companion, String activityCode, long tick) {
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        if (companion != null) {
            EmotionState emotion = companion.getEmotionController().getCurrent();
            tags.add("emotion=" + (emotion == null ? EmotionState.CALM : emotion).name().toLowerCase(Locale.ROOT));
            SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
            tags.add("style=" + (style == null ? SocialStyle.ADAPTIVE : style).promptKey());
            tags.add("relationship=" + companion.getRelationshipState().relationshipLevel());
        }
        tags.add("hour=" + ((tick / 1000L) % 24L));
        if (activityCode != null && !activityCode.isBlank()) {
            tags.add("activity=" + sanitize(activityCode));
        }
        return Set.copyOf(tags);
    }

    private void registerAsSkill(CompanionEntity companion, DialoguePattern pattern, long tick) {
        String name = "dialogue_pattern_" + pattern.key();
        String code = "status:dialogue.pattern.reuse\nreturn:" + sanitize(pattern.response());
        SkillRecord skill = new SkillRecord(
            name,
            "dialogue_pattern:" + pattern.key(),
            code,
            Map.of("situation", "string:required"),
            pattern.successRate(),
            1,
            tick,
            tick,
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("dialogue", "pattern"),
            List.of()
        );
        companion.getLearningSystemManager().skillLibrary().store(skill);
        companion.getMemorySystem().registerLearnedSkill(name, "dialogue", "dialogue:pattern", "dialogue_pattern", tick);
    }

    private static double similarity(String situationKey, Set<String> currentTags, DialoguePattern pattern) {
        if (pattern == null) {
            return 0.0D;
        }
        double keyScore = pattern.key().equals(situationKey) ? 1.0D : sharedTokenRatio(splitTokens(pattern.key()), splitTokens(situationKey));
        double tagScore = currentTags.isEmpty() || pattern.tags().isEmpty() ? 0.0D : sharedTokenRatio(pattern.tags(), currentTags);
        double successBias = Math.min(1.0D, pattern.successRate());
        return (keyScore * 0.55D) + (tagScore * 0.30D) + (successBias * 0.15D);
    }

    private static double sharedTokenRatio(Set<String> left, Set<String> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0.0D;
        }
        long matches = left.stream().filter(right::contains).count();
        return matches / (double) Math.max(left.size(), right.size());
    }

    private static Set<String> splitTokens(String value) {
        LinkedHashSet<String> tokens = new LinkedHashSet<>();
        for (String token : sanitize(value).split("[_:|]")) {
            if (!token.isBlank()) {
                tokens.add(token);
            }
        }
        return Set.copyOf(tokens);
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
