package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.relationship.RelationshipDialogue;
import java.util.Locale;

public final class GreetingGenerator {
    static final String STATUS_GREET_MORNING = "dialogue:greet:morning";
    static final long MORNING_START_TICK = 0L;
    static final long MORNING_END_TICK = 6000L;
    static final String STATUS_GREET_EVENING = "dialogue:greet:evening";
    static final long EVENING_START_TICK = 6000L;
    static final String STATUS_GREET_POST_COMBAT = "dialogue:greet:post_combat";
    static final long LONG_ABSENCE_TICKS = 12000L;
    static final String STATUS_GREET_LONG_ABSENCE = "dialogue:greet:long_absence";
    private static final String TEMPLATE_GREETING_MORNING = "greeting_morning";
    private static final String TEMPLATE_GREETING_GENERAL = "greeting_general";
    private static final String TEMPLATE_GREETING_RETURN = "greeting_return";
    private static final String TEMPLATE_DAWN_GREETING = "dawn_greeting";
    private static final String TEMPLATE_MEMORY_RECALL = "proactive_memory_recall";
    private static final String TEMPLATE_POST_COMBAT = "proactive_post_combat";
    private static final String TEMPLATE_EMOTION_PREFIX = "emotion_";
    private static final int HIGH_TRUST_THRESHOLD = 80;
    private static final int LOW_TRUST_THRESHOLD = 25;
    private static final double MEMORY_INTENSITY_THRESHOLD = 0.45D;
    private static final String JOINER = " ";
    private static final String NICKNAME_SEPARATOR = ", ";

    private final EmotionDialogueToneMapper toneMapper = new EmotionDialogueToneMapper();
    private final RelationshipDialogue relationshipDialogue = new RelationshipDialogue();

    public String getMorningGreeting() {
        return STATUS_GREET_MORNING;
    }

    public String getEveningGreeting() {
        return STATUS_GREET_EVENING;
    }

    public String getPostCombatGreeting() {
        return STATUS_GREET_POST_COMBAT;
    }

    public String getLongAbsenceGreeting(long absentTicks) {
        return absentTicks >= LONG_ABSENCE_TICKS ? STATUS_GREET_LONG_ABSENCE : "";
    }

    public String generateGreeting(
        long worldTimeTicks,
        boolean recentCombat,
        long absentTicks,
        EmotionState emotion,
        double intensity,
        SocialStyle style,
        int trustLevel,
        boolean hasSharedMemory,
        String nickname
    ) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        if (isFirstMeeting(trustLevel, absentTicks, hasSharedMemory)) {
            return generateFirstMeetingGreeting(resolvedStyle, resolvedEmotion, trustLevel, nickname);
        }
        if (absentTicks >= LONG_ABSENCE_TICKS) {
            return generateReunionGreeting(absentTicks, trustLevel, resolvedEmotion, resolvedStyle, hasSharedMemory, nickname);
        }

        GreetingContextClassifier.GreetingContext greetingContext = GreetingContextClassifier.classify(
            worldTimeTicks,
            recentCombat,
            absentTicks >= GreetingContextClassifier.LONG_ABSENCE_THRESHOLD_TICKS
        );
        String baseGreeting = loadGreetingTemplate(selectGreetingTemplate(greetingContext, worldTimeTicks), trustLevel, resolvedStyle);
        String emotionFragment = selectEmotionFragment(resolvedEmotion, intensity, greetingContext);
        String memoryFragment = hasSharedMemory ? ResponseTemplateLoader.get(TEMPLATE_MEMORY_RECALL, "") : "";
        String combined = joinNonBlank(baseGreeting, emotionFragment, shouldAttachMemoryCue(absentTicks, intensity) ? memoryFragment : "");
        return applyGreetingStyle(combined, resolvedEmotion, intensity, resolvedStyle, trustLevel, nickname);
    }

    public String generateFirstMeetingGreeting(SocialStyle style, EmotionState emotion, int trustLevel, String nickname) {
        String greeting = loadGreetingTemplate(TEMPLATE_GREETING_GENERAL, Math.min(trustLevel, LOW_TRUST_THRESHOLD), style);
        return applyGreetingStyle(greeting, emotion, 0.15D, style, Math.min(trustLevel, LOW_TRUST_THRESHOLD), "");
    }

    public String generateReunionGreeting(
        long absentTicks,
        int trustLevel,
        EmotionState emotion,
        SocialStyle style,
        boolean hasSharedMemory,
        String nickname
    ) {
        String reunion = loadGreetingTemplate(TEMPLATE_GREETING_RETURN, trustLevel, style);
        String memoryCue = hasSharedMemory ? ResponseTemplateLoader.get(TEMPLATE_MEMORY_RECALL, "") : "";
        String combined = joinNonBlank(
            reunion,
            absentTicks >= GreetingContextClassifier.LONG_ABSENCE_THRESHOLD_TICKS ? memoryCue : ""
        );
        return applyGreetingStyle(combined, emotion, 0.55D, style, trustLevel, nickname);
    }

    private String selectGreetingTemplate(GreetingContextClassifier.GreetingContext context, long worldTimeTicks) {
        GreetingContextClassifier.GreetingContext resolved = context == null ? GreetingContextClassifier.GreetingContext.GENERAL : context;
        return switch (resolved) {
            case POST_COMBAT -> TEMPLATE_POST_COMBAT;
            case LONG_ABSENCE -> TEMPLATE_GREETING_RETURN;
            case MORNING -> isDawn(worldTimeTicks) ? TEMPLATE_DAWN_GREETING : TEMPLATE_GREETING_MORNING;
            case EVENING, GENERAL -> TEMPLATE_GREETING_GENERAL;
        };
    }

    private String loadGreetingTemplate(String key, int trustLevel, SocialStyle style) {
        String base = ResponseTemplateLoader.getWithStyle(
            key,
            ResponseTemplateLoader.get(key, key),
            style
        );
        return ResponseTemplateLoader.getWithRelation(key, base, trustLevel);
    }

    private String selectEmotionFragment(EmotionState emotion, double intensity, GreetingContextClassifier.GreetingContext greetingContext) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        if (resolved == EmotionState.CALM || intensity < MEMORY_INTENSITY_THRESHOLD) {
            return "";
        }
        if (greetingContext == GreetingContextClassifier.GreetingContext.POST_COMBAT
            && resolved != EmotionState.ALERT
            && resolved != EmotionState.AFRAID) {
            return "";
        }
        String key = TEMPLATE_EMOTION_PREFIX + resolved.name().toLowerCase(Locale.ROOT);
        return ResponseTemplateLoader.get(key, "");
    }

    private String applyGreetingStyle(
        String reply,
        EmotionState emotion,
        double intensity,
        SocialStyle style,
        int trustLevel,
        String nickname
    ) {
        EmotionDialogueToneMapper.ToneContext tone = this.toneMapper.buildToneContext(
            emotion == null ? EmotionState.CALM : emotion,
            intensity,
            style == null ? SocialStyle.ADAPTIVE : style
        );
        tone = this.toneMapper.adjustToneForRelationship(tone, trustLevel);
        String toned = this.toneMapper.applyToneToResponse(reply == null ? "" : reply, tone);
        if (trustLevel < HIGH_TRUST_THRESHOLD || nickname == null || nickname.isBlank()) {
            return toned;
        }
        String withNickname = this.relationshipDialogue.insertNickname("{nickname}" + NICKNAME_SEPARATOR + toned, nickname);
        return withNickname.isBlank() ? toned : withNickname;
    }

    private boolean isFirstMeeting(int trustLevel, long absentTicks, boolean hasSharedMemory) {
        return trustLevel <= LOW_TRUST_THRESHOLD && absentTicks <= 0L && !hasSharedMemory;
    }

    private boolean shouldAttachMemoryCue(long absentTicks, double intensity) {
        return absentTicks >= GreetingContextClassifier.GREETING_DEDUP_TICKS || intensity >= MEMORY_INTENSITY_THRESHOLD;
    }

    private boolean isDawn(long worldTimeTicks) {
        long daytime = Math.floorMod(worldTimeTicks, 24000L);
        return daytime >= MORNING_START_TICK && daytime <= MORNING_END_TICK;
    }

    private String joinNonBlank(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(JOINER);
            }
            builder.append(part.trim());
        }
        return builder.toString();
    }
}
