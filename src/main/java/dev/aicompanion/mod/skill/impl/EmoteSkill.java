package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.EntityPose;
import net.minecraft.particle.ParticleTypes;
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
        }

        // Per-emote visible behavior
        switch (resolvedEmote) {
            case "dance" -> {
                // Spin: rotate yaw 30° per tick
                float newYaw = companion.getYaw() + 30.0F;
                companion.setYaw(newYaw);
                companion.bodyYaw = newYaw;
                // Bounce: small upward velocity every 8 ticks
                if (ticksElapsed % 8 == 0) {
                    companion.setVelocity(companion.getVelocity().x, 0.15, companion.getVelocity().z);
                }
                // Particles every 10 ticks
                if (ticksElapsed % 10 == 0 && companion.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.NOTE,
                        companion.getX(), companion.getY() + 1.8, companion.getZ(),
                        2, 0.3, 0.1, 0.3, 0.0);
                }
            }
            case "sit" -> {
                // Use EntityPose.SITTING for visible sit pose
                companion.setPose(EntityPose.SITTING);
                if (ticksElapsed >= EMOTE_DURATION_TICKS) {
                    companion.setPose(EntityPose.STANDING);
                }
            }
            case "clap" -> {
                // Alternate hand swings every 8 ticks
                if (ticksElapsed % 8 == 0) {
                    companion.swingHand(ticksElapsed % 16 == 0 ? Hand.MAIN_HAND : Hand.OFF_HAND);
                }
            }
            case "wave", "greet", "hello" -> {
                if (ticksElapsed == 1) {
                    companion.swingHand(Hand.MAIN_HAND);
                }
                // Wave again mid-emote
                if (ticksElapsed == EMOTE_DURATION_TICKS / 2) {
                    companion.swingHand(Hand.MAIN_HAND);
                }
            }
            case "nod" -> {
                // Tilt head up and down via look control
                float pitch = (ticksElapsed % 10 < 5) ? -20.0F : 10.0F;
                companion.setPitch(pitch);
            }
            case "laugh", "cheer" -> {
                if (ticksElapsed % 5 == 0) {
                    companion.swingHand(Hand.MAIN_HAND);
                }
                if (ticksElapsed % 12 == 0 && companion.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        companion.getX(), companion.getY() + 1.0, companion.getZ(),
                        3, 0.3, 0.3, 0.3, 0.0);
                }
            }
            case "shrug", "think" -> {
                if (ticksElapsed == 1) {
                    companion.swingHand(Hand.OFF_HAND);
                }
                if (companion.getWorld() instanceof ServerWorld sw && ticksElapsed % 15 == 0) {
                    sw.spawnParticles(ParticleTypes.CLOUD,
                        companion.getX(), companion.getY() + 1.8, companion.getZ(),
                        1, 0.1, 0.1, 0.1, 0.0);
                }
            }
            default -> {
                // Fallback: swing hand + happy particles
                if (ticksElapsed == 1) {
                    companion.swingHand(Hand.MAIN_HAND);
                }
                if (ticksElapsed % 15 == 0 && companion.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        companion.getX(), companion.getY() + 1.0, companion.getZ(),
                        2, 0.2, 0.2, 0.2, 0.0);
                }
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
