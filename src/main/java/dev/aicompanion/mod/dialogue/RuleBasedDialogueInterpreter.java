package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public final class RuleBasedDialogueInterpreter implements DialogueInterpreter {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();

    private static final List<String> GREETING_KEYWORDS = List.of(
        "안녕", "하이", "헬로", "hello", "hi", "반가워", "왔어", "나야"
    );

    private static final List<String> FAREWELL_KEYWORDS = List.of(
        "잘 가", "이따 봐", "bye", "다음에 봐", "나 간다", "로그아웃"
    );

    private static final List<String> GRATITUDE_KEYWORDS = List.of(
        "고마워", "감사", "땡큐", "thank", "잘했어", "수고"
    );

    private static final List<String> APOLOGY_KEYWORDS = List.of(
        "미안", "미안해", "죄송", "잘못했어", "sorry"
    );

    private static final List<String> POSITIVE_EMOTION_KEYWORDS = List.of(
        "좋아", "좋다", "최고", "대박", "짱", "멋져", "기뻐", "재밌어", "재밌다", "신나"
    );

    private static final List<String> NEGATIVE_EMOTION_KEYWORDS = List.of(
        "싫어", "싫다", "별로", "짜증", "화나", "슬퍼", "무서워", "힘들어", "지루해"
    );

    private static final List<String> GREETING_RESPONSES = List.of(
        "안녕! 오늘도 같이 모험하자.",
        "왔구나! 기다리고 있었어.",
        "반가워! 뭐 할까?",
        "안녕! 준비됐어, 시작하자."
    );

    private static final List<String> FAREWELL_RESPONSES = List.of(
        "다음에 또 보자! 조심해서 가.",
        "잘 가! 여기서 기다리고 있을게.",
        "이따 봐! 다음에 같이 또 하자."
    );

    private static final List<String> GRATITUDE_RESPONSES = List.of(
        "별말을! 같이 하는 게 좋아.",
        "당연하지, 동료잖아!",
        "고맙긴, 내가 더 고마워."
    );

    private static final List<String> APOLOGY_RESPONSES = List.of(
        "괜찮아, 신경 쓰지 마.",
        "아냐, 전혀 괜찮아!",
        "별 일 아니야, 걱정 마."
    );

    private static final List<String> POSITIVE_RESPONSES = List.of(
        "나도 좋아! 기분 좋은 날이야.",
        "좋지! 오늘 뭔가 잘 될 것 같아.",
        "맞아, 최고야!"
    );

    private static final List<String> NEGATIVE_RESPONSES = List.of(
        "괜찮아? 내가 옆에 있을게.",
        "힘들면 잠깐 쉬어도 돼.",
        "걱정 마, 같이 하면 괜찮을 거야."
    );

    private static final List<String> GENERIC_RESPONSES = List.of(
        "음, 알겠어. 뭔가 필요하면 말해줘.",
        "그렇구나! 더 궁금한 거 있어?",
        "응, 듣고 있어. 다른 건?",
        "알겠어! 혹시 할 일 있으면 알려줘.",
        "오, 그래? 재미있네."
    );

    @Override
    public DialogueIntent interpret(DialogueContext context) {
        String normalized = this.normalizer.normalize(context.message());

        // Status / task report
        if (RegistryLexicon.matchesCurrentTask(normalized) || RegistryLexicon.matchesStatusReport(normalized)) {
            return reportIntent(context.message(), "status_report", "REPORT_STATUS", "fallback-status");
        }

        // Inventory report
        if (RegistryLexicon.matchesInventoryReport(normalized)) {
            return reportIntent(context.message(), "inventory_report", "REPORT_INVENTORY", "fallback-inventory");
        }

        // Wait / stop
        if (RegistryLexicon.matchesWait(normalized) || RegistryLexicon.matchesStopKeywords(normalized)) {
            return directiveIntent(
                DialogueIntentType.WAIT,
                context.message(),
                CompanionDirective.WAIT,
                "follow_positioning",
                "hold_position",
                "WAIT",
                "fallback-wait"
            );
        }

        // Follow
        if (RegistryLexicon.matchesFollow(normalized)) {
            return directiveIntent(
                DialogueIntentType.FOLLOW,
                context.message(),
                CompanionDirective.FOLLOW_PLAYER,
                "follow_positioning",
                "follow_player",
                "FOLLOW_PLAYER",
                "fallback-follow"
            );
        }

        // Greeting
        if (containsAny(normalized, GREETING_KEYWORDS)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "greeting",
                "CHAT",
                pickRandom(GREETING_RESPONSES),
                0.85D,
                "fallback-greeting"
            );
        }

        // Farewell
        if (RegistryLexicon.matchesFarewell(normalized) || containsAny(normalized, FAREWELL_KEYWORDS)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "farewell",
                "CHAT",
                pickRandom(FAREWELL_RESPONSES),
                0.85D,
                "fallback-farewell"
            );
        }

        // Gratitude
        if (containsAny(normalized, GRATITUDE_KEYWORDS)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "gratitude",
                "CHAT",
                pickRandom(GRATITUDE_RESPONSES),
                0.80D,
                "fallback-gratitude"
            );
        }

        // Apology
        if (containsAny(normalized, APOLOGY_KEYWORDS)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "apology",
                "CHAT",
                pickRandom(APOLOGY_RESPONSES),
                0.80D,
                "fallback-apology"
            );
        }

        // Positive emotion
        if (RegistryLexicon.matchesTonePositive(normalized) || containsAny(normalized, POSITIVE_EMOTION_KEYWORDS)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "positive_emotion",
                "CHAT",
                pickRandom(POSITIVE_RESPONSES),
                0.75D,
                "fallback-positive-emotion"
            );
        }

        // Negative emotion
        if (RegistryLexicon.matchesToneNegative(normalized) || containsAny(normalized, NEGATIVE_EMOTION_KEYWORDS)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "negative_emotion",
                "CHAT",
                pickRandom(NEGATIVE_RESPONSES),
                0.75D,
                "fallback-negative-emotion"
            );
        }

        // Positive confirmation (응, 그래, 오케이)
        if (RegistryLexicon.matchesPositiveConfirmation(normalized)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "affirmative",
                "CHAT",
                "알겠어! 계속 진행할게.",
                0.70D,
                "fallback-affirmative"
            );
        }

        // Negative confirmation (아니, 싫어)
        if (RegistryLexicon.matchesNegativeConfirmation(normalized)) {
            return conversationalIntent(
                context.message(),
                "conversation_social",
                "negative",
                "CHAT",
                "알겠어, 그럼 다른 건 뭐가 좋을까?",
                0.70D,
                "fallback-negative"
            );
        }

        // Generic fallback with varied responses
        return conversationalIntent(
            context.message(),
            "conversation_social",
            "generic",
            "CHAT",
            pickRandom(GENERIC_RESPONSES),
            0.3D,
            "fallback-freeform"
        );
    }

    private DialogueIntent conversationalIntent(
        String message,
        String family,
        String subaction,
        String canonicalAction,
        String generatedReply,
        double confidence,
        String rationale
    ) {
        return new DialogueIntent(
            DialogueIntentType.TALK,
            message,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of(family),
            Optional.of(subaction),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of(canonicalAction),
            Optional.of(generatedReply),
            confidence,
            rationale,
            List.of()
        );
    }

    private DialogueIntent directiveIntent(
        DialogueIntentType type,
        String message,
        CompanionDirective directive,
        String family,
        String subaction,
        String canonicalAction,
        String rationale
    ) {
        return new DialogueIntent(
            type,
            message,
            Optional.of(directive),
            Optional.empty(),
            Optional.of(AutonomyLevel.CLOSE_SUPPORT),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of(family),
            Optional.of(subaction),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of(canonicalAction),
            Optional.empty(),
            0.8D,
            rationale,
            List.of()
        );
    }

    private DialogueIntent reportIntent(String message, String subaction, String canonicalAction, String rationale) {
        return new DialogueIntent(
            DialogueIntentType.STATUS,
            message,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of("observation_reporting"),
            Optional.of(subaction),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of(canonicalAction),
            Optional.empty(),
            0.76D,
            rationale,
            List.of()
        );
    }

    private static boolean containsAny(String text, List<String> keywords) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        for (String keyword : keywords) {
            if (keyword != null && !keyword.isBlank() && lower.contains(keyword.toLowerCase(java.util.Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static String pickRandom(List<String> options) {
        if (options == null || options.isEmpty()) {
            return "";
        }
        return options.get(ThreadLocalRandom.current().nextInt(options.size()));
    }
}
