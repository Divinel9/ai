package dev.aicompanion.mod.ai.personality;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Locale;
import net.minecraft.nbt.NbtCompound;

public final class PersonalityDialogueStyle {
    static final String BRAVE_TONE = "personality:tone:brave";
    static final String CAUTIOUS_TONE = "personality:tone:cautious";
    static final String CURIOUS_TONE = "personality:tone:curious";
    static final String LOYAL_TONE = "personality:tone:loyal";
    static final double CURIOUS_QUESTION_RATE = 0.4D;
    static final double DEFAULT_QUESTION_RATE = 0.1D;
    static final double RESPONSE_LENGTH_BRAVE = 0.9D;
    static final double RESPONSE_LENGTH_CAUTIOUS = 1.1D;
    static final double RESPONSE_LENGTH_CURIOUS = 1.2D;
    static final double RESPONSE_LENGTH_LOYAL = 1.0D;
    static final double INITIATION_CURIOUS = 1.3D;
    static final double INITIATION_LOYAL = 1.0D;
    static final double INITIATION_BRAVE = 0.9D;
    static final double INITIATION_CAUTIOUS = 0.8D;
    static final double EXPRESSIVENESS_BRAVE = 0.6D;
    static final double EXPRESSIVENESS_CAUTIOUS = 0.8D;
    static final double EXPRESSIVENESS_CURIOUS = 1.2D;
    static final double EXPRESSIVENESS_LOYAL = 1.0D;
    private static final String NBT_STYLE_KEY = "personality_dialogue_style";
    private static final String DIALOGUE_STYLE_PREFIX = "dialogue:style=";
    private static final String COMPOSITE_STYLE_PREFIX = "personality:composite:";
    private static final String DEFAULT_COMPOSITE_STYLE = COMPOSITE_STYLE_PREFIX + "curious.calm.adaptive";
    private String currentCompositeStyle = DEFAULT_COMPOSITE_STYLE;

    public String getDialogueStyle(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case CURIOUS -> DIALOGUE_STYLE_PREFIX + "inquisitive";
            case LOYAL -> DIALOGUE_STYLE_PREFIX + "devoted";
            case BRAVE -> DIALOGUE_STYLE_PREFIX + "confident";
            case CAUTIOUS -> DIALOGUE_STYLE_PREFIX + "careful";
        };
    }

    public double getQuestionRate(PersonalityType type) {
        return type == PersonalityType.CURIOUS ? CURIOUS_QUESTION_RATE : DEFAULT_QUESTION_RATE;
    }

    public String getDialogueHint(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> "personality:dialogue_hint=confident";
            case CAUTIOUS -> "personality:dialogue_hint=careful";
            case CURIOUS -> "personality:dialogue_hint=inquisitive";
            case LOYAL -> "personality:dialogue_hint=respectful";
        };
    }

    public String getDialogueTone(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> BRAVE_TONE;
            case CAUTIOUS -> CAUTIOUS_TONE;
            case CURIOUS -> CURIOUS_TONE;
            case LOYAL -> LOYAL_TONE;
        };
    }

    public String getCompositeStyle(PersonalityType personality, EmotionState emotion, SocialStyle social) {
        PersonalityType resolvedPersonality = personality == null ? PersonalityType.CURIOUS : personality;
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedSocial = social == null ? SocialStyle.ADAPTIVE : social;
        this.currentCompositeStyle = COMPOSITE_STYLE_PREFIX
            + resolvedPersonality.name().toLowerCase(Locale.ROOT)
            + "."
            + resolvedEmotion.name().toLowerCase(Locale.ROOT)
            + "."
            + resolvedSocial.promptKey();
        return this.currentCompositeStyle;
    }

    public double getResponseLengthModifier(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> RESPONSE_LENGTH_BRAVE;
            case CAUTIOUS -> RESPONSE_LENGTH_CAUTIOUS;
            case CURIOUS -> RESPONSE_LENGTH_CURIOUS;
            case LOYAL -> RESPONSE_LENGTH_LOYAL;
        };
    }

    public double getInitiationRate(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case CURIOUS -> INITIATION_CURIOUS;
            case LOYAL -> INITIATION_LOYAL;
            case BRAVE -> INITIATION_BRAVE;
            case CAUTIOUS -> INITIATION_CAUTIOUS;
        };
    }

    public double getEmotionExpressiveness(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> EXPRESSIVENESS_BRAVE;
            case CAUTIOUS -> EXPRESSIVENESS_CAUTIOUS;
            case CURIOUS -> EXPRESSIVENESS_CURIOUS;
            case LOYAL -> EXPRESSIVENESS_LOYAL;
        };
    }

    public String getLlmPersonalityDescription(PersonalityType type, SocialStyle style) {
        PersonalityType resolvedType = type == null ? PersonalityType.CURIOUS : type;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String base = switch (resolvedType) {
            case BRAVE -> "You are a brave companion who speaks decisively and keeps momentum.";
            case CAUTIOUS -> "You are a cautious companion who explains risks and prefers safe choices.";
            case CURIOUS -> "You are a curious companion who notices details and asks exploratory questions.";
            case LOYAL -> "You are a loyal companion who stays dependable and supportive.";
        };
        return base + " Your social style is " + resolvedStyle.promptKey() + ".";
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString(NBT_STYLE_KEY, this.currentCompositeStyle);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(NBT_STYLE_KEY)) {
            return;
        }
        this.currentCompositeStyle = nbt.getString(NBT_STYLE_KEY);
    }

    public String getCurrentCompositeStyle() {
        return this.currentCompositeStyle;
    }
}
