package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

/**
 * Plays an emote animation (wave, dance, sit, nod, etc.).
 */
public final class EmoteSkill implements Skill {
    private final String emoteName;
    private int ticksElapsed;
    private static final int EMOTE_DURATION_TICKS = 40;

    public EmoteSkill(String emoteName) {
        this.emoteName = emoteName;
    }

    @Override
    public String name() { return "emote"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("emote")
            .controls(ControlLane.EMOTE)
            .timeoutTicks(60)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        ticksElapsed++;

        // Resolve emote name from ctx.args if present
        String resolvedEmote = this.emoteName;
        JsonObject args = ctx.args();
        if (args != null && args.has("emote")) {
            resolvedEmote = args.get("emote").getAsString();
        }
        if (resolvedEmote == null || resolvedEmote.isEmpty()) {
            resolvedEmote = "wave";
        }

        // Look at the owner/initiator if nearby
        if (ticksElapsed == 1) {
            ServerPlayerEntity target = resolveTargetPlayer(companion, ctx);
            if (target != null && companion.squaredDistanceTo(target) < 100.0) {
                companion.getLookControl().lookAt(target, 30.0F, 30.0F);
            }
            // Swing hand for wave/nod emotes
            if ("wave".equals(resolvedEmote) || "nod".equals(resolvedEmote)
                || "greet".equals(resolvedEmote) || "hello".equals(resolvedEmote)) {
                companion.swingHand(Hand.MAIN_HAND);
            }
        }

        if (ticksElapsed >= EMOTE_DURATION_TICKS) {
            return SkillResult.success("Emote played: " + resolvedEmote);
        }
        return SkillResult.running("Playing emote: " + resolvedEmote, (float) ticksElapsed / EMOTE_DURATION_TICKS);
    }

    @Override
    public void cancel() {
        this.ticksElapsed = 0;
    }

    private ServerPlayerEntity resolveTargetPlayer(CompanionEntity companion, SkillContext ctx) {
        if (ctx.hasInitiator() && companion.getWorld() instanceof ServerWorld sw) {
            var entity = sw.getPlayerByUuid(ctx.initiatorPlayerId());
            if (entity instanceof ServerPlayerEntity sp) return sp;
        }
        return companion.getOwnerPlayer();
    }
}
