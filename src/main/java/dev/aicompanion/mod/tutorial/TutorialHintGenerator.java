package dev.aicompanion.mod.tutorial;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;

/**
 * Generates context-aware tutorial hints for the player using ResponseTemplateLoader
 * for localized text when available.
 */
public final class TutorialHintGenerator {

    private TutorialHintGenerator() {}

    /**
     * Returns a localized hint string for the given tutorial step.
     */
    public static String hintFor(TutorialStep step) {
        if (step == null) {
            return "";
        }
        return switch (step) {
            case SUMMON -> ResponseTemplateLoader.get(
                "tutorial.hint.summon",
                "데이터 칩을 우클릭하여 동료를 소환하세요!"
            );
            case GREETING -> ResponseTemplateLoader.get(
                "tutorial.hint.greeting",
                "동료에게 인사해보세요! 채팅으로 '안녕'이라고 말해보세요."
            );
            case FOLLOW -> ResponseTemplateLoader.get(
                "tutorial.hint.follow",
                "'따라와'라고 말하면 동료가 따라옵니다."
            );
            case GATHER -> ResponseTemplateLoader.get(
                "tutorial.hint.gather",
                "'나무 캐줘'라고 말해서 자원을 수집해보세요."
            );
            case COMBAT -> ResponseTemplateLoader.get(
                "tutorial.hint.combat",
                "적 근처에서 동료가 함께 싸울 거예요!"
            );
            case BUILD -> ResponseTemplateLoader.get(
                "tutorial.hint.build",
                "'집 지어줘'라고 말해서 건축을 시도해보세요."
            );
            case INVENTORY -> ResponseTemplateLoader.get(
                "tutorial.hint.inventory",
                "'인벤토리 보여줘'라고 말해서 동료 인벤토리를 확인하세요."
            );
        };
    }

    /**
     * Returns a congratulations message for completing a tutorial step.
     */
    public static String congratsFor(TutorialStep step) {
        if (step == null) {
            return "";
        }
        String key = "tutorial.congrats." + step.name().toLowerCase();
        return ResponseTemplateLoader.get(key, step.description() + " 단계를 완료했습니다!");
    }
}
