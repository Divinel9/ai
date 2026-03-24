package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class SocialLearningEngine {
    public static final int MAX_RESPONSE_RECORDS = 128;
    public static final int MAX_TOPIC_RECORDS = 64;
    public static final float LIKE_BOOST = 0.15F;
    public static final float DISLIKE_PENALTY = 0.2F;
    public static final float MAX_PREFERENCE = 1.0F;
    public static final float MIN_PREFERENCE = -1.0F;

    private static final String RESPONSE_PREFS_KEY = "ResponsePreferences";
    private static final String TOPIC_PREFS_KEY = "TopicPreferences";
    private static final String HUMOR_STYLE_KEY = "HumorStyle";
    private static final String COMM_STYLE_KEY = "CommunicationStyle";
    private static final String TYPE_KEY = "Type";
    private static final String SCORE_KEY = "Score";
    private static final String HITS_KEY = "Hits";

    private final Map<String, Float> responsePreferences = new LinkedHashMap<>();
    private final Map<String, Float> topicPreferences = new LinkedHashMap<>();
    private String humorStyle = "balanced";
    private String communicationStyle = "friendly";
    private String lastStatus = "social.learning:idle";

    public void recordResponseReaction(String responseType, boolean liked) {
        try {
            if (responseType == null || responseType.isBlank()) {
                return;
            }
            String normalized = responseType.trim().toLowerCase(Locale.ROOT);
            float current = this.responsePreferences.getOrDefault(normalized, 0.0F);
            float delta = liked ? LIKE_BOOST : -DISLIKE_PENALTY;
            float newScore = Math.max(MIN_PREFERENCE, Math.min(MAX_PREFERENCE, current + delta));
            this.responsePreferences.put(normalized, newScore);
            while (this.responsePreferences.size() > MAX_RESPONSE_RECORDS) {
                String oldest = this.responsePreferences.keySet().iterator().next();
                this.responsePreferences.remove(oldest);
            }
            this.lastStatus = "social.learning:response=" + normalized + ":liked=" + liked;
        } catch (Exception e) {
            this.lastStatus = "social.learning:error=" + e.getMessage();
        }
    }

    public void recordTopicEngagement(String topic, boolean engaged) {
        try {
            if (topic == null || topic.isBlank()) {
                return;
            }
            String normalized = topic.trim().toLowerCase(Locale.ROOT);
            float current = this.topicPreferences.getOrDefault(normalized, 0.0F);
            float delta = engaged ? LIKE_BOOST : -DISLIKE_PENALTY;
            float newScore = Math.max(MIN_PREFERENCE, Math.min(MAX_PREFERENCE, current + delta));
            this.topicPreferences.put(normalized, newScore);
            while (this.topicPreferences.size() > MAX_TOPIC_RECORDS) {
                String oldest = this.topicPreferences.keySet().iterator().next();
                this.topicPreferences.remove(oldest);
            }
            this.lastStatus = "social.learning:topic=" + normalized + ":engaged=" + engaged;
        } catch (Exception e) {
            this.lastStatus = "social.learning:topic_error=" + e.getMessage();
        }
    }

    public void learnHumorStyle(String style) {
        try {
            if (style != null && !style.isBlank()) {
                this.humorStyle = style.trim().toLowerCase(Locale.ROOT);
                this.lastStatus = "social.learning:humor_style=" + this.humorStyle;
            }
        } catch (Exception e) {
            this.lastStatus = "social.learning:humor_error=" + e.getMessage();
        }
    }

    public void learnCommunicationStyle(String style) {
        try {
            if (style != null && !style.isBlank()) {
                this.communicationStyle = style.trim().toLowerCase(Locale.ROOT);
                this.lastStatus = "social.learning:comm_style=" + this.communicationStyle;
            }
        } catch (Exception e) {
            this.lastStatus = "social.learning:comm_error=" + e.getMessage();
        }
    }

    public float getResponsePreference(String responseType) {
        try {
            if (responseType == null) {
                return 0.0F;
            }
            return this.responsePreferences.getOrDefault(responseType.trim().toLowerCase(Locale.ROOT), 0.0F);
        } catch (Exception e) {
            return 0.0F;
        }
    }

    public float getTopicPreference(String topic) {
        try {
            if (topic == null) {
                return 0.0F;
            }
            return this.topicPreferences.getOrDefault(topic.trim().toLowerCase(Locale.ROOT), 0.0F);
        } catch (Exception e) {
            return 0.0F;
        }
    }

    public Optional<String> getPreferredTopic() {
        try {
            return this.topicPreferences.entrySet().stream()
                .filter(e -> e.getValue() > 0.0F)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public Optional<String> getPreferredResponseType() {
        try {
            return this.responsePreferences.entrySet().stream()
                .filter(e -> e.getValue() > 0.0F)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public String humorStyle() {
        return this.humorStyle;
    }

    public String communicationStyle() {
        return this.communicationStyle;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList responseList = new NbtList();
        for (Map.Entry<String, Float> entry : this.responsePreferences.entrySet()) {
            NbtCompound e = new NbtCompound();
            e.putString(TYPE_KEY, entry.getKey());
            e.putFloat(SCORE_KEY, entry.getValue());
            responseList.add(e);
        }
        nbt.put(RESPONSE_PREFS_KEY, responseList);

        NbtList topicList = new NbtList();
        for (Map.Entry<String, Float> entry : this.topicPreferences.entrySet()) {
            NbtCompound e = new NbtCompound();
            e.putString(TYPE_KEY, entry.getKey());
            e.putFloat(SCORE_KEY, entry.getValue());
            topicList.add(e);
        }
        nbt.put(TOPIC_PREFS_KEY, topicList);
        nbt.putString(HUMOR_STYLE_KEY, this.humorStyle);
        nbt.putString(COMM_STYLE_KEY, this.communicationStyle);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.responsePreferences.clear();
            this.topicPreferences.clear();
            if (nbt.contains(RESPONSE_PREFS_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(RESPONSE_PREFS_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_RESPONSE_RECORDS; i++) {
                    NbtCompound entry = list.getCompound(i);
                    this.responsePreferences.put(entry.getString(TYPE_KEY), entry.getFloat(SCORE_KEY));
                }
            }
            if (nbt.contains(TOPIC_PREFS_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(TOPIC_PREFS_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_TOPIC_RECORDS; i++) {
                    NbtCompound entry = list.getCompound(i);
                    this.topicPreferences.put(entry.getString(TYPE_KEY), entry.getFloat(SCORE_KEY));
                }
            }
            if (nbt.contains(HUMOR_STYLE_KEY)) {
                this.humorStyle = nbt.getString(HUMOR_STYLE_KEY);
            }
            if (nbt.contains(COMM_STYLE_KEY)) {
                this.communicationStyle = nbt.getString(COMM_STYLE_KEY);
            }
        } catch (Exception e) {
            this.lastStatus = "social.learning:load_error=" + e.getMessage();
        }
    }
}
