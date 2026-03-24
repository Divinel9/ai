package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public abstract class AbstractSkill implements Skill {
    private final String name;
    private final String description;
    private final SkillCategory category;
    private final int version;

    protected AbstractSkill(String name, String description, SkillCategory category, int version) {
        this.name = name == null ? "" : name.trim();
        this.description = description == null ? "" : description.trim();
        this.category = category == null ? SkillCategory.UTILITY : category;
        this.version = Math.max(1, version);
    }

    @Override
    public final String getName() {
        return this.name;
    }

    @Override
    public final String getDescription() {
        return this.description;
    }

    @Override
    public final SkillCategory getCategory() {
        return this.category;
    }

    @Override
    public final int getVersion() {
        return this.version;
    }

    protected boolean preValidate(CompanionEntity companion, SkillContext context) {
        return companion != null && companion.isAlive() && context != null;
    }

    @Override
    public boolean supports(CompanionEntity companion, SkillContext context) {
        return preValidate(companion, context);
    }

    @Override
    public final SkillResult execute(CompanionEntity companion, SkillContext context) {
        SkillContext effectiveContext = context == null ? SkillContext.empty(companion) : context;
        if (!preValidate(companion, effectiveContext)) {
            return failure("skill:invalid_context", startedAt(), "invalid_context");
        }
        return doExecute(companion, effectiveContext);
    }

    protected abstract SkillResult doExecute(CompanionEntity companion, SkillContext context);

    protected long startedAt() {
        return System.currentTimeMillis();
    }

    protected SkillResult success(String statusCode, long startedAt) {
        return SkillResult.success(statusCode, System.currentTimeMillis() - startedAt);
    }

    protected SkillResult success(String statusCode, long startedAt, Map<String, Object> output) {
        return SkillResult.success(statusCode, System.currentTimeMillis() - startedAt, output);
    }

    protected SkillResult failure(String statusCode, long startedAt, String failureReason) {
        return SkillResult.failure(statusCode, System.currentTimeMillis() - startedAt, failureReason);
    }

    protected SkillResult output(String statusCode, long startedAt, Map<String, Object> output) {
        return success(statusCode, startedAt, output);
    }

    protected Entity resolveTarget(CompanionEntity companion, SkillContext context) {
        if (context != null && context.targetEntity() != null) {
            return context.targetEntity();
        }
        return companion == null ? null : companion.getTarget();
    }

    protected String emitDialogue(CompanionEntity companion, String templateKey, String fallbackCode) {
        if (companion == null) {
            return fallbackCode == null ? "dialogue:missing_companion" : fallbackCode;
        }
        String fallback = fallbackCode == null || fallbackCode.isBlank() ? "dialogue:skill:fallback" : fallbackCode;
        String reply = ResponseTemplateLoader.get(templateKey, fallback);
        companion.getBehaviorSettings().setLastDialogueReply(reply);
        companion.getBehaviorSettings().setLastWorkCycleSummary(fallback);
        companion.getBehaviorSettings().setLastDialogueContextSummary(fallback + ":template=" + (templateKey == null ? "none" : templateKey));
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && !reply.isBlank()) {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + reply), false);
        }
        return reply;
    }

    protected Map<String, Object> mapOutput(Object... keyValues) {
        Map<String, Object> output = new LinkedHashMap<>();
        if (keyValues == null) {
            return output;
        }
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            Object key = keyValues[i];
            if (key == null) {
                continue;
            }
            output.put(String.valueOf(key), keyValues[i + 1]);
        }
        return Map.copyOf(output);
    }
}
