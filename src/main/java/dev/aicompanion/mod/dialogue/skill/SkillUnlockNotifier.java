package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import dev.aicompanion.mod.memory.SkillMasteryTracker;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

public final class SkillUnlockNotifier {
    public static final int MAX_PENDING_NOTIFICATIONS = 16;

    private final Deque<SkillNotification> pendingNotifications = new ArrayDeque<>();
    private String lastStatus = "skill.notify:idle";

    public void checkForLevelUp(SkillExperienceSystem xpSystem, SkillMasteryTracker masteryTracker) {
        try {
            if (xpSystem == null || masteryTracker == null) {
                return;
            }
            String levelUpSkill = xpSystem.lastLevelUpSkill();
            if (levelUpSkill == null || levelUpSkill.isBlank()) {
                return;
            }
            SkillExperienceSystem.SkillType type = resolveType(levelUpSkill);
            if (type == null) {
                return;
            }
            int newLevel = xpSystem.getLevel(type);
            SkillMasteryTracker.MasteryLevel mastery = masteryTracker.getMastery(type);
            String abilityDescription = describeNewAbility(type, mastery, newLevel);
            SkillNotification notification = new SkillNotification(
                type.code(),
                newLevel,
                mastery.code(),
                abilityDescription,
                "skill_level_up"
            );
            this.pendingNotifications.addLast(notification);
            while (this.pendingNotifications.size() > MAX_PENDING_NOTIFICATIONS) {
                this.pendingNotifications.removeFirst();
            }
            xpSystem.clearLevelUpNotification();
            this.lastStatus = "skill.notify:level_up=" + type.code() + ":level=" + newLevel;
        } catch (Exception e) {
            this.lastStatus = "skill.notify:error=" + e.getMessage();
        }
    }

    public void checkForMasteryChange(SkillMasteryTracker masteryTracker) {
        try {
            if (masteryTracker == null) {
                return;
            }
            String change = masteryTracker.lastMasteryChange();
            if (change == null || change.isBlank()) {
                return;
            }
            String[] parts = change.split(":");
            if (parts.length < 2) {
                return;
            }
            SkillNotification notification = new SkillNotification(
                parts[0],
                0,
                parts[1],
                "Mastery rank promoted to " + parts[1] + "!",
                "mastery_promotion"
            );
            this.pendingNotifications.addLast(notification);
            while (this.pendingNotifications.size() > MAX_PENDING_NOTIFICATIONS) {
                this.pendingNotifications.removeFirst();
            }
            masteryTracker.clearMasteryChangeNotification();
            this.lastStatus = "skill.notify:mastery=" + change;
        } catch (Exception e) {
            this.lastStatus = "skill.notify:mastery_error=" + e.getMessage();
        }
    }

    public Optional<SkillNotification> pollNotification() {
        SkillNotification notification = this.pendingNotifications.pollFirst();
        return Optional.ofNullable(notification);
    }

    public boolean hasPendingNotifications() {
        return !this.pendingNotifications.isEmpty();
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public String formatChatMessage(SkillNotification notification) {
        if (notification == null) {
            return "";
        }
        if ("mastery_promotion".equals(notification.statusCode)) {
            return "[Skill] " + notification.skillCode + " mastery: " + notification.masteryLevel + "!";
        }
        return "[Skill] " + notification.skillCode + " level " + notification.level
            + " (" + notification.masteryLevel + ") - " + notification.abilityDescription;
    }

    private static SkillExperienceSystem.SkillType resolveType(String code) {
        for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
            if (type.code().equals(code)) {
                return type;
            }
        }
        return null;
    }

    private static String describeNewAbility(SkillExperienceSystem.SkillType type, SkillMasteryTracker.MasteryLevel mastery, int level) {
        if (mastery == SkillMasteryTracker.MasteryLevel.MASTER) {
            return "Can teach player tips about " + type.code();
        }
        if (mastery == SkillMasteryTracker.MasteryLevel.EXPERT) {
            return "Specialization choices now available";
        }
        if (mastery == SkillMasteryTracker.MasteryLevel.SKILLED) {
            return "Advanced techniques unlocked for " + type.code();
        }
        if (mastery == SkillMasteryTracker.MasteryLevel.APPRENTICE) {
            return "Basic proficiency in " + type.code();
        }
        return "Growing experience in " + type.code();
    }

    public record SkillNotification(
        String skillCode,
        int level,
        String masteryLevel,
        String abilityDescription,
        String statusCode
    ) {}
}
