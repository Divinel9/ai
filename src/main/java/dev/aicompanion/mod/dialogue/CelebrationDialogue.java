package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Random;

/**
 * 축하 메시지 생성기.
 * 보스 처치, 다이아몬드 발견, 건축 완료, 레벨 업 등 축하 상황별 메시지.
 * 성격에 따라 축하 톤이 달라집니다.
 */
public final class CelebrationDialogue {
    public static final String STATUS_CELEBRATION = "dialogue:celebration";
    private static final String TEMPLATE_BOSS_KILL = "celebration.boss_kill";
    private static final String TEMPLATE_RARE_FIND = "celebration.rare_find";
    private static final String TEMPLATE_BUILD_COMPLETE = "celebration.build_complete";
    private static final String TEMPLATE_LEVEL_UP = "celebration.level_up";

    private static final List<String> BOSS_KILL = List.of(
        "우리가 해냈어!", "드디어 잡았다!", "대단해! 진짜 잘 싸웠어!",
        "이겼다!! 최고야!", "보스 처치 완료!"
    );
    private static final List<String> RARE_FIND = List.of(
        "다이아다!", "와, 이거 대박!", "드디어 찾았다!",
        "이거 엄청 귀한 건데?", "운이 좋다!"
    );
    private static final List<String> BUILD_COMPLETE = List.of(
        "완성이다!", "멋지다, 잘 만들었어!", "드디어 끝났다!",
        "이거 진짜 예쁜데?", "집이 완성됐어!"
    );
    private static final List<String> LEVEL_UP = List.of(
        "레벨 올랐어!", "축하해! 강해지고 있어!", "레벨업!",
        "점점 성장하고 있어!", "경험치 잘 모았다!"
    );

    private final Random random = new Random();

    public String celebrateBossKill(String bossName, SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_BOSS_KILL, "");
            String base = template.isBlank() ? selectRandom(BOSS_KILL) : template;
            String bossRef = bossName == null || bossName.isBlank() ? "" : " " + bossName + " 처치!";
            return applyStyle(base + bossRef, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("CelebrationDialogue: celebrateBossKill failed", e);
            return STATUS_CELEBRATION + ":boss:error";
        }
    }

    public String celebrateRareFind(String itemName, SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_RARE_FIND, "");
            String base = template.isBlank() ? selectRandom(RARE_FIND) : template;
            String itemRef = itemName == null || itemName.isBlank() ? "" : " " + itemName + " 발견!";
            return applyStyle(base + itemRef, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("CelebrationDialogue: celebrateRareFind failed", e);
            return STATUS_CELEBRATION + ":find:error";
        }
    }

    public String celebrateBuildComplete(String buildName, SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_BUILD_COMPLETE, "");
            String base = template.isBlank() ? selectRandom(BUILD_COMPLETE) : template;
            String buildRef = buildName == null || buildName.isBlank() ? "" : " " + buildName;
            return applyStyle(base + buildRef, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("CelebrationDialogue: celebrateBuildComplete failed", e);
            return STATUS_CELEBRATION + ":build:error";
        }
    }

    public String celebrateLevelUp(int newLevel, SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_LEVEL_UP, "");
            String base = template.isBlank() ? selectRandom(LEVEL_UP) : template;
            String levelRef = newLevel > 0 ? " (Lv." + newLevel + ")" : "";
            return applyStyle(base + levelRef, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("CelebrationDialogue: celebrateLevelUp failed", e);
            return STATUS_CELEBRATION + ":level:error";
        }
    }

    public String celebrate(CelebrationType type, String detail, SocialStyle style) {
        try {
            CelebrationType resolvedType = type == null ? CelebrationType.GENERAL : type;
            return switch (resolvedType) {
                case BOSS_KILL -> celebrateBossKill(detail, style);
                case RARE_FIND -> celebrateRareFind(detail, style);
                case BUILD_COMPLETE -> celebrateBuildComplete(detail, style);
                case LEVEL_UP -> celebrateLevelUp(parseLevel(detail), style);
                case GENERAL -> applyStyle("축하해!", style);
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("CelebrationDialogue: celebrate failed", e);
            return STATUS_CELEBRATION + ":error";
        }
    }

    public CelebrationLine composeCelebration(
        CelebrationType type,
        String detail,
        EmotionState emotion,
        SocialStyle style
    ) {
        CelebrationType resolvedType = type == null ? CelebrationType.GENERAL : type;
        String message = celebrate(resolvedType, detail, style);
        int energy = resolveEnergy(resolvedType, emotion);
        String followUp = resolveFollowUp(resolvedType);
        return new CelebrationLine(message, energy, followUp);
    }

    private String applyStyle(String text, SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> text + " ㅎㅎㅎ";
            case FAITHFUL -> text.replace("!", ".");
            case QUIET -> text.length() > 20 ? text.substring(0, 20) + "..." : text;
            case FREEBIRD -> text + " 역시 우리!";
            case ADAPTIVE -> text;
        };
    }

    private int parseLevel(String detail) {
        try {
            return detail == null ? 0 : Integer.parseInt(detail.trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String selectRandom(List<String> options) {
        return options.get(this.random.nextInt(options.size()));
    }

    private int resolveEnergy(CelebrationType type, EmotionState emotion) {
        int typeEnergy = switch (type) {
            case BOSS_KILL -> 5;
            case RARE_FIND -> 4;
            case BUILD_COMPLETE -> 3;
            case LEVEL_UP -> 3;
            case GENERAL -> 2;
        };
        EmotionState resolvedEmotion = emotion == null ? EmotionState.HAPPY : emotion;
        int emotionBonus = switch (resolvedEmotion) {
            case EXCITED, HAPPY -> 1;
            case ALERT, CALM -> 0;
            case TIRED, SAD, BORED, AFRAID -> -1;
        };
        return Math.max(1, Math.min(5, typeEnergy + emotionBonus));
    }

    private String resolveFollowUp(CelebrationType type) {
        return switch (type) {
            case BOSS_KILL -> "loot";
            case RARE_FIND -> "secure_item";
            case BUILD_COMPLETE -> "tour";
            case LEVEL_UP -> "progress";
            case GENERAL -> "continue";
        };
    }

    public enum CelebrationType {
        BOSS_KILL,
        RARE_FIND,
        BUILD_COMPLETE,
        LEVEL_UP,
        GENERAL
    }

    public record CelebrationLine(String message, int energy, String followUp) {
    }
}
