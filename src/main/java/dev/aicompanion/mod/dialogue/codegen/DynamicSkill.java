package dev.aicompanion.mod.dialogue.codegen;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;

public final class DynamicSkill extends AbstractSkill {
    private final String sourceCode;
    private final CodeExecutor executor;
    private final SkillLibrary skillLibrary;

    public DynamicSkill(String name, String description, SkillCategory category, int version, String sourceCode, CodeExecutor executor, SkillLibrary skillLibrary) {
        super(name, description, category, version);
        this.sourceCode = sourceCode == null ? "" : sourceCode;
        this.executor = executor == null ? new CodeExecutor() : executor;
        this.skillLibrary = skillLibrary;
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        GeneratedCode generatedCode = new GeneratedCode(this.sourceCode, "execute", context == null ? java.util.List.of() : context.requiredItems(), java.util.List.of(), true);
        return this.executor.execute(generatedCode, companion, this.skillLibrary, context == null ? SkillContext.empty() : context);
    }

    public String sourceCode() {
        return this.sourceCode;
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Name", getName());
        nbt.putString("Description", getDescription());
        nbt.putString("Category", getCategory().name());
        nbt.putInt("Version", getVersion());
        nbt.putString("SourceCode", this.sourceCode);
        return nbt;
    }

    public static DynamicSkill fromNbt(NbtCompound nbt) {
        return fromNbt(nbt, new CodeExecutor(), null);
    }

    public static DynamicSkill fromNbt(NbtCompound nbt, CodeExecutor executor, SkillLibrary skillLibrary) {
        if (nbt == null) {
            return new DynamicSkill("dynamic_invalid", "dynamic_invalid", SkillCategory.UTILITY, 1, "", executor, skillLibrary);
        }
        return new DynamicSkill(
            nbt.getString("Name"),
            nbt.getString("Description"),
            SkillCategory.valueOf(nbt.getString("Category")),
            Math.max(1, nbt.getInt("Version")),
            nbt.getString("SourceCode"),
            executor,
            skillLibrary
        );
    }
}
