package dev.aicompanion.mod.relationship;

/**
 * Fun interactions: play fetch, hide and seek, follow the leader,
 * dance near jukeboxes.
 */
public final class PlayfulInteraction {
    private static final int FETCH_COOLDOWN = 200;
    private static final int GAME_DURATION_TICKS = 1200;

    public enum GameType {
        NONE, FETCH, HIDE_AND_SEEK, FOLLOW_THE_LEADER, DANCE
    }

    private GameType currentGame = GameType.NONE;
    private int gameTicks;
    private int cooldown;
    private int gamesPlayed;

    public String startGame(GameType type) {
        try {
            if (type == null || type == GameType.NONE) {
                return "play:error:no_game_type";
            }
            if (currentGame != GameType.NONE) {
                return "play:error:already_playing:" + currentGame.name();
            }
            if (cooldown > 0) {
                return "play:error:cooldown:" + cooldown;
            }
            currentGame = type;
            gameTicks = 0;
            return "play:started:" + type.name();
        } catch (Exception e) {
            return "play:error:" + e.getMessage();
        }
    }

    public String tick() {
        try {
            if (cooldown > 0) cooldown--;
            if (currentGame == GameType.NONE) return "play:idle";
            gameTicks++;
            if (gameTicks >= GAME_DURATION_TICKS) {
                return endGame();
            }
            return "play:in_progress:" + currentGame.name() + ":tick=" + gameTicks;
        } catch (Exception e) {
            return "play:error:" + e.getMessage();
        }
    }

    public String endGame() {
        try {
            if (currentGame == GameType.NONE) return "play:no_game";
            String ended = currentGame.name();
            gamesPlayed++;
            currentGame = GameType.NONE;
            gameTicks = 0;
            cooldown = FETCH_COOLDOWN;
            return "play:ended:" + ended + ":total_games=" + gamesPlayed;
        } catch (Exception e) {
            return "play:error:" + e.getMessage();
        }
    }

    public String onItemThrown(String itemId) {
        try {
            if (currentGame != GameType.FETCH) {
                return "play:fetch:not_playing";
            }
            return "play:fetch:retrieving:" + itemId;
        } catch (Exception e) {
            return "play:error:" + e.getMessage();
        }
    }

    public String onNearJukebox(boolean jukeboxPlaying) {
        try {
            if (!jukeboxPlaying) return "play:dance:no_music";
            if (currentGame != GameType.DANCE) {
                currentGame = GameType.DANCE;
                gameTicks = 0;
            }
            return "play:dance:dancing";
        } catch (Exception e) {
            return "play:error:" + e.getMessage();
        }
    }

    public boolean isPlaying() {
        return currentGame != GameType.NONE;
    }

    public GameType currentGame() {
        return currentGame;
    }

    public int gamesPlayed() {
        return gamesPlayed;
    }

    public String statusCode() {
        return "play:game=" + currentGame.name() + ":total=" + gamesPlayed;
    }
}
