package dev.aicompanion.mod.observation;

import java.util.Locale;

public final class PlayerDeathObserver {
    private static final int GRIEF_DURATION_TICKS = 600;
    private boolean playerWasAlive = true;
    private boolean grieving;
    private int griefTicksRemaining;
    private int deathX;
    private int deathY;
    private int deathZ;
    private int totalDeaths;

    public String observe(boolean playerAlive, int playerX, int playerY, int playerZ) {
        try {
            if (!playerAlive && this.playerWasAlive) {
                this.deathX = playerX;
                this.deathY = playerY;
                this.deathZ = playerZ;
                this.grieving = true;
                this.griefTicksRemaining = GRIEF_DURATION_TICKS;
                this.totalDeaths++;
                this.playerWasAlive = false;
                return statusCode("death_detected");
            }
            if (playerAlive && !this.playerWasAlive) {
                this.playerWasAlive = true;
                return statusCode("player_respawned");
            }
            if (this.grieving) {
                this.griefTicksRemaining = Math.max(0, this.griefTicksRemaining - 1);
                if (this.griefTicksRemaining <= 0) {
                    this.grieving = false;
                }
            }
            return statusCode("idle");
        } catch (Exception e) {
            return statusCode("error");
        }
    }

    public boolean isGrieving() {
        return this.grieving;
    }

    public int getDeathX() {
        return this.deathX;
    }

    public int getDeathY() {
        return this.deathY;
    }

    public int getDeathZ() {
        return this.deathZ;
    }

    public int getTotalDeaths() {
        return this.totalDeaths;
    }

    public String deathLocationString() {
        return String.format(Locale.ROOT, "%d,%d,%d", this.deathX, this.deathY, this.deathZ);
    }

    public String statusCode(String state) {
        return "observation:player_death:state=" + state
            + ":deaths=" + this.totalDeaths
            + ":grieving=" + this.grieving
            + ":location=" + deathLocationString();
    }
}
