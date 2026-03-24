package dev.aicompanion.mod.combat.strategy;

import dev.aicompanion.mod.agent.AgentContextBuilder;
import dev.aicompanion.mod.combat.CombatMode;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.Box;

public final class CombatAIIntegrator {
    public static final int COMBAT_AI_TICK_INTERVAL = 5;
    static final int STRATEGY_SWITCH_DELAY_TICKS = 10;
    public static final String KEY_COMBAT_AI_STATE = "combat_ai_state";
    public static final String KEY_COMBAT_AI_POSTURE = "combat_ai_posture";
    private static final ThreatPressureAnalyzer PRESSURE_ANALYZER = new ThreatPressureAnalyzer();

    private String currentStrategy = "idle";
    private String lastPressurePosture = ThreatPressureAnalyzer.POSTURE_MELEE;
    private int lastSwitchTick = -STRATEGY_SWITCH_DELAY_TICKS - 1;
    private int evaluationCount;
    private int strategySwitchCount;

    public String evaluateSituation(CombatContext ctx) {
        ThreatPressureAnalyzer.ThreatPressureProfile profile = pressureProfile(ctx);
        this.lastPressurePosture = profile.posture();
        String next = nextStrategy(ctx);
        if (ctx != null && ctx.currentTick() - this.lastSwitchTick >= STRATEGY_SWITCH_DELAY_TICKS) {
            if (!this.currentStrategy.equals(next)) {
                this.strategySwitchCount++;
            }
            this.currentStrategy = next;
            this.lastSwitchTick = ctx.currentTick();
        }
        this.evaluationCount++;
        return this.currentStrategy;
    }

    public AgentContextBuilder addToContext(AgentContextBuilder builder) {
        AgentContextBuilder resolved = builder == null ? AgentContextBuilder.context() : builder;
        return resolved
            .withStringField(KEY_COMBAT_AI_STATE, this.currentStrategy)
            .withStringField(KEY_COMBAT_AI_POSTURE, this.lastPressurePosture);
    }

    public int evaluationCount() {
        return this.evaluationCount;
    }

    public int strategySwitchCount() {
        return this.strategySwitchCount;
    }

    public String integrate(CombatMode mode, String enemyType, float health, int enemyCount, boolean playerNearby) {
        CombatMode resolvedMode = mode == null ? CombatMode.BALANCED : mode;
        AdaptiveCombatStyle adaptiveCombatStyle = new AdaptiveCombatStyle();
        TeamCombatStrategy teamCombatStrategy = new TeamCombatStrategy();
        EnvironmentCombat environmentCombat = new EnvironmentCombat();
        CombatItemUsage combatItemUsage = new CombatItemUsage();
        String style = adaptiveCombatStyle.selectStyle(enemyType, resolvedMode.getAttackRange() > 3.5D ? 5.0F : 2.5F, true, enemyCount > 1);
        String role = teamCombatStrategy.selectRole(playerNearby, health, enemyCount);
        double environmentScore = environmentCombat.evaluateEnvironment(enemyCount >= 3, false, false, enemyCount >= 2);
        boolean usePotion = combatItemUsage.shouldUsePotion(health, true, enemyCount >= 3);
        if (resolvedMode.shouldRetreat(health) || (!playerNearby && enemyCount >= 4)) {
            return "retreat:" + style;
        }
        if (usePotion) {
            return "item:potion:" + role;
        }
        if (environmentScore > 0.9D) {
            return "terrain:advantage:" + style;
        }
        return "engage:" + role + ":" + style;
    }

    private String nextStrategy(CombatContext ctx) {
        if (ctx == null || ctx.enemyCount() <= 0) {
            return "idle";
        }
        ThreatPressureAnalyzer.ThreatPressureProfile profile = pressureProfile(ctx);
        if (ctx.healthRatio() <= 0.3D && ctx.confidence() <= 0.4D) {
            return "retreat";
        }
        if (ctx.combatReadiness() <= 0.35D && profile.demandsLongRetreat()) {
            return "retreat";
        }
        if (ctx.winChance() <= 0.3D && (profile.demandsLongRetreat() || ctx.threatScore() >= 75)) {
            return "retreat";
        }
        if (profile.isOverwhelming() && ctx.healthRatio() <= 0.55D) {
            return "retreat";
        }
        if (ctx.enemyCount() == 1 && !profile.needsCover() && ctx.combatReadiness() >= 0.45D && ctx.confidence() >= 0.45D) {
            return "duel";
        }
        if (ctx.enemyCount() <= 3 || profile.needsCover() || ctx.matchupConfidence() < 0.45D) {
            return "focus_fire";
        }
        return "multi_target";
    }

    public String tickCombatAI(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return evaluateSituation(new CombatContext(0, 0, 1.0D, 0.5D));
        }
        int currentTick = (int) companion.getWorld().getTime();
        if (currentTick % COMBAT_AI_TICK_INTERVAL != 0) {
            return this.currentStrategy;
        }
        int enemyCount = companion.getWorld()
            .getEntitiesByClass(HostileEntity.class, new Box(companion.getBlockPos()).expand(16.0D), HostileEntity::isAlive)
            .size();
        double healthRatio = companion.getMaxHealth() <= 0.0F ? 0.0D : companion.getHealth() / companion.getMaxHealth();
        return evaluateSituation(new CombatContext(enemyCount, currentTick, healthRatio, 0.5D));
    }

    private static ThreatPressureAnalyzer.ThreatPressureProfile pressureProfile(CombatContext ctx) {
        if (ctx == null) {
            return PRESSURE_ANALYZER.analyze("", 1, 1, 16.0D);
        }
        return PRESSURE_ANALYZER.analyze(
            ctx.primaryThreatType(),
            ctx.sameTypeCount(),
            ctx.sameFamilyCount(),
            ctx.nearestThreatDistance(),
            ctx.combatReadiness(),
            ctx.matchupConfidence(),
            ctx.averageIncomingDamage()
        );
    }

    public record CombatContext(
        int enemyCount,
        int currentTick,
        double healthRatio,
        double confidence,
        String primaryThreatType,
        int sameTypeCount,
        int sameFamilyCount,
        double nearestThreatDistance,
        double combatReadiness,
        int threatScore,
        double winChance,
        double matchupConfidence,
        double averageIncomingDamage
    ) {
        public CombatContext(int enemyCount, int currentTick) {
            this(enemyCount, currentTick, 1.0D, 0.5D, "", 1, Math.max(1, enemyCount), 16.0D, 0.5D, 0, 0.5D, 0.5D, 0.0D);
        }

        public CombatContext(int enemyCount, int currentTick, double healthRatio, double confidence) {
            this(enemyCount, currentTick, healthRatio, confidence, "", 1, Math.max(1, enemyCount), 16.0D, 0.5D, 0, 0.5D, confidence, 0.0D);
        }
    }
}
