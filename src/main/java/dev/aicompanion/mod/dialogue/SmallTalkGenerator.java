package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 캐주얼 잡담 생성기.
 * 날씨, 시간대, 바이옴, 마크 상식 등 가벼운 대화를 생성합니다.
 * 쿨다운(600틱)으로 빈도 제한.
 */
public final class SmallTalkGenerator {
    public static final long COOLDOWN_TICKS = 600L;
    public static final String STATUS_SMALL_TALK = "dialogue:smalltalk";
    private static final String TEMPLATE_WEATHER = "smalltalk.weather";
    private static final String TEMPLATE_TIME = "smalltalk.time";
    private static final String TEMPLATE_BIOME = "smalltalk.biome";
    private static final String TEMPLATE_FUN_FACT = "smalltalk.funfact";

    private static final List<String> WEATHER_RAIN = List.of(
        "비가 오네...", "비 맞으면 안 되는데.", "비 오니까 우울하다."
    );
    private static final List<String> WEATHER_CLEAR = List.of(
        "날씨 좋다!", "오늘 날씨 딱 좋은데?", "햇살이 따뜻하다."
    );
    private static final List<String> WEATHER_THUNDER = List.of(
        "천둥이다! 무서워...", "번개 조심해!", "폭풍우가 심하다."
    );
    private static final List<String> TIME_NIGHT = List.of(
        "벌써 밤이네.", "밤이 됐다, 조심해야지.", "어두워지고 있어."
    );
    private static final List<String> TIME_DAWN = List.of(
        "해가 뜨고 있어!", "아침이다~", "새벽이 밝아오네."
    );
    private static final List<String> TIME_DAY = List.of(
        "낮이니까 활동하기 좋다.", "해가 중천이네.", "밝을 때 많이 해두자."
    );
    private static final List<String> TIME_DUSK = List.of(
        "해가 지고 있어.", "곧 어두워지겠다.", "노을이 예쁘다."
    );
    private static final List<String> BIOME_DESERT = List.of(
        "사막은 덥다...", "모래뿐이네.", "선인장 조심해."
    );
    private static final List<String> BIOME_SNOW = List.of(
        "눈이 예쁘다!", "춥다...", "눈사람 만들까?"
    );
    private static final List<String> BIOME_FOREST = List.of(
        "숲이 울창하다.", "나무가 많네.", "여기 경치 좋다."
    );
    private static final List<String> BIOME_OCEAN = List.of(
        "바다다!", "수영할까?", "물 깊은 데 조심해."
    );
    private static final List<String> BIOME_DEFAULT = List.of(
        "여기 분위기 좋다.", "새로운 곳이네.", "경치 구경 중~"
    );
    private static final List<String> FUN_FACTS = List.of(
        "다이아몬드는 Y좌표 -59에서 제일 잘 나온대.",
        "엔더맨은 물을 싫어해.",
        "크리퍼는 원래 돼지 모델 실수로 만들어졌대.",
        "고양이가 근처에 있으면 크리퍼가 도망간대.",
        "횃불을 물속에 놓으면 잠깐 공기가 생겨.",
        "좀비는 햇빛에 타지만 헬멧 쓰면 안 타.",
        "엔더 드래곤 알은 세상에 딱 하나야."
    );

    private long lastSmallTalkTick = Long.MIN_VALUE;
    private final Random random = new Random();

    public boolean canTalk(long currentTick) {
        if (this.lastSmallTalkTick == Long.MIN_VALUE) {
            return true;
        }
        return currentTick - this.lastSmallTalkTick >= COOLDOWN_TICKS;
    }

    public String generateWeatherComment(boolean isRaining, boolean isThundering) {
        try {
            if (isThundering) {
                return selectRandom(WEATHER_THUNDER);
            }
            if (isRaining) {
                return selectRandom(WEATHER_RAIN);
            }
            String template = ResponseTemplateLoader.get(TEMPLATE_WEATHER, "");
            return template.isBlank() ? selectRandom(WEATHER_CLEAR) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SmallTalkGenerator: weather comment failed", e);
            return STATUS_SMALL_TALK + ":weather:error";
        }
    }

    public String generateTimeComment(long timeOfDay) {
        try {
            if (timeOfDay >= 0 && timeOfDay < 3000) {
                return selectRandom(TIME_DAWN);
            }
            if (timeOfDay >= 3000 && timeOfDay < 12000) {
                return selectRandom(TIME_DAY);
            }
            if (timeOfDay >= 12000 && timeOfDay < 14000) {
                return selectRandom(TIME_DUSK);
            }
            String template = ResponseTemplateLoader.get(TEMPLATE_TIME, "");
            return template.isBlank() ? selectRandom(TIME_NIGHT) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SmallTalkGenerator: time comment failed", e);
            return STATUS_SMALL_TALK + ":time:error";
        }
    }

    public String generateBiomeComment(String biomeName) {
        try {
            String normalized = biomeName == null ? "" : biomeName.toLowerCase(Locale.ROOT);
            if (normalized.contains("desert")) {
                return selectRandom(BIOME_DESERT);
            }
            if (normalized.contains("snow") || normalized.contains("ice") || normalized.contains("frozen")) {
                return selectRandom(BIOME_SNOW);
            }
            if (normalized.contains("forest") || normalized.contains("taiga")) {
                return selectRandom(BIOME_FOREST);
            }
            if (normalized.contains("ocean") || normalized.contains("river") || normalized.contains("beach")) {
                return selectRandom(BIOME_OCEAN);
            }
            String template = ResponseTemplateLoader.get(TEMPLATE_BIOME, "");
            return template.isBlank() ? selectRandom(BIOME_DEFAULT) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SmallTalkGenerator: biome comment failed", e);
            return STATUS_SMALL_TALK + ":biome:error";
        }
    }

    public String generateFunFact() {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_FUN_FACT, "");
            return template.isBlank() ? selectRandom(FUN_FACTS) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SmallTalkGenerator: fun fact failed", e);
            return STATUS_SMALL_TALK + ":funfact:error";
        }
    }

    public String generate(long currentTick, boolean isRaining, boolean isThundering,
                           long timeOfDay, String biomeName, SocialStyle style) {
        try {
            if (!canTalk(currentTick)) {
                return "";
            }
            SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
            if (resolvedStyle == SocialStyle.QUIET) {
                return "";
            }
            int choice = this.random.nextInt(4);
            String result = switch (choice) {
                case 0 -> generateWeatherComment(isRaining, isThundering);
                case 1 -> generateTimeComment(timeOfDay);
                case 2 -> generateBiomeComment(biomeName);
                default -> generateFunFact();
            };
            this.lastSmallTalkTick = currentTick;
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SmallTalkGenerator: generate failed", e);
            return STATUS_SMALL_TALK + ":error";
        }
    }

    public void recordTalk(long currentTick) {
        this.lastSmallTalkTick = currentTick;
    }

    public DialogueSnippet generateContextualSmallTalk(
        long currentTick,
        boolean isRaining,
        boolean isThundering,
        long timeOfDay,
        String biomeName,
        SocialStyle style
    ) {
        String text = generate(currentTick, isRaining, isThundering, timeOfDay, biomeName, style);
        String topic = isThundering || isRaining
            ? "weather"
            : biomeName != null && !biomeName.isBlank()
                ? "biome"
                : "time";
        String statusCode = STATUS_SMALL_TALK + ":topic=" + topic;
        return new DialogueSnippet(text, topic, statusCode);
    }

    private String selectRandom(List<String> options) {
        return options.get(this.random.nextInt(options.size()));
    }

    public record DialogueSnippet(String text, String topic, String statusCode) {
    }
}
