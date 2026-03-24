package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 메모리 기반 모험 이야기 생성기.
 * 기억 시스템에서 중요한 이벤트를 가져와 내러티브를 구성합니다.
 * 성격 스타일에 따라 이야기 톤이 달라집니다.
 */
public final class StoryTellerEngine {
    public static final String STATUS_STORY = "dialogue:story";
    public static final int MAX_EVENTS_PER_STORY = 3;
    public static final long STORY_COOLDOWN_TICKS = 6000L;
    private static final String TEMPLATE_STORY_INTRO = "story.intro";
    private static final String TEMPLATE_STORY_COMBAT = "story.combat";
    private static final String TEMPLATE_STORY_EXPLORE = "story.explore";
    private static final String TEMPLATE_STORY_BUILD = "story.build";

    private static final List<String> STORY_INTROS = List.of(
        "그때 기억나?", "옛날 얘기 하나 해줄까?", "우리 그때...",
        "이거 기억해?", "예전에 이런 일이 있었는데..."
    );
    private static final List<String> COMBAT_STORIES = List.of(
        "그때 우리 %s 잡았을 때 정말 아슬아슬했어!",
        "%s랑 싸웠을 때 진짜 위험했는데 결국 이겼잖아!",
        "그 %s 전투 기억나? 진짜 대단했어."
    );
    private static final List<String> EXPLORE_STORIES = List.of(
        "그때 %s 발견했을 때 신기했어!",
        "%s 탐험했을 때 재밌었지?",
        "우리 %s 찾아갔을 때 기억나?"
    );
    private static final List<String> BUILD_STORIES = List.of(
        "그때 %s 지었을 때 뿌듯했어!",
        "우리가 만든 %s 멋졌잖아.",
        "%s 건축할 때 힘들었지만 보람 있었어."
    );

    private long lastStoryTick = Long.MIN_VALUE;
    private final Random random = new Random();
    private final List<String> toldStories = new ArrayList<>();

    public boolean canTellStory(long currentTick) {
        if (this.lastStoryTick == Long.MIN_VALUE) {
            return true;
        }
        return currentTick - this.lastStoryTick >= STORY_COOLDOWN_TICKS;
    }

    public String composeStoryFromEvents(List<String> significantEvents, SocialStyle style) {
        try {
            if (significantEvents == null || significantEvents.isEmpty()) {
                return "";
            }
            SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
            if (resolvedStyle == SocialStyle.QUIET) {
                return "";
            }

            String intro = ResponseTemplateLoader.get(TEMPLATE_STORY_INTRO, "");
            if (intro.isBlank()) {
                intro = STORY_INTROS.get(this.random.nextInt(STORY_INTROS.size()));
            }

            List<String> usable = significantEvents.stream()
                .filter(event -> event != null && !event.isBlank())
                .filter(event -> !this.toldStories.contains(event))
                .limit(MAX_EVENTS_PER_STORY)
                .toList();

            if (usable.isEmpty()) {
                return "";
            }

            StringBuilder story = new StringBuilder(intro);
            for (String event : usable) {
                story.append(" ").append(narrateEvent(event, resolvedStyle));
                this.toldStories.add(event);
            }

            while (this.toldStories.size() > 50) {
                this.toldStories.removeFirst();
            }

            return applyPersonalityFlavor(story.toString(), resolvedStyle);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("StoryTellerEngine: compose failed", e);
            return STATUS_STORY + ":error";
        }
    }

    public String narrateEvent(String eventDescription, SocialStyle style) {
        try {
            String normalized = eventDescription == null ? "" : eventDescription.toLowerCase();
            if (normalized.contains("combat") || normalized.contains("kill") || normalized.contains("전투")) {
                String template = ResponseTemplateLoader.get(TEMPLATE_STORY_COMBAT, "");
                if (!template.isBlank()) {
                    return template;
                }
                String selected = COMBAT_STORIES.get(this.random.nextInt(COMBAT_STORIES.size()));
                return String.format(selected, extractSubject(eventDescription));
            }
            if (normalized.contains("explore") || normalized.contains("discover") || normalized.contains("탐험")) {
                String template = ResponseTemplateLoader.get(TEMPLATE_STORY_EXPLORE, "");
                if (!template.isBlank()) {
                    return template;
                }
                String selected = EXPLORE_STORIES.get(this.random.nextInt(EXPLORE_STORIES.size()));
                return String.format(selected, extractSubject(eventDescription));
            }
            if (normalized.contains("build") || normalized.contains("건축")) {
                String template = ResponseTemplateLoader.get(TEMPLATE_STORY_BUILD, "");
                if (!template.isBlank()) {
                    return template;
                }
                String selected = BUILD_STORIES.get(this.random.nextInt(BUILD_STORIES.size()));
                return String.format(selected, extractSubject(eventDescription));
            }
            return eventDescription;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("StoryTellerEngine: narrate event failed", e);
            return STATUS_STORY + ":narrate:error";
        }
    }

    public String generateStory(List<String> events, long currentTick, SocialStyle style) {
        try {
            if (!canTellStory(currentTick)) {
                return "";
            }
            String story = composeStoryFromEvents(events, style);
            if (!story.isBlank()) {
                this.lastStoryTick = currentTick;
            }
            return story;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("StoryTellerEngine: generateStory failed", e);
            return STATUS_STORY + ":error";
        }
    }

    public void recordStoryTold(long currentTick) {
        this.lastStoryTick = currentTick;
    }

    public StoryBeat buildStoryBeat(List<String> events, long currentTick, SocialStyle style) {
        String story = generateStory(events, currentTick, style);
        String focus = events == null || events.isEmpty() ? "none" : extractSubject(events.getFirst());
        return new StoryBeat(story, focus, STATUS_STORY + ":focus=" + focus);
    }

    private String extractSubject(String eventDescription) {
        if (eventDescription == null || eventDescription.isBlank()) {
            return "그것";
        }
        String[] parts = eventDescription.split("[:\\-_]");
        return parts.length > 1 ? parts[parts.length - 1].trim() : eventDescription.trim();
    }

    private String applyPersonalityFlavor(String text, SocialStyle style) {
        return switch (style) {
            case PLAYFUL -> text + " 재밌었지? ㅎㅎ";
            case FAITHFUL -> text + " 좋은 추억이야.";
            case FREEBIRD -> text + " 그때 자유로웠어~";
            default -> text;
        };
    }

    public record StoryBeat(String story, String focus, String statusCode) {
    }
}
