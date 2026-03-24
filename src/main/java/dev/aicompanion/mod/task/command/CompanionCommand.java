package dev.aicompanion.mod.task.command;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.CompanionLocator;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.entity.ModEntities;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class CompanionCommand {
    public static final String COMMAND_ROOT = "companion";
    private static final int ADMIN_PERMISSION_LEVEL = 2;
    private static final double MAX_COMMAND_RANGE = 64.0D;
    private static final long HEAL_COOLDOWN_TICKS = 6000L;
    private static final long RESET_COOLDOWN_TICKS = 12000L;
    private static final long HUNDRED_DAYS_TICKS = 2400000L;
    private static final long SURVIVAL_CHECK_INTERVAL = 12000L;
    private static final String ADVANCEMENT_NAMESPACE = "ai-companion";
    private static final String ADVANCEMENT_SUMMONED = "companion_summoned";
    private static final String ADVANCEMENT_FIRST_KILL = "first_combat_victory";
    private static final String ADVANCEMENT_DIAMOND = "diamond_discovery";
    private static final String ADVANCEMENT_STRUCTURE = "house_built";
    private static final String ADVANCEMENT_CLOSE_FRIEND = "close_friend";
    private static final String ADVANCEMENT_SURVIVAL = "hundred_days";
    private static final Map<UUID, Long> HEAL_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RESET_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Set<UUID> FIRST_KILL_TRACKED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> DIAMOND_TRACKED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> STRUCTURE_TRACKED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> CLOSE_FRIEND_TRACKED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> SURVIVAL_TRACKED = ConcurrentHashMap.newKeySet();
    private static final SuggestionProvider<ServerCommandSource> STYLE_SUGGESTIONS =
        (context, builder) -> CommandSource.suggestMatching(
            java.util.Arrays.stream(SocialStyle.values()).map(Enum::name),
            builder
        );
    private static final SuggestionProvider<ServerCommandSource> AUTONOMY_SUGGESTIONS =
        (context, builder) -> CommandSource.suggestMatching(
            java.util.Arrays.stream(AutonomyLevel.values()).map(Enum::name),
            builder
        );

    private CompanionCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal(COMMAND_ROOT)
            .executes(CompanionCommand::showHelp)
            .then(literal("help").executes(CompanionCommand::showHelp))
            .then(literal("heal").executes(context -> heal(context, null))
                .then(argument("name", StringArgumentType.word())
                    .executes(context -> heal(context, StringArgumentType.getString(context, "name")))))
            .then(literal("reset").executes(context -> reset(context, null))
                .then(argument("name", StringArgumentType.word())
                    .executes(context -> reset(context, StringArgumentType.getString(context, "name")))))
            .then(literal("stats").executes(context -> stats(context, null))
                .then(argument("name", StringArgumentType.word())
                    .executes(context -> stats(context, StringArgumentType.getString(context, "name")))))
            .then(literal("style")
                .then(argument("style", StringArgumentType.word()).suggests(STYLE_SUGGESTIONS)
                    .executes(context -> setStyle(context, null, StringArgumentType.getString(context, "style")))
                    .then(argument("name", StringArgumentType.word())
                        .executes(context -> setStyle(
                            context,
                            StringArgumentType.getString(context, "name"),
                            StringArgumentType.getString(context, "style")
                        )))))
            .then(literal("autonomy")
                .then(argument("autonomy", StringArgumentType.word()).suggests(AUTONOMY_SUGGESTIONS)
                    .executes(context -> setAutonomy(context, null, StringArgumentType.getString(context, "autonomy")))
                    .then(argument("name", StringArgumentType.word())
                        .executes(context -> setAutonomy(
                            context,
                            StringArgumentType.getString(context, "name"),
                            StringArgumentType.getString(context, "autonomy")
                        ))))));
    }

    public static void triggerSummoned(ServerPlayerEntity player, CompanionEntity companion) {
        grantAdvancement(player, ADVANCEMENT_SUMMONED);
        if (companion != null) {
            companion.getMemorySystem().recordTimedEvent("advancement", ADVANCEMENT_SUMMONED, companion.getWorld().getTime());
        }
    }

    public static void triggerFirstKill(ServerPlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null || !FIRST_KILL_TRACKED.add(companion.getUuid())) {
            return;
        }
        grantAdvancement(player, ADVANCEMENT_FIRST_KILL);
    }

    public static void triggerDiamond(ServerPlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null || !DIAMOND_TRACKED.add(companion.getUuid())) {
            return;
        }
        grantAdvancement(player, ADVANCEMENT_DIAMOND);
    }

    public static void triggerStructureComplete(ServerPlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null || !STRUCTURE_TRACKED.add(companion.getUuid())) {
            return;
        }
        grantAdvancement(player, ADVANCEMENT_STRUCTURE);
    }

    public static void triggerRelationshipLevel(ServerPlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null) {
            return;
        }
        String title = companion.getRelationshipState().getRelationshipTitle(companion.getRelationshipState().trust());
        if (!"title.close_friend".equals(title) && !"title.best_friend".equals(title)) {
            return;
        }
        if (!CLOSE_FRIEND_TRACKED.add(companion.getUuid())) {
            return;
        }
        grantAdvancement(player, ADVANCEMENT_CLOSE_FRIEND);
    }

    public static void triggerSurvivalDays(ServerPlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null) {
            return;
        }
        if (companion.getCompanionAge() < HUNDRED_DAYS_TICKS || !SURVIVAL_TRACKED.add(companion.getUuid())) {
            return;
        }
        grantAdvancement(player, ADVANCEMENT_SURVIVAL);
    }

    public static void tickSurvivalAdvancement(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long tick = companion.getWorld().getTime();
        if (Math.floorMod(tick, SURVIVAL_CHECK_INTERVAL) != 0L) {
            return;
        }
        triggerSurvivalDays(companion.getOwnerPlayer(), companion);
        triggerRelationshipLevel(companion.getOwnerPlayer(), companion);
    }

    private static int showHelp(CommandContext<ServerCommandSource> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> info("companion heal [name] - restore health and clear effects"), false);
        source.sendFeedback(() -> info("companion reset [name] - clear current live state"), false);
        source.sendFeedback(() -> info("companion stats [name] - show runtime summary"), false);
        source.sendFeedback(() -> info("companion style <style> [name] - change social style"), false);
        source.sendFeedback(() -> info("companion autonomy <level> [name] - change autonomy"), false);
        logExecution(source, null, "help", true, "listed");
        return 1;
    }

    private static int heal(CommandContext<ServerCommandSource> context, String requestedName) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        CompanionEntity companion = resolveTarget(source, player, requestedName);
        if (companion == null || !isAllowed(source, player, companion)) {
            return denied(source, companion, "heal");
        }
        if (!cooldownReady(source, HEAL_COOLDOWNS, player.getUuid(), HEAL_COOLDOWN_TICKS, "heal")) {
            return 0;
        }
        companion.setHealth(companion.getMaxHealth());
        companion.addFood(20, 20.0D);
        for (StatusEffectInstance effect : Set.copyOf(companion.getStatusEffects())) {
            companion.removeStatusEffect(effect.getEffectType());
        }
        companion.getEmotionController().forceEmotion(EmotionState.CALM, 0, companion.getWorld().getTime());
        companion.getBehaviorSettings().setLastWorkCycleSummary("command:heal");
        HEAL_COOLDOWNS.put(player.getUuid(), companion.getWorld().getTime());
        source.sendFeedback(() -> success("healed " + companion.getDisplayName().getString()), false);
        logExecution(source, companion, "heal", true, "restored");
        return 1;
    }

    private static int reset(CommandContext<ServerCommandSource> context, String requestedName) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        CompanionEntity companion = resolveTarget(source, player, requestedName);
        if (companion == null || !isAllowed(source, player, companion)) {
            return denied(source, companion, "reset");
        }
        if (!cooldownReady(source, RESET_COOLDOWNS, player.getUuid(), RESET_COOLDOWN_TICKS, "reset")) {
            return 0;
        }
        companion.getNavigation().stop();
        companion.setTarget(null);
        companion.setAttacker(null);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        companion.getBehaviorSettings().setRequestedBuild("");
        companion.getBehaviorSettings().setRequestedResource("");
        companion.getBehaviorSettings().setRequestedTerrainTask("");
        companion.getBehaviorSettings().setRequestedInventoryAction("");
        companion.getBehaviorSettings().setRequestedCraftAction("");
        companion.getBehaviorSettings().setRequestedFarmingAction("");
        companion.getBehaviorSettings().setRequestedTradeAction("");
        companion.getBehaviorSettings().setRequestedUtilityAction("");
        companion.getBehaviorSettings().setRequestedExplorationTarget("");
        companion.getBehaviorSettings().setLastWorkCycleSummary("command:reset");
        companion.getBehaviorSettings().setLastDialogueContextSummary("command:reset");
        companion.getEmotionController().forceEmotion(EmotionState.CALM, 0, companion.getWorld().getTime());
        RESET_COOLDOWNS.put(player.getUuid(), companion.getWorld().getTime());
        source.sendFeedback(() -> success("reset " + companion.getDisplayName().getString()), false);
        logExecution(source, companion, "reset", true, "observe_world");
        return 1;
    }

    private static int stats(CommandContext<ServerCommandSource> context, String requestedName) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        CompanionEntity companion = resolveTarget(source, player, requestedName);
        if (companion == null || !isAllowed(source, player, companion)) {
            return denied(source, companion, "stats");
        }
        CompanionStatsView view = CompanionStatsView.capture(companion);
        source.sendFeedback(() -> info("name=" + companion.getDisplayName().getString()
            + " style=" + companion.getBehaviorSettings().getSocialStyle().name()
            + " autonomy=" + companion.getBehaviorSettings().getAutonomy().name()), false);
        source.sendFeedback(() -> info("kills=" + view.totalKills
            + " mined=" + view.totalMined
            + " built=" + view.totalBuilt
            + " interactions=" + view.totalInteractions
            + " survival_ticks=" + view.survivalTicks), false);
        source.sendFeedback(() -> info("top_combat=" + view.topCombat
            + " top_mining=" + view.topMining
            + " top_building=" + view.topBuilding), false);
        source.sendFeedback(() -> info("status=" + companion.getStatusData().getDebugInfo()), false);
        logExecution(source, companion, "stats", true, "shown");
        return 1;
    }

    private static int setStyle(CommandContext<ServerCommandSource> context, String requestedName, String rawStyle) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        CompanionEntity companion = resolveTarget(source, player, requestedName);
        if (companion == null || !isAllowed(source, player, companion)) {
            return denied(source, companion, "style");
        }
        SocialStyle style;
        try {
            style = SocialStyle.valueOf(rawStyle.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            source.sendError(failure("unknown style " + rawStyle));
            logExecution(source, companion, "style", false, rawStyle);
            return 0;
        }
        companion.getBehaviorSettings().setSocialStyle(style);
        companion.getBehaviorSettings().setLastWorkCycleSummary("command:style:" + style.name().toLowerCase(Locale.ROOT));
        companion.getStatusData().forceDirty();
        source.sendFeedback(() -> success("style set to " + style.name()), false);
        logExecution(source, companion, "style", true, style.name());
        return 1;
    }

    private static int setAutonomy(CommandContext<ServerCommandSource> context, String requestedName, String rawAutonomy) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        CompanionEntity companion = resolveTarget(source, player, requestedName);
        if (companion == null || !isAllowed(source, player, companion)) {
            return denied(source, companion, "autonomy");
        }
        AutonomyLevel autonomy;
        try {
            autonomy = AutonomyLevel.valueOf(rawAutonomy.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            source.sendError(failure("unknown autonomy " + rawAutonomy));
            logExecution(source, companion, "autonomy", false, rawAutonomy);
            return 0;
        }
        companion.getBehaviorSettings().setAutonomy(autonomy);
        companion.getBehaviorSettings().setLastWorkCycleSummary("command:autonomy:" + autonomy.name().toLowerCase(Locale.ROOT));
        companion.getStatusData().forceDirty();
        source.sendFeedback(() -> success("autonomy set to " + autonomy.name()), false);
        logExecution(source, companion, "autonomy", true, autonomy.name());
        return 1;
    }

    private static CompanionEntity resolveTarget(ServerCommandSource source, ServerPlayerEntity player, String requestedName) {
        if (player == null) {
            return null;
        }
        if (requestedName == null || requestedName.isBlank()) {
            CompanionEntity owned = CompanionLocator.findOwnedCompanion(player);
            if (owned != null) {
                return owned;
            }
        }
        String normalizedName = requestedName == null ? "" : requestedName.trim().toLowerCase(Locale.ROOT);
        return source.getWorld().getEntitiesByType(
                ModEntities.COMPANION,
                entity -> entity.isAlive()
                    && entity.squaredDistanceTo(player) <= MAX_COMMAND_RANGE * MAX_COMMAND_RANGE
                    && (normalizedName.isBlank() || entity.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(normalizedName))
            ).stream()
            .sorted(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(player)))
            .findFirst()
            .orElse(null);
    }

    private static boolean isAllowed(ServerCommandSource source, ServerPlayerEntity player, CompanionEntity companion) {
        return companion != null && (isOwner(player, companion) || hasAdminOverride(source));
    }

    public static boolean isOwner(ServerPlayerEntity player, CompanionEntity companion) {
        return player != null
            && companion != null
            && companion.getOwnerUuid() != null
            && companion.getOwnerUuid().equals(player.getUuid());
    }

    public static boolean hasAdminOverride(ServerCommandSource source) {
        return source != null && source.hasPermissionLevel(ADMIN_PERMISSION_LEVEL);
    }

    private static int denied(ServerCommandSource source, CompanionEntity companion, String command) {
        if (companion == null) {
            source.sendError(failure("no companion available"));
            logExecution(source, null, command, false, "missing");
            return 0;
        }
        source.sendError(failure("permission denied for " + companion.getDisplayName().getString()));
        logExecution(source, companion, command, false, "denied");
        return 0;
    }

    private static boolean cooldownReady(
        ServerCommandSource source,
        Map<UUID, Long> cooldowns,
        UUID playerId,
        long cooldownTicks,
        String label
    ) {
        long currentTick = source.getWorld().getTime();
        long lastTick = cooldowns.getOrDefault(playerId, Long.MIN_VALUE);
        if (lastTick != Long.MIN_VALUE && currentTick - lastTick < cooldownTicks) {
            long remaining = cooldownTicks - (currentTick - lastTick);
            source.sendError(failure(label + " cooldown_ticks=" + remaining));
            return false;
        }
        return true;
    }

    private static void grantAdvancement(ServerPlayerEntity player, String advancementPath) {
        if (player == null || player.getServer() == null) {
            return;
        }
        AdvancementEntry advancement = player.getServer().getAdvancementLoader().get(Identifier.of(ADVANCEMENT_NAMESPACE, advancementPath));
        if (advancement == null) {
            return;
        }
        Set<String> remaining = new LinkedHashSet<>();
        player.getAdvancementTracker().getProgress(advancement).getUnobtainedCriteria().forEach(remaining::add);
        for (String criterion : remaining) {
            player.getAdvancementTracker().grantCriterion(advancement, criterion);
        }
    }

    private static void logExecution(ServerCommandSource source, CompanionEntity companion, String command, boolean success, String detail) {
        String actor = source == null || source.getName() == null ? "unknown" : source.getName();
        String target = companion == null ? "-" : companion.getDisplayName().getString();
        AiCompanionMod.LOGGER.info(
            "CompanionCommand actor={} target={} command={} success={} detail={}",
            actor,
            target,
            command,
            success,
            detail == null ? "" : detail
        );
    }

    private static Text success(String message) {
        return Text.literal(message).formatted(Formatting.GREEN);
    }

    private static Text failure(String message) {
        return Text.literal(message).formatted(Formatting.RED);
    }

    private static Text info(String message) {
        return Text.literal(message).formatted(Formatting.YELLOW);
    }

    private record CompanionStatsView(
        int totalKills,
        int totalMined,
        int totalBuilt,
        long totalInteractions,
        long survivalTicks,
        String topCombat,
        String topMining,
        String topBuilding
    ) {
        static CompanionStatsView capture(CompanionEntity companion) {
            Map<String, Integer> combat = companion.getMemorySystem().getStatsForPeriod("combat", 0L, companion.getCompanionAge() / 24000L + 1L);
            Map<String, Integer> mining = companion.getMemorySystem().getStatsForPeriod("mining", 0L, companion.getCompanionAge() / 24000L + 1L);
            Map<String, Integer> building = companion.getMemorySystem().getStatsForPeriod("building", 0L, companion.getCompanionAge() / 24000L + 1L);
            int totalKills = combat.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith("kill:"))
                .mapToInt(Map.Entry::getValue)
                .sum();
            int totalMined = mining.values().stream().mapToInt(Integer::intValue).sum();
            int totalBuilt = building.values().stream().mapToInt(Integer::intValue).sum();
            return new CompanionStatsView(
                totalKills,
                totalMined,
                totalBuilt,
                companion.getRelationshipState().totalInteractions(),
                companion.getCompanionAge(),
                combat.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("none"),
                mining.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("none"),
                building.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("none")
            );
        }
    }
}
