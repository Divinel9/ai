package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 플레이어 접근/이탈 반응.
 * 오래 떨어져 있다가 돌아오면 반가움 표현.
 * 너무 멀어지면 걱정 표현.
 */
public final class PlayerProximityReactor {
    private static final double FAR_DISTANCE_SQ = 400.0;
    private static final double CLOSE_DISTANCE_SQ = 25.0;
    private static final long AWAY_THRESHOLD_TICKS = 600L;
    private static final int REACTION_COOLDOWN = 1200;

    private long playerAwayTicks;
    private boolean playerWasFar;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;

        double distSq = companion.squaredDistanceTo(owner);

        if (distSq > FAR_DISTANCE_SQ) {
            this.playerAwayTicks++;
            if (this.playerAwayTicks == AWAY_THRESHOLD_TICKS) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("player:far_away:worried");
                this.playerWasFar = true;
                this.cooldown = REACTION_COOLDOWN;
            }
        } else if (distSq < CLOSE_DISTANCE_SQ && this.playerWasFar) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("player:returned:happy");
            this.playerWasFar = false;
            this.playerAwayTicks = 0;
            this.cooldown = REACTION_COOLDOWN;
        } else {
            this.playerAwayTicks = 0;
        }
    }
}
