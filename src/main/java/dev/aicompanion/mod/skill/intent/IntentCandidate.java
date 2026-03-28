package dev.aicompanion.mod.skill.intent;

import java.util.List;

/**
 * IntentSource가 IntentArena에 제출하는 후보.
 * Intent + 점수 + 생성 근거를 묶은 것.
 */
public record IntentCandidate(
        Intent intent,
        IntentScore score,
        List<String> evidence
) {
    public IntentCandidate {
        if (intent == null) throw new NullPointerException("intent required");
        if (score == null) score = IntentScore.zero();
        if (evidence == null) evidence = List.of();
    }

    public float aggregateScore() {
        return score.aggregate();
    }
}
