package dev.aicompanion.mod.task.learning;

import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;

public final class NbtLearningSerializer {
    public static final int NBT_VERSION_KEY = 3;
    private static final String VERSION_KEY = "Version";
    private static final String TRACKER_KEY = "SuccessTracker";
    private static final String ACTION_KEY = "Action";
    private static final String SUCCESS_KEY = "SuccessCount";
    private static final String FAILURE_KEY = "FailureCount";
    private static final String STRATEGY_KEY = "StrategyWeights";
    private static final String SKILL_TRACKER_KEY = "SkillTracker";
    private static final String EXPERIENCES_KEY = "Experiences";
    private static final String DEATHS_KEY = "Deaths";
    private static final String DANGER_KEY = "DangerMap";
    private static final String SAFE_PATHS_KEY = "SafePaths";
    private static final String LAST_TICK_KEY = "LastLearningTick";
    private static final String LAST_MILESTONE_KEY = "LastMilestone";
    private static final String WEIGHT_KEY = "Weight";
    private static final String DOMAIN_KEY = "Domain";
    private static final String LEVEL_KEY = "Level";
    private static final String XP_KEY = "Xp";
    private static final String HISTORY_KEY = "History";
    private static final String CONTEXT_KEY = "Context";
    private static final String GAME_TICK_KEY = "GameTick";
    private static final String PERMANENT_KEY = "Permanent";
    private static final String DETAIL_KEY = "Detail";
    private static final String CAUSE_KEY = "Cause";
    private static final String EQUIPMENT_KEY = "Equipment";
    private static final String PREVIOUS_ACTION_KEY = "PreviousAction";
    private static final String POS_KEY = "Pos";
    private static final String RISK_KEY = "Risk";
    private static final String PATH_KEY = "Path";
    private static final String DEFAULT_STRING_VALUE = "";
    private static final double DEFAULT_DOUBLE_VALUE = 0.0D;
    private static final int DEFAULT_INT_VALUE = 0;

    public NbtCompound serialize(LearningEngine engine) {
        NbtCompound root = new NbtCompound();
        root.putInt(VERSION_KEY, NBT_VERSION_KEY);
        if (engine == null) {
            return root;
        }
        NbtList trackerList = new NbtList();
        for (Map.Entry<String, int[]> entry : engine.successTracker().snapshotCounts().entrySet()) {
            NbtCompound trackerNbt = new NbtCompound();
            trackerNbt.putString(ACTION_KEY, entry.getKey());
            trackerNbt.putInt(SUCCESS_KEY, entry.getValue()[0]);
            trackerNbt.putInt(FAILURE_KEY, entry.getValue()[1]);
            trackerList.add(trackerNbt);
        }
        root.put(TRACKER_KEY, trackerList);

        NbtList strategyList = new NbtList();
        for (Map.Entry<String, Double> entry : engine.strategyWeightsSnapshot().entrySet()) {
            NbtCompound strategyNbt = new NbtCompound();
            strategyNbt.putString(ACTION_KEY, entry.getKey());
            strategyNbt.putDouble(WEIGHT_KEY, entry.getValue());
            strategyList.add(strategyNbt);
        }
        root.put(STRATEGY_KEY, strategyList);

        NbtList skillList = new NbtList();
        for (Map.Entry<String, Integer> entry : engine.skillLevelTracker().snapshotLevels().entrySet()) {
            NbtCompound skillNbt = new NbtCompound();
            skillNbt.putString(DOMAIN_KEY, entry.getKey());
            skillNbt.putInt(LEVEL_KEY, entry.getValue());
            skillNbt.putDouble(XP_KEY, engine.skillLevelTracker().snapshotExperience().getOrDefault(entry.getKey(), 0.0D));
            NbtList historyList = new NbtList();
            for (Integer level : engine.skillLevelTracker().levelHistory(entry.getKey())) {
                NbtCompound historyNbt = new NbtCompound();
                historyNbt.putInt(LEVEL_KEY, Math.max(0, level == null ? 0 : level));
                historyList.add(historyNbt);
            }
            skillNbt.put(HISTORY_KEY, historyList);
            skillList.add(skillNbt);
        }
        root.put(SKILL_TRACKER_KEY, skillList);

        NbtList experienceList = new NbtList();
        for (LearningEngine.ExperienceRecord record : engine.experienceRecordsSnapshot()) {
            NbtCompound experienceNbt = new NbtCompound();
            experienceNbt.putString(ACTION_KEY, record.actionId());
            experienceNbt.putString(DOMAIN_KEY, record.domain());
            experienceNbt.putString(CONTEXT_KEY, record.contextKey());
            experienceNbt.putBoolean(SUCCESS_KEY, record.success());
            experienceNbt.putDouble(WEIGHT_KEY, record.weight());
            experienceNbt.putLong(GAME_TICK_KEY, record.gameTick());
            experienceNbt.putBoolean(PERMANENT_KEY, record.permanent());
            experienceNbt.putString(DETAIL_KEY, record.detail());
            experienceList.add(experienceNbt);
        }
        root.put(EXPERIENCES_KEY, experienceList);

        NbtList deathList = new NbtList();
        for (LearningEngine.DeathRecord record : engine.deathRecordsSnapshot()) {
            NbtCompound deathNbt = new NbtCompound();
            deathNbt.putString(CAUSE_KEY, record.causeKey());
            deathNbt.put(POS_KEY, positionNbt(record.pos()));
            deathNbt.putString(EQUIPMENT_KEY, record.equipmentState());
            deathNbt.putString(PREVIOUS_ACTION_KEY, record.previousAction());
            deathNbt.putDouble(WEIGHT_KEY, record.weight());
            deathNbt.putLong(GAME_TICK_KEY, record.gameTick());
            deathNbt.putBoolean(PERMANENT_KEY, record.permanent());
            deathList.add(deathNbt);
        }
        root.put(DEATHS_KEY, deathList);

        NbtList dangerList = new NbtList();
        for (Map.Entry<Long, Double> entry : engine.dangerMapSnapshot().entrySet()) {
            NbtCompound dangerNbt = new NbtCompound();
            dangerNbt.putLong(POS_KEY, entry.getKey());
            dangerNbt.putDouble(RISK_KEY, entry.getValue());
            dangerList.add(dangerNbt);
        }
        root.put(DANGER_KEY, dangerList);

        NbtList safePathList = new NbtList();
        for (Map.Entry<String, Double> entry : engine.safePathScoresSnapshot().entrySet()) {
            NbtCompound safePathNbt = new NbtCompound();
            safePathNbt.putString(PATH_KEY, entry.getKey());
            safePathNbt.putDouble(WEIGHT_KEY, entry.getValue());
            safePathList.add(safePathNbt);
        }
        root.put(SAFE_PATHS_KEY, safePathList);
        root.putLong(LAST_TICK_KEY, engine.lastLearningTick());
        root.putString(LAST_MILESTONE_KEY, engine.latestMilestoneStatus());
        return root;
    }

    public void deserialize(NbtCompound nbt, LearningEngine engine) {
        if (nbt == null || engine == null) {
            return;
        }
        boolean hasStructuredPayload = nbt.contains(TRACKER_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(STRATEGY_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(SKILL_TRACKER_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(EXPERIENCES_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(DEATHS_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(DANGER_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(SAFE_PATHS_KEY, NbtElement.LIST_TYPE)
            || nbt.contains(LAST_TICK_KEY, NbtElement.LONG_TYPE)
            || nbt.contains(LAST_MILESTONE_KEY, NbtElement.STRING_TYPE);
        if (!hasStructuredPayload) {
            return;
        }
        engine.successTracker().resetAll();
        engine.resetExperienceState(false);

        NbtList trackerList = nbt.contains(TRACKER_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(TRACKER_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < trackerList.size(); i++) {
            NbtCompound trackerNbt = trackerList.getCompound(i);
            String actionId = safeString(trackerNbt, ACTION_KEY);
            if (actionId.isBlank()) {
                continue;
            }
            engine.successTracker().restore(
                actionId,
                safeInt(trackerNbt, SUCCESS_KEY),
                safeInt(trackerNbt, FAILURE_KEY)
            );
        }

        NbtList strategyList = nbt.contains(STRATEGY_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(STRATEGY_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < strategyList.size(); i++) {
            NbtCompound strategyNbt = strategyList.getCompound(i);
            engine.restoreStrategyWeight(safeString(strategyNbt, ACTION_KEY), safeDouble(strategyNbt, WEIGHT_KEY));
        }

        NbtList skillList = nbt.contains(SKILL_TRACKER_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(SKILL_TRACKER_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < skillList.size(); i++) {
            NbtCompound skillNbt = skillList.getCompound(i);
            NbtList historyList = skillNbt.contains(HISTORY_KEY, NbtElement.LIST_TYPE)
                ? skillNbt.getList(HISTORY_KEY, NbtElement.COMPOUND_TYPE)
                : new NbtList();
            java.util.List<Integer> history = new java.util.ArrayList<>();
            for (int j = 0; j < historyList.size(); j++) {
                history.add(safeInt(historyList.getCompound(j), LEVEL_KEY));
            }
            engine.skillLevelTracker().restoreState(
                safeString(skillNbt, DOMAIN_KEY),
                safeDouble(skillNbt, XP_KEY),
                history
            );
        }

        NbtList experienceList = nbt.contains(EXPERIENCES_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(EXPERIENCES_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < experienceList.size(); i++) {
            NbtCompound experienceNbt = experienceList.getCompound(i);
            engine.restoreExperienceRecord(new LearningEngine.ExperienceRecord(
                safeString(experienceNbt, ACTION_KEY),
                safeString(experienceNbt, DOMAIN_KEY),
                safeString(experienceNbt, CONTEXT_KEY),
                safeBoolean(experienceNbt, SUCCESS_KEY),
                safeDouble(experienceNbt, WEIGHT_KEY),
                safeLong(experienceNbt, GAME_TICK_KEY),
                safeBoolean(experienceNbt, PERMANENT_KEY),
                safeString(experienceNbt, DETAIL_KEY)
            ));
        }

        NbtList deathList = nbt.contains(DEATHS_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(DEATHS_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < deathList.size(); i++) {
            NbtCompound deathNbt = deathList.getCompound(i);
            engine.restoreDeathRecord(new LearningEngine.DeathRecord(
                safeString(deathNbt, CAUSE_KEY),
                readPosition(deathNbt),
                safeString(deathNbt, EQUIPMENT_KEY),
                safeString(deathNbt, PREVIOUS_ACTION_KEY),
                safeDouble(deathNbt, WEIGHT_KEY),
                safeLong(deathNbt, GAME_TICK_KEY),
                safeBoolean(deathNbt, PERMANENT_KEY)
            ));
        }

        NbtList dangerList = nbt.contains(DANGER_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(DANGER_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < dangerList.size(); i++) {
            NbtCompound dangerNbt = dangerList.getCompound(i);
            engine.restoreDangerEntry(safeLong(dangerNbt, POS_KEY), safeDouble(dangerNbt, RISK_KEY));
        }

        NbtList safePathList = nbt.contains(SAFE_PATHS_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(SAFE_PATHS_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int i = 0; i < safePathList.size(); i++) {
            NbtCompound pathNbt = safePathList.getCompound(i);
            engine.restoreSafePathScore(safeString(pathNbt, PATH_KEY), safeDouble(pathNbt, WEIGHT_KEY));
        }

        engine.restoreLastLearningTick(safeLong(nbt, LAST_TICK_KEY));
        engine.restoreLastMilestoneStatus(safeString(nbt, LAST_MILESTONE_KEY));
    }

    private static NbtCompound positionNbt(BlockPos pos) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        NbtCompound posNbt = new NbtCompound();
        posNbt.putInt("X", safePos.getX());
        posNbt.putInt("Y", safePos.getY());
        posNbt.putInt("Z", safePos.getZ());
        return posNbt;
    }

    private static BlockPos readPosition(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(POS_KEY, NbtElement.COMPOUND_TYPE)) {
            return BlockPos.ORIGIN;
        }
        NbtCompound posNbt = nbt.getCompound(POS_KEY);
        return new BlockPos(
            safeInt(posNbt, "X"),
            safeInt(posNbt, "Y"),
            safeInt(posNbt, "Z")
        );
    }

    private static String safeString(NbtCompound nbt, String key) {
        return nbt != null && nbt.contains(key, NbtElement.STRING_TYPE) ? nbt.getString(key) : DEFAULT_STRING_VALUE;
    }

    private static boolean safeBoolean(NbtCompound nbt, String key) {
        return nbt != null && nbt.contains(key, NbtElement.BYTE_TYPE) && nbt.getBoolean(key);
    }

    private static int safeInt(NbtCompound nbt, String key) {
        if (nbt == null) {
            return DEFAULT_INT_VALUE;
        }
        if (nbt.contains(key, NbtElement.INT_TYPE)) {
            return nbt.getInt(key);
        }
        if (nbt.contains(key, NbtElement.DOUBLE_TYPE)) {
            return (int) Math.round(nbt.getDouble(key));
        }
        return DEFAULT_INT_VALUE;
    }

    private static double safeDouble(NbtCompound nbt, String key) {
        if (nbt == null) {
            return DEFAULT_DOUBLE_VALUE;
        }
        if (nbt.contains(key, NbtElement.DOUBLE_TYPE)) {
            return nbt.getDouble(key);
        }
        if (nbt.contains(key, NbtElement.INT_TYPE)) {
            return nbt.getInt(key);
        }
        return DEFAULT_DOUBLE_VALUE;
    }

    private static long safeLong(NbtCompound nbt, String key) {
        if (nbt == null) {
            return 0L;
        }
        if (nbt.contains(key, NbtElement.LONG_TYPE)) {
            return nbt.getLong(key);
        }
        if (nbt.contains(key, NbtElement.INT_TYPE)) {
            return nbt.getInt(key);
        }
        return 0L;
    }
}
