package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import dev.aicompanion.mod.AiCompanionMod;

public final class SkillChallengeGenerator {
    public static final int MAX_ACTIVE_CHALLENGES = 5;
    public static final int XP_BONUS_MULTIPLIER = 3;
    public static final long DAILY_RESET_TICKS = 24000L;
    public static final long WEEKLY_RESET_TICKS = 24000L * 7;

    private static final String CHALLENGES_KEY = "ActiveChallenges";
    private static final String NAME_KEY = "Name";
    private static final String SKILL_KEY = "Skill";
    private static final String TARGET_KEY = "Target";
    private static final String PROGRESS_KEY = "Progress";
    private static final String XP_REWARD_KEY = "XpReward";
    private static final String CREATED_TICK_KEY = "CreatedTick";
    private static final String DURATION_KEY = "Duration";

    private final Map<String, ChallengeEntry> activeChallenges = new LinkedHashMap<>();
    private long lastGenerationTick;
    private String lastStatus = "skill.challenge:idle";

    public void generateDailyChallenges(SkillExperienceSystem xpSystem, long gameTick) {
        try {
            if (xpSystem == null) {
                return;
            }
            if (gameTick - this.lastGenerationTick < DAILY_RESET_TICKS && !this.activeChallenges.isEmpty()) {
                return;
            }
            this.activeChallenges.entrySet().removeIf(e -> e.getValue().isExpired(gameTick));
            if (this.activeChallenges.size() >= MAX_ACTIVE_CHALLENGES) {
                return;
            }
            List<ChallengeTemplate> templates = getChallengeTemplates();
            for (ChallengeTemplate template : templates) {
                if (this.activeChallenges.size() >= MAX_ACTIVE_CHALLENGES) {
                    break;
                }
                String key = template.name.toLowerCase(Locale.ROOT);
                if (this.activeChallenges.containsKey(key)) {
                    continue;
                }
                SkillExperienceSystem.SkillType type = resolveType(template.skillCode);
                if (type == null) {
                    continue;
                }
                int level = xpSystem.getLevel(type);
                int scaledTarget = Math.max(1, template.baseTarget + level / 5);
                int xpReward = template.baseXpReward * XP_BONUS_MULTIPLIER;
                this.activeChallenges.put(key, new ChallengeEntry(
                    template.name,
                    template.skillCode,
                    template.description,
                    scaledTarget,
                    0,
                    xpReward,
                    gameTick,
                    template.durationTicks
                ));
            }
            this.lastGenerationTick = gameTick;
            this.lastStatus = "skill.challenge:generated=" + this.activeChallenges.size();
        } catch (Exception e) {
            this.lastStatus = "skill.challenge:gen_error=" + e.getMessage();
        }
    }

    public boolean recordProgress(String challengeName, int amount) {
        try {
            if (challengeName == null) {
                return false;
            }
            String key = challengeName.trim().toLowerCase(Locale.ROOT);
            ChallengeEntry entry = this.activeChallenges.get(key);
            if (entry == null) {
                return false;
            }
            int newProgress = Math.min(entry.target, entry.progress + amount);
            boolean completed = newProgress >= entry.target;
            this.activeChallenges.put(key, new ChallengeEntry(
                entry.name, entry.skillCode, entry.description,
                entry.target, newProgress, entry.xpReward,
                entry.createdTick, entry.durationTicks
            ));
            if (completed) {
                this.lastStatus = "skill.challenge:completed=" + key + ":xp=" + entry.xpReward;
            } else {
                this.lastStatus = "skill.challenge:progress=" + key + ":" + newProgress + "/" + entry.target;
            }
            return completed;
        } catch (Exception e) {
            this.lastStatus = "skill.challenge:progress_error=" + e.getMessage();
            return false;
        }
    }

    public Optional<ChallengeEntry> getCompletedChallenge() {
        try {
            for (Map.Entry<String, ChallengeEntry> entry : this.activeChallenges.entrySet()) {
                if (entry.getValue().isCompleted()) {
                    ChallengeEntry completed = entry.getValue();
                    this.activeChallenges.remove(entry.getKey());
                    return Optional.of(completed);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SkillChallengeGenerator] Swallowed exception", e); // return empty
        }
        return Optional.empty();
    }

    public List<ChallengeEntry> getActiveChallenges() {
        return new ArrayList<>(this.activeChallenges.values());
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (ChallengeEntry entry : this.activeChallenges.values()) {
            NbtCompound c = new NbtCompound();
            c.putString(NAME_KEY, entry.name);
            c.putString(SKILL_KEY, entry.skillCode);
            c.putInt(TARGET_KEY, entry.target);
            c.putInt(PROGRESS_KEY, entry.progress);
            c.putInt(XP_REWARD_KEY, entry.xpReward);
            c.putLong(CREATED_TICK_KEY, entry.createdTick);
            c.putLong(DURATION_KEY, entry.durationTicks);
            list.add(c);
        }
        nbt.put(CHALLENGES_KEY, list);
        nbt.putLong("LastGenTick", this.lastGenerationTick);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.activeChallenges.clear();
            if (nbt.contains(CHALLENGES_KEY, NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList(CHALLENGES_KEY, NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size() && i < MAX_ACTIVE_CHALLENGES; i++) {
                    NbtCompound c = list.getCompound(i);
                    String name = c.getString(NAME_KEY);
                    this.activeChallenges.put(name.toLowerCase(Locale.ROOT), new ChallengeEntry(
                        name,
                        c.getString(SKILL_KEY),
                        "",
                        c.getInt(TARGET_KEY),
                        c.getInt(PROGRESS_KEY),
                        c.getInt(XP_REWARD_KEY),
                        c.getLong(CREATED_TICK_KEY),
                        c.getLong(DURATION_KEY)
                    ));
                }
            }
            if (nbt.contains("LastGenTick")) {
                this.lastGenerationTick = nbt.getLong("LastGenTick");
            }
        } catch (Exception e) {
            this.lastStatus = "skill.challenge:load_error=" + e.getMessage();
        }
    }

    private static SkillExperienceSystem.SkillType resolveType(String code) {
        for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
            if (type.code().equals(code)) {
                return type;
            }
        }
        return null;
    }

    private static List<ChallengeTemplate> getChallengeTemplates() {
        return List.of(
            new ChallengeTemplate("mine_diamonds", "mining", "Mine diamonds", 10, 50, DAILY_RESET_TICKS),
            new ChallengeTemplate("kill_zombies_clean", "combat", "Kill zombies without damage", 5, 40, DAILY_RESET_TICKS),
            new ChallengeTemplate("harvest_crops", "farming", "Harvest crops", 20, 30, DAILY_RESET_TICKS),
            new ChallengeTemplate("place_blocks", "building", "Place blocks", 50, 25, DAILY_RESET_TICKS),
            new ChallengeTemplate("trade_emeralds", "trading", "Complete trades", 3, 35, DAILY_RESET_TICKS),
            new ChallengeTemplate("explore_biomes", "exploration", "Discover new areas", 3, 45, WEEKLY_RESET_TICKS),
            new ChallengeTemplate("craft_tools", "crafting", "Craft items", 10, 20, DAILY_RESET_TICKS)
        );
    }

    public record ChallengeEntry(
        String name,
        String skillCode,
        String description,
        int target,
        int progress,
        int xpReward,
        long createdTick,
        long durationTicks
    ) {
        public boolean isCompleted() {
            return this.progress >= this.target;
        }

        public boolean isExpired(long currentTick) {
            return currentTick - this.createdTick > this.durationTicks;
        }

        public float progressPercent() {
            return this.target > 0 ? (float) this.progress / this.target : 0.0F;
        }
    }

    private record ChallengeTemplate(
        String name,
        String skillCode,
        String description,
        int baseTarget,
        int baseXpReward,
        long durationTicks
    ) {}
}
