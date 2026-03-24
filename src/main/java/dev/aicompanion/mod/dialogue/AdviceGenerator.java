package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Random;

/**
 * 상황별 조언 생성기.
 * 체력, 시간대, 활동 등 상황에 따라 적절한 조언을 생성합니다.
 * 동료의 경험치/레벨에 따라 조언 수준이 달라집니다.
 */
public final class AdviceGenerator {
    public static final String STATUS_ADVICE = "dialogue:advice";
    public static final long ADVICE_COOLDOWN_TICKS = 1200L;
    private static final String TEMPLATE_ADVICE_HEALTH = "advice.health";
    private static final String TEMPLATE_ADVICE_NIGHT = "advice.night";
    private static final String TEMPLATE_ADVICE_MINING = "advice.mining";
    private static final String TEMPLATE_ADVICE_COMBAT = "advice.combat";

    private static final List<String> HEALTH_ADVICE = List.of(
        "포션 먹어!", "체력이 낮아, 조심해!", "고기라도 먹어서 회복해.",
        "위험해, 잠깐 뒤로 빠져.", "힐링 포션 있어?"
    );
    private static final List<String> NIGHT_ADVICE = List.of(
        "안에 들어가!", "밤이야, 몹 조심해.", "침대에서 자는 게 좋겠어.",
        "밖에 나가지 마.", "문 닫아!"
    );
    private static final List<String> MINING_ADVICE = List.of(
        "횃불 놓으면서 캐!", "밑으로 파지 마, 용암 나올 수 있어.",
        "양동이 챙겨.", "철 곡괭이 이상으로 캐야 다이아 나와.",
        "소리 들려? 동굴이 가까워."
    );
    private static final List<String> COMBAT_ADVICE = List.of(
        "방패 들어!", "거리 유지해!", "크리퍼 가까이 오면 뒤로 빠져.",
        "스켈레톤은 엄폐물 뒤에서 싸워.", "먹어서 체력 채워놓고 싸워."
    );
    private static final List<String> GENERAL_ADVICE = List.of(
        "아이템 정리 좀 하는 게 좋겠어.", "스폰 포인트 설정해 놨어?",
        "장비 수리해야 할 것 같은데.", "물 양동이 항상 들고 다녀."
    );

    private long lastAdviceTick = Long.MIN_VALUE;
    private final Random random = new Random();

    public boolean canAdvise(long currentTick) {
        if (this.lastAdviceTick == Long.MIN_VALUE) {
            return true;
        }
        return currentTick - this.lastAdviceTick >= ADVICE_COOLDOWN_TICKS;
    }

    public String generateHealthAdvice(float healthRatio) {
        try {
            if (healthRatio >= 0.5F) {
                return "";
            }
            String template = ResponseTemplateLoader.get(TEMPLATE_ADVICE_HEALTH, "");
            return template.isBlank() ? selectRandom(HEALTH_ADVICE) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AdviceGenerator: health advice failed", e);
            return STATUS_ADVICE + ":health:error";
        }
    }

    public String generateNightAdvice(boolean isNight, boolean isOutdoors) {
        try {
            if (!isNight || !isOutdoors) {
                return "";
            }
            String template = ResponseTemplateLoader.get(TEMPLATE_ADVICE_NIGHT, "");
            return template.isBlank() ? selectRandom(NIGHT_ADVICE) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AdviceGenerator: night advice failed", e);
            return STATUS_ADVICE + ":night:error";
        }
    }

    public String generateMiningAdvice() {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_ADVICE_MINING, "");
            return template.isBlank() ? selectRandom(MINING_ADVICE) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AdviceGenerator: mining advice failed", e);
            return STATUS_ADVICE + ":mining:error";
        }
    }

    public String generateCombatAdvice() {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_ADVICE_COMBAT, "");
            return template.isBlank() ? selectRandom(COMBAT_ADVICE) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AdviceGenerator: combat advice failed", e);
            return STATUS_ADVICE + ":combat:error";
        }
    }

    public String generateContextualAdvice(long currentTick, float healthRatio, boolean isNight,
                                           boolean isOutdoors, boolean isMining, boolean inCombat,
                                           SocialStyle style) {
        try {
            if (!canAdvise(currentTick)) {
                return "";
            }
            SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
            if (resolvedStyle == SocialStyle.QUIET) {
                return "";
            }

            String advice;
            if (healthRatio < 0.3F) {
                advice = generateHealthAdvice(healthRatio);
            } else if (inCombat) {
                advice = generateCombatAdvice();
            } else if (isMining) {
                advice = generateMiningAdvice();
            } else if (isNight && isOutdoors) {
                advice = generateNightAdvice(isNight, isOutdoors);
            } else {
                advice = selectRandom(GENERAL_ADVICE);
            }

            if (!advice.isBlank()) {
                this.lastAdviceTick = currentTick;
            }
            return advice;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AdviceGenerator: contextual advice failed", e);
            return STATUS_ADVICE + ":error";
        }
    }

    public void recordAdvice(long currentTick) {
        this.lastAdviceTick = currentTick;
    }

    public AdviceBundle generateAdviceBundle(
        long currentTick,
        float healthRatio,
        boolean isNight,
        boolean isOutdoors,
        boolean isMining,
        boolean inCombat,
        SocialStyle style
    ) {
        String advice = generateContextualAdvice(currentTick, healthRatio, isNight, isOutdoors, isMining, inCombat, style);
        String category = healthRatio < 0.3F
            ? "health"
            : inCombat
                ? "combat"
                : isMining
                    ? "mining"
                    : isNight && isOutdoors
                        ? "night"
                        : "general";
        return new AdviceBundle(advice, category, STATUS_ADVICE + ":category=" + category);
    }

    private String selectRandom(List<String> options) {
        return options.get(this.random.nextInt(options.size()));
    }

    public record AdviceBundle(String advice, String category, String statusCode) {
    }
}
