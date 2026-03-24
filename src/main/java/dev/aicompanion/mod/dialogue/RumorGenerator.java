package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 게임 내 팁/루머 생성기.
 * 유휴 시간에 랜덤으로 유용한 팁을 공유합니다.
 * 이미 공유한 팁을 추적하여 중복을 방지합니다.
 */
public final class RumorGenerator {
    public static final String STATUS_RUMOR = "dialogue:rumor";
    public static final long RUMOR_COOLDOWN_TICKS = 3600L;
    public static final int MAX_SHARED_RUMORS = 30;
    private static final String TEMPLATE_RUMOR = "rumor.tip";

    private static final List<String> RUMORS = List.of(
        "이 바이옴에서는 다이아가 잘 나온대.",
        "위더 스켈레톤은 네더 요새에서만 나와.",
        "엔더맨한테 호박 쓰면 안 쳐다봐도 돼.",
        "물 양동이로 용암을 흑요석으로 만들 수 있어.",
        "좀비 주민을 약한 포션이랑 금 사과로 치료할 수 있대.",
        "드라운드가 가끔 삼지창을 떨어뜨려.",
        "셜커 상자는 부숴도 아이템이 안 사라져.",
        "포춘 III 곡괭이로 다이아를 캐면 더 많이 나와.",
        "베드를 네더에서 쓰면 폭발해.",
        "고양이는 팬텀을 쫓아내.",
        "꿀벌이 꽃 근처에서 열심히 일해.",
        "뇌우 때 삼지창으로 쉘 맞으면 대미지가 커져.",
        "실크터치로 스포너를 캘 수는 없어.",
        "엔더 상자는 어디서든 같은 내용이야.",
        "자수정은 자수정 싹에서 자라.",
        "구리 블록은 시간이 지나면 산화돼.",
        "워든은 소리에 반응해, 조용히 해야 해.",
        "깊은 어둠 바이옴에서는 스컬크 센서가 위험해.",
        "마을 주민이랑 거래하면 좋은 아이템 얻을 수 있어.",
        "수선 마법이 있으면 경험치로 장비를 수리할 수 있어."
    );

    private final Set<Integer> sharedRumorIndices = new LinkedHashSet<>();
    private long lastRumorTick = Long.MIN_VALUE;
    private final Random random = new Random();

    public boolean canShareRumor(long currentTick) {
        if (this.lastRumorTick == Long.MIN_VALUE) {
            return true;
        }
        return currentTick - this.lastRumorTick >= RUMOR_COOLDOWN_TICKS;
    }

    public String generateRumor(long currentTick, SocialStyle style) {
        try {
            if (!canShareRumor(currentTick)) {
                return "";
            }
            SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
            if (resolvedStyle == SocialStyle.QUIET) {
                return "";
            }

            String template = ResponseTemplateLoader.get(TEMPLATE_RUMOR, "");
            if (!template.isBlank()) {
                this.lastRumorTick = currentTick;
                return template;
            }

            List<Integer> available = new ArrayList<>();
            for (int i = 0; i < RUMORS.size(); i++) {
                if (!this.sharedRumorIndices.contains(i)) {
                    available.add(i);
                }
            }

            if (available.isEmpty()) {
                this.sharedRumorIndices.clear();
                for (int i = 0; i < RUMORS.size(); i++) {
                    available.add(i);
                }
            }

            int selectedIndex = available.get(this.random.nextInt(available.size()));
            this.sharedRumorIndices.add(selectedIndex);
            this.lastRumorTick = currentTick;

            while (this.sharedRumorIndices.size() > MAX_SHARED_RUMORS) {
                Integer first = this.sharedRumorIndices.iterator().next();
                this.sharedRumorIndices.remove(first);
            }

            return RUMORS.get(selectedIndex);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("RumorGenerator: generateRumor failed", e);
            return STATUS_RUMOR + ":error";
        }
    }

    public RumorHint generateRumorHint(
        long currentTick,
        SocialStyle style,
        String biomeKey,
        boolean dangerousArea,
        boolean rareStructureNearby
    ) {
        String message = generateRumor(currentTick, style);
        String category = categorizeHint(biomeKey, dangerousArea, rareStructureNearby);
        boolean actionable = dangerousArea || rareStructureNearby || !message.isBlank();
        long nextAvailableTick = this.lastRumorTick == Long.MIN_VALUE
            ? currentTick
            : this.lastRumorTick + RUMOR_COOLDOWN_TICKS;
        return new RumorHint(message, category, actionable, nextAvailableTick);
    }

    public boolean isAlreadyShared(int rumorIndex) {
        return this.sharedRumorIndices.contains(rumorIndex);
    }

    public int sharedCount() {
        return this.sharedRumorIndices.size();
    }

    public int totalRumors() {
        return RUMORS.size();
    }

    public void recordRumor(long currentTick) {
        this.lastRumorTick = currentTick;
    }

    private String categorizeHint(String biomeKey, boolean dangerousArea, boolean rareStructureNearby) {
        if (dangerousArea) {
            return "danger";
        }
        if (rareStructureNearby) {
            return "structure";
        }
        if (biomeKey != null && !biomeKey.isBlank()) {
            return "biome";
        }
        return "general";
    }

    public record RumorHint(String message, String category, boolean actionable, long nextAvailableTick) {
    }
}
