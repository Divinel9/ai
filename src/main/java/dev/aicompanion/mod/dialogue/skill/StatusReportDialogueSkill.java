package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;

public final class StatusReportDialogueSkill extends AbstractSkill {
    public StatusReportDialogueSkill() {
        super("status_report_dialogue", "skill:dialogue:status_report", SkillCategory.DIALOGUE, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        String reply = emitDialogue(companion, "task_queue_running", "dialogue:skill:status_report");
        companion.getBehaviorSettings().setLastDialogueContextSummary(
            reply + ":hp=" + Math.round(companion.getHealth()) + ":emotion=" + companion.getEmotionController().getCurrent().name().toLowerCase(Locale.ROOT)
        );
        return output(
            "dialogue:skill:status_report",
            startedAt,
            mapOutput("health", Math.round(companion.getHealth()), "emotion", companion.getEmotionController().getCurrent().name().toLowerCase(Locale.ROOT))
        );
    }
}
