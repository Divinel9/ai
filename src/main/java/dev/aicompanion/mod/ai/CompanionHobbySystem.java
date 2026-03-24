package dev.aicompanion.mod.ai;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Companion hobbies: collecting flowers, exploring caves,
 * fishing for fun, building small decorations.
 */
public final class CompanionHobbySystem {
    private static final int HOBBY_SWITCH_COOLDOWN = 6000;
    private static final int HOBBY_SESSION_TICKS = 2400;

    public enum Hobby {
        NONE, FLOWER_COLLECTING, CAVE_EXPLORING, FISHING, DECORATING
    }

    private Hobby currentHobby = Hobby.NONE;
    private int sessionTicks;
    private int switchCooldown;
    private final Map<Hobby, Integer> hobbyTime = new LinkedHashMap<>();

    public String startHobby(Hobby hobby) {
        try {
            if (hobby == null || hobby == Hobby.NONE) return "hobby:error:no_hobby";
            if (switchCooldown > 0) return "hobby:cooldown:" + switchCooldown;
            if (currentHobby != Hobby.NONE) {
                endHobby();
            }
            currentHobby = hobby;
            sessionTicks = 0;
            return "hobby:started:" + hobby.name();
        } catch (Exception e) {
            return "hobby:error:" + e.getMessage();
        }
    }

    public String tick() {
        try {
            if (switchCooldown > 0) switchCooldown--;
            if (currentHobby == Hobby.NONE) return "hobby:idle";
            sessionTicks++;
            hobbyTime.merge(currentHobby, 1, Integer::sum);
            if (sessionTicks >= HOBBY_SESSION_TICKS) {
                return endHobby();
            }
            return "hobby:active:" + currentHobby.name() + ":tick=" + sessionTicks;
        } catch (Exception e) {
            return "hobby:error:" + e.getMessage();
        }
    }

    public String endHobby() {
        try {
            if (currentHobby == Hobby.NONE) return "hobby:not_active";
            String ended = currentHobby.name();
            currentHobby = Hobby.NONE;
            sessionTicks = 0;
            switchCooldown = HOBBY_SWITCH_COOLDOWN;
            return "hobby:ended:" + ended;
        } catch (Exception e) {
            return "hobby:error:" + e.getMessage();
        }
    }

    public Hobby favoriteHobby() {
        try {
            return hobbyTime.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(Hobby.NONE);
        } catch (Exception e) {
            return Hobby.NONE;
        }
    }

    public Hobby currentHobby() {
        return currentHobby;
    }

    public boolean isActive() {
        return currentHobby != Hobby.NONE;
    }

    public String statusCode() {
        return "hobby:current=" + currentHobby.name()
            + ":favorite=" + favoriteHobby().name()
            + ":session=" + sessionTicks;
    }
}
