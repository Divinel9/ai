package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Searches for a villager by profession (or any villager) and navigates to them.
 * Succeeds when the companion is within interaction range.
 */
public final class FindVillagerSkill implements Skill {
    private static final double SEARCH_RANGE = 48.0D;
    private static final double ARRIVAL_RANGE_SQ = 9.0D;
    private static final int TIMEOUT_TICKS = 1200;

    private final String profession;
    private MerchantEntity target;
    private int ticksElapsed;

    public FindVillagerSkill(String profession) {
        this.profession = profession == null ? "" : profession.toLowerCase(Locale.ROOT);
    }

    @Override
    public String name() { return "find_villager"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("find_villager")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // Resolve profession from ctx.args if present
        String resolvedProfession = this.profession;
        JsonObject args = ctx.args();
        if (args != null && args.has("profession")) {
            resolvedProfession = args.get("profession").getAsString().toLowerCase(Locale.ROOT);
        }

        this.ticksElapsed++;
        if (this.ticksElapsed > TIMEOUT_TICKS) {
            return SkillResult.failed(FailureCode.TIMEOUT, "search_timeout", true);
        }

        // Re-search periodically or on first tick
        final String profToMatch = resolvedProfession;
        if (this.target == null || !this.target.isAlive() || this.ticksElapsed % 100 == 1) {
            this.target = findVillager(companion, serverWorld, profToMatch);
        }

        if (this.target == null) {
            // Wander to explore
            if (this.ticksElapsed % 40 == 0) {
                double angle = Math.random() * Math.PI * 2;
                double dx = Math.cos(angle) * 16;
                double dz = Math.sin(angle) * 16;
                companion.getNavigation().startMovingTo(
                    companion.getX() + dx, companion.getY(), companion.getZ() + dz, 1.0);
            }
            return SkillResult.running("searching for villager" + (profToMatch.isEmpty() ? "" : " (" + profToMatch + ")"), (float) this.ticksElapsed / TIMEOUT_TICKS);
        }

        double distSq = companion.squaredDistanceTo(this.target);
        if (distSq <= ARRIVAL_RANGE_SQ) {
            companion.getNavigation().stop();
            companion.getLookControl().lookAt(this.target, 30.0F, 30.0F);
            String label = describeTarget();
            return SkillResult.success("found " + label + " at " + formatPos());
        }

        companion.getNavigation().startMovingTo(
            this.target.getX(), this.target.getY(), this.target.getZ(), 1.0);
        companion.getLookControl().lookAt(this.target, 30.0F, 30.0F);
        return SkillResult.running("moving to villager (" + (int) Math.sqrt(distSq) + " blocks)", (float) this.ticksElapsed / TIMEOUT_TICKS);
    }

    @Override
    public void cancel() {
        this.target = null;
        this.ticksElapsed = 0;
    }

    private MerchantEntity findVillager(CompanionEntity companion, ServerWorld world, String prof) {
        Box searchBox = companion.getBoundingBox().expand(SEARCH_RANGE);
        List<VillagerEntity> villagers = world.getEntitiesByClass(
            VillagerEntity.class, searchBox, v -> v.isAlive() && matchesProfession(v, prof));
        return villagers.stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private boolean matchesProfession(VillagerEntity villager, String prof) {
        if (prof == null || prof.isEmpty() || "any".equals(prof)) return true;
        String actual = villager.getVillagerData().getProfession().id().toLowerCase(Locale.ROOT);
        return actual.contains(prof) || prof.contains(actual);
    }

    private String describeTarget() {
        if (this.target instanceof VillagerEntity v) {
            String prof = v.getVillagerData().getProfession().id();
            int level = v.getVillagerData().getLevel();
            return prof + "(lv" + level + ")";
        }
        return "merchant";
    }

    private String formatPos() {
        if (this.target == null) return "?";
        return (int) this.target.getX() + "," + (int) this.target.getY() + "," + (int) this.target.getZ();
    }
}
