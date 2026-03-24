package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * 플레이어 가르침에 대한 피드백 시스템.
 * 학습한 내용을 추적하고, 적용 결과를 보고합니다.
 * "알겠어, 크리퍼한테 가까이 안 갈게" / "가르쳐준 대로 했더니 잘 됐어!"
 */
public final class TeachingFeedback {
    public static final String STATUS_TEACHING = "dialogue:teaching";
    public static final int MAX_TEACHINGS = 30;

    private static final List<String> ACKNOWLEDGE = List.of(
        "알겠어, %s!",
        "오 그렇구나, %s 기억할게!",
        "이해했어! %s.",
        "알았어, %s 안 할게.",
        "배웠어! %s."
    );
    private static final List<String> SUCCESS_REPORT = List.of(
        "가르쳐준 대로 했더니 잘 됐어!",
        "맞아, 그 방법이 효과 있었어!",
        "배운 대로 하니까 성공했어!",
        "고마워, 가르쳐준 게 도움이 됐어!",
        "역시 네 말이 맞았어!"
    );
    private static final List<String> FAILURE_REPORT = List.of(
        "가르쳐준 대로 했는데... 잘 안 됐어.",
        "음, 이번엔 안 됐어. 다시 해볼게.",
        "실패했어... 뭐가 잘못됐을까?",
        "안 됐어, 다른 방법이 있을까?"
    );

    private final Deque<Teaching> teachings = new ArrayDeque<>();
    private final Random random = new Random();

    public String acknowledgeTeaching(String teachingContent, SocialStyle style) {
        try {
            String content = teachingContent == null ? "" : teachingContent.trim();
            if (content.isBlank()) {
                return STATUS_TEACHING + ":empty";
            }

            this.teachings.addLast(new Teaching(content, false, 0));
            while (this.teachings.size() > MAX_TEACHINGS) {
                this.teachings.removeFirst();
            }

            String acknowledgement = String.format(
                ACKNOWLEDGE.get(this.random.nextInt(ACKNOWLEDGE.size())),
                summarizeTeaching(content)
            );
            return applyStyle(acknowledgement, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("TeachingFeedback: acknowledgeTeaching failed", e);
            return STATUS_TEACHING + ":ack:error";
        }
    }

    public String reportTeachingSuccess(String teachingContent, SocialStyle style) {
        try {
            markTeachingApplied(teachingContent, true);
            String report = SUCCESS_REPORT.get(this.random.nextInt(SUCCESS_REPORT.size()));
            return applyStyle(report, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("TeachingFeedback: reportTeachingSuccess failed", e);
            return STATUS_TEACHING + ":success:error";
        }
    }

    public String reportTeachingFailure(String teachingContent, SocialStyle style) {
        try {
            markTeachingApplied(teachingContent, false);
            String report = FAILURE_REPORT.get(this.random.nextInt(FAILURE_REPORT.size()));
            return applyStyle(report, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("TeachingFeedback: reportTeachingFailure failed", e);
            return STATUS_TEACHING + ":failure:error";
        }
    }

    public Optional<String> getTeachingForContext(String context) {
        try {
            String normalized = context == null ? "" : context.toLowerCase();
            for (Teaching teaching : this.teachings) {
                if (teaching.content().toLowerCase().contains(normalized) ||
                    normalized.contains(teaching.content().toLowerCase())) {
                    return Optional.of(teaching.content());
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("TeachingFeedback: getTeachingForContext failed", e);
            return Optional.empty();
        }
    }

    public int teachingCount() {
        return this.teachings.size();
    }

    public int appliedTeachingCount() {
        return (int) this.teachings.stream().filter(Teaching::applied).count();
    }

    public FeedbackSummary generateFeedbackSummary(String teachingContent, boolean success, int attempts, SocialStyle style) {
        String message;
        if (attempts <= 0) {
            message = acknowledgeTeaching(teachingContent, style);
        } else if (success) {
            message = reportTeachingSuccess(teachingContent, style);
        } else {
            message = reportTeachingFailure(teachingContent, style);
        }
        String masteryLevel = resolveMastery(success, attempts);
        return new FeedbackSummary(message, attempts > 0, masteryLevel);
    }

    private void markTeachingApplied(String content, boolean success) {
        String normalized = content == null ? "" : content.trim();
        Deque<Teaching> updated = new ArrayDeque<>();
        for (Teaching teaching : this.teachings) {
            if (teaching.content().equals(normalized)) {
                updated.addLast(new Teaching(teaching.content(), true, success ? teaching.successCount() + 1 : teaching.successCount()));
            } else {
                updated.addLast(teaching);
            }
        }
        this.teachings.clear();
        this.teachings.addAll(updated);
    }

    private String summarizeTeaching(String content) {
        if (content.length() <= 20) {
            return content;
        }
        return content.substring(0, 20) + "...";
    }

    private String applyStyle(String text, SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> text + " ㅎㅎ";
            case FAITHFUL -> text;
            case QUIET -> text.length() > 15 ? text.substring(0, 15) + "." : text;
            case FREEBIRD -> text + " 근데 내 방식대로도 해볼게~";
            case ADAPTIVE -> text;
        };
    }

    private record Teaching(String content, boolean applied, int successCount) {
    }

    public record FeedbackSummary(String message, boolean applied, String masteryLevel) {
    }

    private String resolveMastery(boolean success, int attempts) {
        if (attempts <= 0) {
            return "new";
        }
        if (success && attempts >= 3) {
            return "stable";
        }
        if (success) {
            return "learning";
        }
        return attempts >= 3 ? "struggling" : "retry";
    }
}
