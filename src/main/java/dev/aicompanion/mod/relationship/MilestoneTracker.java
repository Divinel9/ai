package dev.aicompanion.mod.relationship;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tracks relationship milestones such as first meeting anniversary,
 * 100th conversation, first combat together, first build together.
 * Celebrates milestones with status codes.
 */
public final class MilestoneTracker {
    private static final String FIRST_MEETING = "first_meeting";
    private static final String FIRST_COMBAT = "first_combat";
    private static final String FIRST_BUILD = "first_build";
    private static final String CONVERSATIONS_100 = "conversations_100";
    private static final String CONVERSATIONS_500 = "conversations_500";
    private static final String DAYS_KNOWN_7 = "days_known_7";
    private static final String DAYS_KNOWN_30 = "days_known_30";
    private static final String DAYS_KNOWN_100 = "days_known_100";
    private static final String FIRST_GIFT = "first_gift";
    private static final String FIRST_DEATH_TOGETHER = "first_death_together";

    private final Set<String> achieved = new LinkedHashSet<>();
    private int conversationCount;
    private long firstMeetingTick = -1;

    public String recordFirstMeeting(long gameTick) {
        try {
            if (achieved.contains(FIRST_MEETING)) return "milestone:already:first_meeting";
            firstMeetingTick = gameTick;
            achieved.add(FIRST_MEETING);
            return "milestone:achieved:first_meeting";
        } catch (Exception e) {
            return "milestone:error:" + e.getMessage();
        }
    }

    public String recordConversation() {
        try {
            conversationCount++;
            if (conversationCount == 100 && !achieved.contains(CONVERSATIONS_100)) {
                achieved.add(CONVERSATIONS_100);
                return "milestone:achieved:conversations_100";
            }
            if (conversationCount == 500 && !achieved.contains(CONVERSATIONS_500)) {
                achieved.add(CONVERSATIONS_500);
                return "milestone:achieved:conversations_500";
            }
            return "milestone:conversation:count=" + conversationCount;
        } catch (Exception e) {
            return "milestone:error:" + e.getMessage();
        }
    }

    public String recordFirstCombat() {
        try {
            if (achieved.contains(FIRST_COMBAT)) return "milestone:already:first_combat";
            achieved.add(FIRST_COMBAT);
            return "milestone:achieved:first_combat";
        } catch (Exception e) {
            return "milestone:error:" + e.getMessage();
        }
    }

    public String recordFirstBuild() {
        try {
            if (achieved.contains(FIRST_BUILD)) return "milestone:already:first_build";
            achieved.add(FIRST_BUILD);
            return "milestone:achieved:first_build";
        } catch (Exception e) {
            return "milestone:error:" + e.getMessage();
        }
    }

    public String recordFirstGift() {
        try {
            if (achieved.contains(FIRST_GIFT)) return "milestone:already:first_gift";
            achieved.add(FIRST_GIFT);
            return "milestone:achieved:first_gift";
        } catch (Exception e) {
            return "milestone:error:" + e.getMessage();
        }
    }

    public String checkDaysKnown(int daysKnown) {
        try {
            if (daysKnown >= 100 && !achieved.contains(DAYS_KNOWN_100)) {
                achieved.add(DAYS_KNOWN_100);
                return "milestone:achieved:days_known_100";
            }
            if (daysKnown >= 30 && !achieved.contains(DAYS_KNOWN_30)) {
                achieved.add(DAYS_KNOWN_30);
                return "milestone:achieved:days_known_30";
            }
            if (daysKnown >= 7 && !achieved.contains(DAYS_KNOWN_7)) {
                achieved.add(DAYS_KNOWN_7);
                return "milestone:achieved:days_known_7";
            }
            return "milestone:none";
        } catch (Exception e) {
            return "milestone:error:" + e.getMessage();
        }
    }

    public boolean hasMilestone(String milestoneId) {
        try {
            return achieved.contains(milestoneId);
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> allMilestones() {
        return List.copyOf(achieved);
    }

    public int conversationCount() {
        return conversationCount;
    }

    public String statusCode() {
        return "milestones:total=" + achieved.size() + ":conversations=" + conversationCount;
    }
}
