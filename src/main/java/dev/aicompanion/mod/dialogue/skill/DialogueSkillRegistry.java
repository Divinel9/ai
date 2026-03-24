package dev.aicompanion.mod.dialogue.skill;

public final class DialogueSkillRegistry {
    public void registerDefaultDialogueSkills(SkillLibrary library) {
        if (library == null) {
            return;
        }
        library.registerSkill(new GreetingDialogueSkill());
        library.registerSkill(new DangerWarningDialogueSkill());
        library.registerSkill(new DiscoveryDialogueSkill());
        library.registerSkill(new ComfortDialogueSkill());
        library.registerSkill(new MemoryReferenceDialogueSkill());
        library.registerSkill(new HumorDialogueSkill());
        library.registerSkill(new StatusReportDialogueSkill());
    }
}
