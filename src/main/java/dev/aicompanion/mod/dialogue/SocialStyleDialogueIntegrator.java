package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class SocialStyleDialogueIntegrator {
    public static final double PLAYFUL_TALK_FREQ = 1.5D;
    public static final double PLAYFUL_HUMOR_CHANCE = 0.3D;
    public static final double PLAYFUL_MISCHIEF_CHANCE = 0.2D;
    public static final double PLAYFUL_BANTER_CHANCE = 0.15D;
    public static final double PLAYFUL_SILENCE_THRESHOLD = 600.0D;
    public static final double FAITHFUL_TALK_FREQ = 1.0D;
    public static final double FAITHFUL_HUMOR_CHANCE = 0.05D;
    public static final double FAITHFUL_MISCHIEF_CHANCE = 0.0D;
    public static final double FAITHFUL_BANTER_CHANCE = 0.03D;
    public static final double FAITHFUL_SILENCE_THRESHOLD = 1200.0D;
    public static final double QUIET_TALK_FREQ = 0.3D;
    public static final double QUIET_HUMOR_CHANCE = 0.0D;
    public static final double QUIET_MISCHIEF_CHANCE = 0.0D;
    public static final double QUIET_BANTER_CHANCE = 0.0D;
    public static final double QUIET_SILENCE_THRESHOLD = 6000.0D;
    public static final double FREEBIRD_TALK_FREQ = 1.3D;
    public static final double FREEBIRD_HUMOR_CHANCE = 0.15D;
    public static final double FREEBIRD_MISCHIEF_CHANCE = 0.15D;
    public static final double FREEBIRD_BANTER_CHANCE = 0.1D;
    public static final double FREEBIRD_SILENCE_THRESHOLD = 900.0D;
    public static final double REPORT_FREQ_FAITHFUL = 1.5D;
    public static final double REPORT_FREQ_QUIET = 0.3D;
    public static final double REPORT_FREQ_PLAYFUL = 1.0D;
    public static final double REPORT_FREQ_FREEBIRD = 0.7D;
    public static final double RESPONSE_LENGTH_QUIET = 0.5D;
    public static final double RESPONSE_LENGTH_PLAYFUL = 1.3D;
    public static final double RESPONSE_LENGTH_FAITHFUL = 1.0D;
    public static final double RESPONSE_LENGTH_FREEBIRD = 1.1D;
    public static final double EXCLAMATION_RATE_PLAYFUL = 0.4D;
    public static final double EXCLAMATION_RATE_QUIET = 0.02D;
    public static final double EXCLAMATION_RATE_FAITHFUL = 0.1D;
    public static final double EXCLAMATION_RATE_FREEBIRD = 0.3D;
    public static final double EXCLAMATION_RATE_ADAPTIVE = 0.15D;

    public record DialogueBehavior(
        double talkFreq,
        double humorChance,
        double mischiefChance,
        double banterChance,
        double silenceThreshold
    ) {
    }

    public record CombatDialogueConfig(double calloutFreq, double tauntChance, boolean retreatWarning) {
    }

    public DialogueBehavior getDialogueBehavior(SocialStyle style) {
        return getDialogueBehavior(style, null);
    }

    public DialogueBehavior getDialogueBehavior(SocialStyle style, PlayerStyleMirror mirror) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> new DialogueBehavior(
                PLAYFUL_TALK_FREQ,
                PLAYFUL_HUMOR_CHANCE,
                PLAYFUL_MISCHIEF_CHANCE,
                PLAYFUL_BANTER_CHANCE,
                PLAYFUL_SILENCE_THRESHOLD
            );
            case FAITHFUL -> new DialogueBehavior(
                FAITHFUL_TALK_FREQ,
                FAITHFUL_HUMOR_CHANCE,
                FAITHFUL_MISCHIEF_CHANCE,
                FAITHFUL_BANTER_CHANCE,
                FAITHFUL_SILENCE_THRESHOLD
            );
            case QUIET -> new DialogueBehavior(
                QUIET_TALK_FREQ,
                QUIET_HUMOR_CHANCE,
                QUIET_MISCHIEF_CHANCE,
                QUIET_BANTER_CHANCE,
                QUIET_SILENCE_THRESHOLD
            );
            case FREEBIRD -> new DialogueBehavior(
                FREEBIRD_TALK_FREQ,
                FREEBIRD_HUMOR_CHANCE,
                FREEBIRD_MISCHIEF_CHANCE,
                FREEBIRD_BANTER_CHANCE,
                FREEBIRD_SILENCE_THRESHOLD
            );
            case ADAPTIVE -> mirror == null
                ? new DialogueBehavior(
                    FAITHFUL_TALK_FREQ,
                    FAITHFUL_HUMOR_CHANCE,
                    FAITHFUL_MISCHIEF_CHANCE,
                    FAITHFUL_BANTER_CHANCE,
                    FAITHFUL_SILENCE_THRESHOLD
                )
                : mirror.getBlendedBehavior();
        };
    }

    public void applyStyle(
        SocialStyle style,
        ProactiveDialogueTrigger trigger,
        HumorInjector humor,
        MischiefSystem mischief,
        BanterSystem banter
    ) {
        applyStyle(style, null, trigger, humor, mischief, banter, null);
    }

    public void applyStyle(
        SocialStyle style,
        PlayerStyleMirror mirror,
        ProactiveDialogueTrigger trigger,
        HumorInjector humor,
        MischiefSystem mischief,
        BanterSystem banter,
        SilenceHandler silence
    ) {
        DialogueBehavior behavior = getDialogueBehavior(style, mirror);
        if (trigger != null) {
            trigger.applyDialogueBehavior(behavior);
        }
        if (humor != null) {
            humor.applyDialogueBehavior(behavior);
        }
        if (mischief != null) {
            mischief.applyDialogueBehavior(behavior);
        }
        if (banter != null) {
            banter.applyDialogueBehavior(behavior);
        }
        if (silence != null) {
            silence.applyDialogueBehavior(behavior);
        }
    }

    public CombatDialogueConfig adjustCombatDialogue(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> new CombatDialogueConfig(1.2D, 0.3D, false);
            case FAITHFUL -> new CombatDialogueConfig(1.0D, 0.05D, true);
            case QUIET -> new CombatDialogueConfig(0.4D, 0.0D, true);
            case FREEBIRD -> new CombatDialogueConfig(0.9D, 0.18D, false);
            case ADAPTIVE -> new CombatDialogueConfig(1.0D, 0.08D, true);
        };
    }

    public double adjustReportFrequency(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case FAITHFUL -> REPORT_FREQ_FAITHFUL;
            case QUIET -> REPORT_FREQ_QUIET;
            case PLAYFUL -> REPORT_FREQ_PLAYFUL;
            case FREEBIRD -> REPORT_FREQ_FREEBIRD;
            case ADAPTIVE -> REPORT_FREQ_FAITHFUL;
        };
    }

    public double adjustResponseLength(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case QUIET -> RESPONSE_LENGTH_QUIET;
            case PLAYFUL -> RESPONSE_LENGTH_PLAYFUL;
            case FAITHFUL -> RESPONSE_LENGTH_FAITHFUL;
            case FREEBIRD -> RESPONSE_LENGTH_FREEBIRD;
            case ADAPTIVE -> RESPONSE_LENGTH_FAITHFUL;
        };
    }

    public double adjustExclamationRate(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> EXCLAMATION_RATE_PLAYFUL;
            case QUIET -> EXCLAMATION_RATE_QUIET;
            case FAITHFUL -> EXCLAMATION_RATE_FAITHFUL;
            case FREEBIRD -> EXCLAMATION_RATE_FREEBIRD;
            case ADAPTIVE -> EXCLAMATION_RATE_ADAPTIVE;
        };
    }
}
