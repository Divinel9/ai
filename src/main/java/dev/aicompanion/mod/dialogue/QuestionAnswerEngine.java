package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.Locale;

public final class QuestionAnswerEngine {
    private final PreciseAnswerGenerator preciseAnswerGenerator = new PreciseAnswerGenerator();

    public AnswerLine answerQuestion(String question, String subject, int knownAmount, boolean exact, SocialStyle style) {
        String normalizedQuestion = normalize(question);
        String normalizedSubject = normalize(subject);
        String topic = inferTopic(normalizedQuestion, normalizedSubject);
        String answer = buildAnswer(normalizedQuestion, normalizedSubject, knownAmount, exact);
        double confidence = resolveConfidence(knownAmount, exact, answer);
        String delivery = applyStyle(answer, style);
        return new AnswerLine(delivery, topic, confidence);
    }

    private String buildAnswer(String question, String subject, int knownAmount, boolean exact) {
        if ((question.contains("how many") || question.contains("count") || question.contains("many")) && knownAmount >= 0) {
            return this.preciseAnswerGenerator.generateQuantifiedAnswer(subject, knownAmount);
        }
        if ((question.contains("health") || question.contains("level") || question.contains("value")) && knownAmount >= 0) {
            return this.preciseAnswerGenerator.generateStatAnswer(subject, knownAmount);
        }
        if (exact && knownAmount < 0) {
            return this.preciseAnswerGenerator.generateUncertainResponse(0.2D);
        }
        if (knownAmount >= 0) {
            return this.preciseAnswerGenerator.generateQuantifiedAnswer(subject, knownAmount);
        }
        return this.preciseAnswerGenerator.generateUncertainResponse(0.4D);
    }

    private String inferTopic(String question, String subject) {
        if (question.contains("where")) {
            return "location";
        }
        if (question.contains("how many") || question.contains("count")) {
            return "quantity";
        }
        if (question.contains("health") || question.contains("level") || question.contains("value")) {
            return "status";
        }
        return subject.isBlank() ? "general" : subject;
    }

    private double resolveConfidence(int knownAmount, boolean exact, String answer) {
        if (answer.equals(PreciseAnswerGenerator.UNCERTAIN_RESPONSE_CODE)) {
            return exact ? 0.2D : 0.35D;
        }
        if (answer.equals(PreciseAnswerGenerator.PARTIAL_RESPONSE_CODE)) {
            return 0.5D;
        }
        return knownAmount >= 0 ? 0.95D : 0.6D;
    }

    private String applyStyle(String answer, SocialStyle style) {
        return switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> answer + "|tone=light";
            case FAITHFUL -> answer + "|tone=plain";
            case QUIET -> answer + "|tone=brief";
            case FREEBIRD -> answer + "|tone=loose";
            case ADAPTIVE -> answer + "|tone=adaptive";
        };
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public record AnswerLine(String answer, String topic, double confidence) {
    }
}
