package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.dialogue.TeachingAcknowledger;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PlayerProhibitionRegistry;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerTeachingDetector {
    private final TeachingAcknowledger teachingAcknowledger = new TeachingAcknowledger();
    private final SkillLibrary pipeline = new SkillLibrary();
    private String lastStatus = "dialogue.teaching:idle";

    public boolean detectTeaching(String message) {
        String normalized = normalize(message);
        return !normalized.isBlank() && RegistryLexicon.matchesTeaching(normalized);
    }

    public boolean detectProhibition(String message) {
        String normalized = normalize(message);
        return !normalized.isBlank() && RegistryLexicon.matchesProhibition(normalized);
    }

    public String handleTeaching(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (companion == null || player == null) {
            return "";
        }
        this.teachingAcknowledger.bind(companion);
        String topic = this.teachingAcknowledger.parseTeachingTopic(message);
        String content = this.teachingAcknowledger.parseTeachingContent(message, topic);
        this.teachingAcknowledger.storeTeaching(topic, content, companion.getMemorySystem(), player.getName().getString(), companion.getWorld().getTime(), player.getBlockPos());
        String ack = ResponseTemplateLoader.get("teaching_acknowledged", "dialogue:teaching:acknowledged");
        if (content.isBlank()) {
            this.lastStatus = "dialogue.teaching:missing_content";
            return ack;
        }
        String skillName = buildSkillName(topic, content);
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("teaching_topic", topic);
        context.put("teaching_content", content);
        context.put("player", player.getName().getString());
        String pipelineStatus = this.pipeline.integratePipeline(companion, content, skillName, topic, "dialogue:teaching:generated", context);
        this.lastStatus = pipelineStatus;
        if (pipelineStatus.contains("promoted") || pipelineStatus.contains("reused")) {
            return ack + " " + ResponseTemplateLoader.get("teaching_learned", "dialogue:teaching:learned");
        }
        return ack;
    }

    public String handleProhibition(CompanionEntity companion, String message) {
        if (companion == null) {
            return "";
        }
        String normalized = normalize(message);
        String category = prohibitionCategory(normalized);
        String target = prohibitionTarget(normalized);
        companion.getProhibitionRegistry().addProhibition(category, target);
        this.lastStatus = "dialogue.teaching:prohibit:category=" + category + ":target=" + target;
        return ResponseTemplateLoader.get("teaching_prohibited", "dialogue:teaching:prohibited");
    }

    public String acknowledgeTeaching(EmotionState emotion, SocialStyle style, String topic) {
        String primary = ResponseTemplateLoader.get("teaching_acknowledged", "dialogue:teaching:acknowledged");
        String emotional = ResponseTemplateLoader.getWithEmotion("teaching_acknowledged", primary, emotion == null ? EmotionState.CALM : emotion);
        return ResponseTemplateLoader.getWithStyle("teaching_acknowledged", emotional, style == null ? SocialStyle.ADAPTIVE : style)
            + ":" + normalize(topic);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static String buildSkillName(String topic, String content) {
        String normalizedTopic = normalize(topic);
        String normalizedContent = normalize(content).replace(' ', '_');
        if (normalizedContent.length() > 40) {
            normalizedContent = normalizedContent.substring(0, 40);
        }
        return "teaching_" + (normalizedTopic.isBlank() ? "general" : normalizedTopic) + "_" + normalizedContent;
    }

    private static String prohibitionCategory(String message) {
        if (RegistryLexicon.matchesProhibitionAttack(message)) {
            return PlayerProhibitionRegistry.Category.ATTACK.name();
        }
        if (RegistryLexicon.matchesProhibitionPickup(message)) {
            return PlayerProhibitionRegistry.Category.PICKUP.name();
        }
        if (RegistryLexicon.matchesProhibitionGather(message)) {
            return PlayerProhibitionRegistry.Category.GATHER.name();
        }
        return PlayerProhibitionRegistry.Category.BUILD.name();
    }

    private static String prohibitionTarget(String message) {
        String entity = RegistryLexicon.resolveEntity(message);
        if (!entity.isBlank()) {
            return entity;
        }
        String item = RegistryLexicon.resolveItem(message);
        if (!item.isBlank()) {
            return item;
        }
        String block = RegistryLexicon.resolveBlock(message);
        if (!block.isBlank()) {
            return block;
        }
        return "general";
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
