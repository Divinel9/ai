package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.ai.RecoveryTargeting;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.combat.CombatTargeting;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class KoreanIntentHeuristics {
    private static final Pattern ENGLISH_COUNT_WORD_PATTERN = Pattern.compile("\\b(one|two|three|four|five|six|seven|eight|nine|ten)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern KOREAN_COUNT_WORD_PATTERN = Pattern.compile("(\uD55C|\uD558\uB098|\uB450|\uB458|\uC138|\uC14B|\uB124|\uB137|\uB2E4\uC12F|\uC5EC\uC12F|\uC77C\uACF1|\uC5EC\uB35F|\uC544\uD649|\uC5F4)\\s*(?:\uAC1C|\uAC1C\uB9CC|\uBE14\uB85D|\uBE14\uB85D\uB9CC)?");
    private static final Pattern COUNT_PATTERN = Pattern.compile("(\\d+)\\s*(개|개만|개쯤)?");
    private static final String TARGET_DEICTIC_ENTITY = "deictic_entity";
    private static final String TARGET_DEICTIC_BLOCK = "deictic_block";
    private static final String TARGET_NEAREST_ENEMY = "nearest_enemy";
    private static final String TARGET_HOSTILE = "hostile";
    private static final String TARGET_SCOPE_NEARBY = "nearby";
    private static final String SLOT_DISTANCE_POLICY = "distance_policy";
    private static final String SLOT_DISTANCE_BLOCKS = "distance_blocks";
    private static final String SLOT_LOCATION = "location";
    private static final String SLOT_MOVEMENT_DIRECTION = "movement_direction";
    private static final String SLOT_MOVEMENT_MODIFIER = "movement_modifier";
    private static final String SLOT_SPEED_MULTIPLIER = "speed_multiplier";
    private static final String SLOT_ACCURACY_BONUS = "accuracy_bonus";
    private static final String SLOT_SAFETY_PRIORITY = "safety_priority";
    private static final String DISTANCE_POLICY_CLOSE = "close";
    private static final String DISTANCE_POLICY_MEDIUM = "medium";
    private static final String DISTANCE_POLICY_FAR = "far";
    private static final String LOCATION_AHEAD = "ahead";
    private static final String LOCATION_LEFT = "left";
    private static final String LOCATION_RIGHT = "right";
    private static final String LOCATION_BACK = "back";
    private static final String LOCATION_THERE = "there";
    private static final String LOCATION_ABOVE = "up";
    private static final String LOCATION_BELOW = "down";
    private static final String LOCATION_TOWARD_PLAYER = "toward_player";
    private static final String LOCATION_NORTH = "north";
    private static final String LOCATION_SOUTH = "south";
    private static final String LOCATION_EAST = "east";
    private static final String LOCATION_WEST = "west";
    private static final String LOCATION_NORTHEAST = "northeast";
    private static final String LOCATION_NORTHWEST = "northwest";
    private static final String LOCATION_SOUTHEAST = "southeast";
    private static final String LOCATION_SOUTHWEST = "southwest";
    private static final double FOLLOW_DISTANCE_CLOSE_BLOCKS = 2.5D;
    private static final double FOLLOW_DISTANCE_MEDIUM_BLOCKS = 4.5D;
    private static final double FOLLOW_DISTANCE_FAR_BLOCKS = 6.5D;
    private final QuestionParser questionParser = new QuestionParser();
    private final UndoRedoDetector undoRedoDetector = new UndoRedoDetector();
    private final TimeExpressionCommandParser timeExpressionParser = new TimeExpressionCommandParser();
    private final TargetReferenceParser targetReferenceParser = new TargetReferenceParser();
    private final DirectionParser directionParser = new DirectionParser();
    private final CommandModifierExtractor commandModifierExtractor = new CommandModifierExtractor();

    public List<DialogueIntent> inferSequence(String normalized, String original) {
        String source = original == null || original.isBlank() ? normalized : original;
        return CompoundCommandParser.parseSequence(source, this);
    }

    public Optional<DialogueIntent> infer(String normalized, String original) {
        String safeOriginal = original == null ? "" : original;
        String filteredNormalized = ExclamationFilter.stripExclamations(normalized, RegistryLexicon.getExclamationPatterns());
        String filteredOriginal = ExclamationFilter.stripExclamations(safeOriginal, RegistryLexicon.getExclamationPatterns());
        if (ExclamationFilter.isExclamationOnly(safeOriginal, RegistryLexicon.getExclamationPatterns())
            || ExclamationFilter.isExclamationOnly(normalized, RegistryLexicon.getExclamationPatterns())) {
            return Optional.empty();
        }
        String text = (filteredNormalized + " " + filteredOriginal).toLowerCase(Locale.ROOT);
        if (text.isBlank()) return Optional.of(chat(safeOriginal, "conversation_social", "chat", ""));
        if (RegistryLexicon.matchesCannotDo(text)) return Optional.of(chat(safeOriginal, "conversation_social", "can_not_do", "지금은 안 돼."));
        if (RegistryLexicon.matchesShowTaskQueue(text)) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "show_task_queue", new JsonObject(), "REPORT_TASK_QUEUE", "heuristic-task-queue"));
        if (RegistryLexicon.matchesPauseTask(text) && !RegistryLexicon.matchesStopCombat(text)) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "pause_resume", boolJson("enabled", false), "PAUSE_TASK", "heuristic-task-pause"));
        if (RegistryLexicon.matchesResumeTask(text)) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "pause_resume", boolJson("enabled", true), "RESUME_TASK", "heuristic-task-resume"));
        if (RegistryLexicon.matchesDiagnostics(text)) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "diagnostics", new JsonObject(), "REPORT_DIAGNOSTICS", "heuristic-diagnostics"));
        if (RegistryLexicon.matchesTeachModeOff(text)) {
            return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "teach_mode", boolJson("enabled", false), "SET_TEACH_MODE", "heuristic-teach-off").withTeachMode(false));
        }
        if (RegistryLexicon.matchesTeachMode(text)) {
            return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "teach_mode", boolJson("enabled", true), "SET_TEACH_MODE", "heuristic-teach-on").withTeachMode(true));
        }
        if (RegistryLexicon.matchesVoicePolicy(text)) return Optional.of(voicePolicyIntent(text, safeOriginal));
        if (RegistryLexicon.matchesStandby(text)) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "despawn_or_standby", json("mode", "standby"), "ENTER_STANDBY_MODE", "heuristic-standby"));
        if (RecoveryTargeting.isRecoveryRequest(text)
            && !RegistryLexicon.matchesStopCombat(text)
            && !RegistryLexicon.matchesProtectPlayer(text)
            && !RegistryLexicon.matchesGuardArea(text)) {
            return Optional.of(recoveryIntent(text, safeOriginal));
        }
        if (RegistryLexicon.matchesCombatStyle(text) && !RegistryLexicon.matchesCombatMisc(text)) return Optional.of(combatStyleIntent(text, safeOriginal));
        if (NegationDetector.isNegated(text, RegistryLexicon.getNegationSuffixes(), RegistryLexicon.getNegationPrefixes())) {
            String negatedCore = NegationDetector.extractNegatedCore(text);
            if (RegistryLexicon.matchesStopCombat(text)
                || RegistryLexicon.matchesAttack(negatedCore)
                || RegistryLexicon.matchesProtectPlayer(negatedCore)) {
                return Optional.of(simpleFree(safeOriginal, "protection_combat", "stop_combat", new JsonObject(), "STOP_COMBAT", "heuristic-negated-combat"));
            }
            if (RegistryLexicon.matchesCombatMisc(text)) {
                return Optional.of(combatIntent(text, safeOriginal));
            }
            return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "cancel_task", json("task_scope", "current"), "CANCEL_TASK", "heuristic-negated-task"));
        }

        if (RegistryLexicon.matchesStopCombat(text)) return Optional.of(simpleFree(safeOriginal, "protection_combat", "stop_combat", new JsonObject(), "STOP_COMBAT", "heuristic-stop-combat"));
        if (RegistryLexicon.matchesCancelTask(text)) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "cancel_task", json("task_scope", "current"), "CANCEL_TASK", "heuristic-task-cancel"));
        Optional<DialogueIntent> undoRedoIntent = undoRedoIntent(safeOriginal);
        if (undoRedoIntent.isPresent()) {
            return undoRedoIntent;
        }
        Optional<DialogueIntent> timeDirectiveIntent = timeDirectiveIntent(safeOriginal, text);
        if (timeDirectiveIntent.isPresent()) {
            return timeDirectiveIntent;
        }
        Optional<DialogueIntent> embodiedGameplayIntent = embodiedGameplayIntent(text, safeOriginal);
        if (embodiedGameplayIntent.isPresent()) {
            return embodiedGameplayIntent;
        }
        Optional<DialogueIntent> reportIntent = questionReportIntent(safeOriginal);
        if (reportIntent.isPresent()) {
            return reportIntent;
        }
        Optional<DialogueIntent> directionalMovementIntent = directionalMovementIntent(text, safeOriginal);
        if (directionalMovementIntent.isPresent()) {
            return directionalMovementIntent;
        }

        if (RegistryLexicon.matchesCurrentTask(text)) return Optional.of(simpleFree(safeOriginal, "observation_reporting", "current_task", new JsonObject(), "REPORT_STATUS", "heuristic-current-task"));
        if (RegistryLexicon.matchesDirectionalExplore(text)) return Optional.of(directionOrSearchExploreIntent(text, safeOriginal));
        if (RegistryLexicon.matchesExploration(text)) return Optional.of(explorationIntent(text, safeOriginal));
        if (RegistryLexicon.matchesPiglinBarter(text)) return Optional.of(piglinBarterIntent(text, safeOriginal));
        if (RegistryLexicon.matchesOpenTrade(text)) return Optional.of(simpleFree(safeOriginal, "villagers_trade", "open_trade", new JsonObject(), "OPEN_VILLAGER_TRADE", "heuristic-trade"));
        if (RegistryLexicon.matchesKeepDistance(text)) return Optional.of(keepDistanceIntent(safeOriginal));
        if (RegistryLexicon.matchesPatrol(text)) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.PATROL_AREA, "follow_positioning", "patrol_area", radiusSlots(), "PATROL_AREA", "heuristic-patrol"));
        if (RegistryLexicon.matchesLead(text)) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.LEAD_WAY, "follow_positioning", "lead_way", json("location", "ahead"), "LEAD_WAY", "heuristic-lead"));
        if (RegistryLexicon.matchesProtectPlayer(text)) return Optional.of(protectPlayerIntent(safeOriginal));
        if (RegistryLexicon.matchesGuardArea(text) && !RegistryLexicon.matchesProtectPlayer(text)) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.GUARD_AREA, "follow_positioning", "guard_area", radiusSlots(), "GUARD_AREA", "heuristic-guard"));
        if (RegistryLexicon.matchesWeatherWait(text)) return Optional.of(followIntent(DialogueIntentType.WAIT, safeOriginal, CompanionDirective.WAIT, "follow_positioning", "hold_position", json("wait_for", "weather_clear"), "WAIT", "heuristic-weather-wait"));
        if (RegistryLexicon.matchesWait(text)) return Optional.of(followIntent(DialogueIntentType.WAIT, safeOriginal, CompanionDirective.WAIT, "follow_positioning", "hold_position", new JsonObject(), "WAIT", "heuristic-wait"));
        if (RegistryLexicon.matchesSit(text)) return Optional.of(simpleFree(safeOriginal, "follow_positioning", "sit", new JsonObject(), "SIT", "heuristic-sit"));
        if (RegistryLexicon.matchesStand(text)) return Optional.of(simpleFree(safeOriginal, "follow_positioning", "stand", new JsonObject(), "STAND", "heuristic-stand"));
        if (RegistryLexicon.matchesIdleAutonomous(text)) return Optional.of(simpleFree(safeOriginal, "exploration_navigation", "idle_autonomous", json("subaction", "idle_autonomous"), "OBSERVE_WORLD", "heuristic-autonomy-idle"));
        if (RegistryLexicon.matchesStatusReport(text)) return Optional.of(statusIntent(safeOriginal));
        if (RegistryLexicon.matchesFollow(text)) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.FOLLOW_PLAYER, "follow_positioning", "follow_player", json("distance_policy", "close"), "FOLLOW_PLAYER", "heuristic-follow"));
        if (RegistryLexicon.matchesRegroup(text) && !RegistryLexicon.matchesStopCombat(text)) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.FOLLOW_PLAYER, "follow_positioning", "regroup", json("distance_policy", "close"), "FOLLOW_PLAYER", "heuristic-regroup"));

        if (RegistryLexicon.matchesNetherPortalBuild(text) && RegistryLexicon.matchesNetherPortalBuildAction(text)) return Optional.of(unsupported(safeOriginal, "dimension_portal", "build_nether_portal", "portal-runtime-missing"));
        if (RegistryLexicon.matchesPortalReturn(text) || RegistryLexicon.matchesPortal(text)) return Optional.of(portalIntent(text, safeOriginal));
        Optional<DialogueIntent> inventoryStorageIntent = inventoryStorageIntent(text, safeOriginal);
        if (inventoryStorageIntent.isPresent()) {
            return inventoryStorageIntent;
        }
        if (RegistryLexicon.matchesSign(text)) return Optional.of(unsupported(safeOriginal, "redstone_utility", "sign_text", "utility-runtime-partial"));
        if (RegistryLexicon.matchesJukebox(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "jukebox", new JsonObject(), "PLAY_JUKEBOX", "heuristic-utility-jukebox"));
        if (RegistryLexicon.matchesRingBell(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "ring_bell", json("block_target", "bell"), "RING_BELL", "heuristic-utility-bell"));
        if (RegistryLexicon.matchesToggleBlock(text)) return Optional.of(toggleBlockIntent(text, safeOriginal));
        if (RegistryLexicon.matchesUseGrindstone(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_grindstone", itemSlots(extractEquipmentTarget(text)), "USE_GRINDSTONE", "heuristic-utility-grindstone"));
        if (RegistryLexicon.matchesUseStonecutter(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_stonecutter", itemSlots(extractStonecutterTarget(text)), "USE_STONECUTTER", "heuristic-utility-stonecutter"));
        if (RegistryLexicon.matchesUseLoom(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_loom", itemSlots(extractInventoryTarget(text)), "USE_LOOM", "heuristic-utility-loom"));
        if (RegistryLexicon.matchesUseCartographyTable(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_cartography_table", itemSlots(extractInventoryTarget(text)), "USE_CARTOGRAPHY_TABLE", "heuristic-utility-cartography"));
        if (RegistryLexicon.matchesUseSmithingTable(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_smithing_table", itemSlots(extractEquipmentTarget(text)), "USE_SMITHING_TABLE", "heuristic-utility-smithing"));
        if (RegistryLexicon.matchesUseHopper(text)) return Optional.of(containerUtilityIntent(text, safeOriginal, "USE_HOPPER", "use_hopper"));
        if (RegistryLexicon.matchesUseDispenser(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_dispenser", itemSlots(extractInventoryTarget(text)), "USE_DISPENSER", "heuristic-utility-dispenser"));
        if (RegistryLexicon.matchesUseDropper(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_dropper", itemSlots(extractInventoryTarget(text)), "USE_DROPPER", "heuristic-utility-dropper"));
        if (RegistryLexicon.matchesUseBarrel(text)) return Optional.of(containerUtilityIntent(text, safeOriginal, "USE_BARREL", "use_barrel"));
        if (RegistryLexicon.matchesUseLectern(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_lectern", itemSlots(extractInventoryTarget(text)), "USE_LECTERN", "heuristic-utility-lectern"));
        if (RegistryLexicon.matchesUseChest(text)) return Optional.of(containerUtilityIntent(text, safeOriginal, "USE_CHEST", "use_chest"));
        if (RegistryLexicon.matchesUseEnderChest(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_ender_chest", itemSlots(extractInventoryTarget(text)), "USE_ENDER_CHEST", "heuristic-utility-ender-chest"));
        if (RegistryLexicon.matchesUseCampfire(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_campfire", itemSlots(extractInventoryTarget(text)), "USE_CAMPFIRE", "heuristic-utility-campfire"));
        if (RegistryLexicon.matchesUseSmoker(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_smoker", itemSlots(extractInventoryTarget(text)), "USE_SMOKER", "heuristic-utility-smoker"));
        if (RegistryLexicon.matchesUseBlastFurnace(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_blast_furnace", itemSlots(extractInventoryTarget(text)), "USE_BLAST_FURNACE", "heuristic-utility-blast-furnace"));

        if (RegistryLexicon.matchesCraftQuery(text)) return Optional.of(simpleFree(safeOriginal, "crafting_processing", "query_craftable", new JsonObject(), "QUERY_CRAFTABLE", "heuristic-craft-query"));
        if (RegistryLexicon.matchesSmelt(text) && !RegistryLexicon.matchesSmeltNegative(text)) {
            JsonObject slots = itemSlots(extractInventoryTarget(text));
            int amount = extractRequestedAmount(safeOriginal);
            if (amount > 0) {
                slots.addProperty("item_count", amount);
            }
            return Optional.of(simpleFree(safeOriginal, "crafting_processing", "smelt_or_cook", slots, "SMELT_ITEMS", "heuristic-smelt"));
        }
        if ((RegistryLexicon.matchesCraftExplicit(text) && !RegistryLexicon.matchesCraftExplicitNegative(text))
            || (RegistryLexicon.matchesCraftAction(text) && !extractCraftItemTarget(text).isBlank())) {
            return Optional.of(craftItemIntent(text, safeOriginal));
        }
        if (RegistryLexicon.matchesCraftRecipe(text) && RegistryLexicon.matchesCraftRecipeContext(text)) {
            JsonObject slots = itemSlots(extractCraftRecipeTarget(text));
            int amount = extractRequestedAmount(safeOriginal);
            if (amount > 0) {
                slots.addProperty("item_count", amount);
            }
            return Optional.of(simpleFreeWithAliases(safeOriginal, "crafting_processing", "craft_recipe", slots, List.of("CRAFT_RECIPE", "CRAFT"), "heuristic-craft"));
        }
        if (RegistryLexicon.matchesEnchant(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "enchant_item", itemSlots(extractEquipmentTarget(text)), "ENCHANT_ITEM", "heuristic-enchant"));
        if (RegistryLexicon.matchesBrew(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "brew_potion", itemSlots(extractBrewTarget(text)), "BREW_POTION", "heuristic-brew"));
        if (RegistryLexicon.matchesRepairDamage(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "repair_item", itemSlots(extractEquipmentTarget(text)), "REPAIR_ITEM", "heuristic-repair"));
        if (RegistryLexicon.matchesFish(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "fish", new JsonObject(), "FISH", "heuristic-fish"));
        if (RegistryLexicon.matchesMapView(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "view_map", itemSlots("map"), "VIEW_MAP", "heuristic-view-map"));
        if (RegistryLexicon.matchesShieldRaise(text)) return Optional.of(simpleFree(safeOriginal, "protection_combat", "raise_shield", itemSlots("shield"), "RAISE_SHIELD", "heuristic-raise-shield"));
        if (RegistryLexicon.matchesShieldLower(text)) return Optional.of(simpleFree(safeOriginal, "protection_combat", "lower_shield", new JsonObject(), "LOWER_SHIELD", "heuristic-lower-shield"));
        if (RegistryLexicon.matchesThrowEnderPearl(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "throw_ender_pearl", itemSlots("ender_pearl"), "USE_THROWABLE", "heuristic-throw-pearl"));
        if (RegistryLexicon.matchesThrowSplashPotion(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "throw_splash_potion", itemSlots("splash_potion"), "USE_THROWABLE", "heuristic-throw-splash"));
        if (RegistryLexicon.matchesDisenchant(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "disenchant_item", itemSlots(extractEquipmentTarget(text)), "DISENCHANT_ITEM", "heuristic-disenchant"));
        if (RegistryLexicon.matchesStonecutter(text)) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "use_stonecutter", itemSlots(extractStonecutterTarget(text)), "USE_STONECUTTER", "heuristic-stonecutter"));

        if (RegistryLexicon.matchesPrepareFarmland(text)) return Optional.of(simpleFree(safeOriginal, "farming_crops", "prepare_farmland", cropSlots(text), "PREPARE_FARMLAND", "heuristic-farming"));
        if (RegistryLexicon.matchesHarvestRipe(text) || RegistryLexicon.matchesCheckFarm(text) || RegistryLexicon.matchesHarvestRipeTrigger(text)) return Optional.of(harvestIntent(text, safeOriginal));
        if (RegistryLexicon.matchesPlantSeeds(text) && !RegistryLexicon.matchesPlantSeedsNegative(text)) return Optional.of(simpleFree(safeOriginal, "farming_crops", "plant_crops", cropSlots(text), "PLANT_CROPS", "heuristic-farming"));

        if (RegistryLexicon.matchesDismount(text) && !RegistryLexicon.matchesDismountNegative(text)) {
            return Optional.of(simpleFree(safeOriginal, "follow_positioning", "dismount", new JsonObject(), "DISMOUNT", "heuristic-dismount"));
        }
        if (RegistryLexicon.matchesRide(text)) {
            return Optional.of(simpleFree(safeOriginal, "follow_positioning", "ride_entity", itemSlots(extractRideTarget(text)), "RIDE_ENTITY", "heuristic-ride"));
        }

        if (RegistryLexicon.matchesLeash(text)) return Optional.of(unsupported(safeOriginal, "animals_husbandry", "leash_and_move", "animal-runtime-missing"));
        if (RegistryLexicon.matchesHarvestHoney(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "harvest_honey", new JsonObject(), "HARVEST_HONEY", "heuristic-animal-honey"));
        if (RegistryLexicon.matchesFenceCheck(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "check_fence", new JsonObject(), "CHECK_FENCE", "heuristic-animal-fence"));
        if (RegistryLexicon.matchesLureAnimal(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "lure_animals", itemSlots(extractInventoryTarget(text)), "LURE_ANIMAL", "heuristic-animal-lure"));
        if (RegistryLexicon.matchesAnimalTame(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "tame_entity", itemSlots(extractRideTarget(text)), "TAME_ENTITY", "heuristic-animal-tame"));
        if (RegistryLexicon.matchesShearSheep(text) || (RegistryLexicon.matchesShearSheepTrigger(text) && !RegistryLexicon.matchesShearSheepNegative(text))) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "shear_sheep", new JsonObject(), "SHEAR_SHEEP", "heuristic-animal"));
        if (RegistryLexicon.matchesMilkCow(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "milk_cow", new JsonObject(), "MILK_COW", "heuristic-animal"));
        if (RegistryLexicon.matchesBreedAnimals(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "breed_animals", new JsonObject(), "BREED_ANIMALS", "heuristic-animal"));
        if (RegistryLexicon.matchesFeedAnimals(text)) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "feed_animals", new JsonObject(), "FEED_ANIMALS", "heuristic-animal"));
        if (RegistryLexicon.matchesAnimalInteract(text) || RegistryLexicon.matchesHuntAnimal(text)) return Optional.of(animalInteractIntent(text, safeOriginal));

        if (RegistryLexicon.matchesCombatPriority(text)) return Optional.of(combatPriorityIntent(text, safeOriginal));
        if (RegistryLexicon.matchesLootAfterCombat(text)) return Optional.of(simpleFree(safeOriginal, "protection_combat", "loot_after_combat", new JsonObject(), "GATHER_RESOURCE", "heuristic-loot"));
        if ((RegistryLexicon.matchesAttack(text) || RegistryLexicon.matchesCombatMisc(text)) && !RegistryLexicon.matchesAttackNegative(text)) return Optional.of(combatIntent(text, safeOriginal));
        if (RegistryLexicon.matchesGather(text) && !RegistryLexicon.matchesGatherNegative(text)) return Optional.of(gatherIntent(text, safeOriginal));
        if (RegistryLexicon.matchesPickupDrops(text)) return Optional.of(pickupDropsIntent(text, safeOriginal));
        if (RegistryLexicon.matchesChopTree(text) && !RegistryLexicon.matchesChopTreeNegative(text)) return Optional.of(chopTreeIntent(text, safeOriginal));
        if (RegistryLexicon.matchesDeliverItemsTrigger(text) && RegistryLexicon.matchesDeliverItemsContext(text)) return Optional.of(simpleFree(safeOriginal, "gathering_resources", "bring_to_player", itemSlots(extractInventoryTarget(text)), "DELIVER_ITEMS_TO_PLAYER", "heuristic-deliver"));
        if (RegistryLexicon.matchesStoreItems(text) && !RegistryLexicon.matchesStoreItemsNegative(text)) return Optional.of(storeItemIntent(text, safeOriginal));
        if (has(text, "좀 줘", "나 줘", "give me") && !has(text, "모은 거", "모아온")) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "give_item_to_player", itemSlots(extractInventoryTarget(text)), "DELIVER_ITEMS_TO_PLAYER", "heuristic-give"));
        if (has(text, "상자에서", "배럴에서", "꺼내", "retrieve") || (RegistryLexicon.matchesBringAction(text) && has(text, "상자", "배럴"))) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "retrieve_items", inventorySlots(text), "RETRIEVE_ITEMS_FROM_CONTAINER", "heuristic-retrieve"));
        if (has(text, "받아", "take this", "pick this up") && !has(text, "우유", "milk", "모은 거 나한테 줘")) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "take_item_from_player", itemSlots(extractInventoryTarget(text)), "TAKE_ITEMS_FROM_PLAYER", "heuristic-take"));
        if ((has(text, "검 들어", "착용", "equip") || (RegistryLexicon.matchesHoldAction(text) && RegistryLexicon.matchesSwordKeyword(text))) && !RegistryLexicon.matchesCraftAction(text)) return Optional.of(equipIntent(text, safeOriginal));
        if (RegistryLexicon.matchesSortInventory(text) || RegistryLexicon.matchesSortContainer(text) || RegistryLexicon.matchesSortContainerContext(text) || RegistryLexicon.matchesSortInventoryContext(text)) {
            return Optional.of(simpleFree(
                safeOriginal,
                "inventory_storage",
                "sort_inventory",
                json("scope", RegistryLexicon.matchesSortContainer(text) || RegistryLexicon.matchesSortContainerContext(text) ? "container" : "carried"),
                "SORT_INVENTORY",
                "heuristic-sort"
            ));
        }
        if (has(text, "집 지어", "창고 만들", "build shelter")) return Optional.of(buildIntent(safeOriginal));
        if (has(text, "평평하게", "평탄", "flatten area")) return Optional.of(digIntent(DialogueIntentType.DIG, safeOriginal, "flatten_area", "flatten near player"));
        if (RegistryLexicon.matchesDigHere(text) && !RegistryLexicon.matchesDigHereNegative(text) && !has(text, "감자", "씨앗")) return Optional.of(digIntent(DialogueIntentType.DIG, safeOriginal, "dig_here", "dig near player"));

        if (isExplicitMiningRequest(text)) return Optional.of(miningIntent(text, safeOriginal));

        if (isRenameRequest(text)) return Optional.of(renameIntent(text, safeOriginal));

        return Optional.of(chat(safeOriginal, "conversation_social", "chat", ""));
    }

    private DialogueIntent keepDistanceIntent(String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("distance_policy", "far");
        slots.addProperty("distance_blocks", 6.0D);
        return supported(new DialogueIntent(DialogueIntentType.FOLLOW, original, Optional.of(CompanionDirective.FOLLOW_PLAYER), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.84D, "heuristic-follow-distance"), "follow_positioning", "keep_distance", slots, List.of("FOLLOW_PLAYER"));
    }

    private DialogueIntent explorationIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        String subaction = has(text, "동굴", "cave") ? "search_for_resource_area" : "scout_ahead";
        if (has(text, "동굴", "cave")) {
            slots.addProperty("search_target", "cave");
        }
        return supported(DialogueIntent.freeform(original, 0.8D, "heuristic-explore"), "exploration_navigation", subaction, slots, List.of("EXPLORE_AREA"));
    }

    private DialogueIntent voicePolicyIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        boolean subtitleOnly = has(text, "자막만", "말은 하지 말고", "subtitle only");
        boolean voiceAndText = has(text, "같이 보여", "채팅도 같이", "voice and text");
        slots.addProperty("voice_enabled", !subtitleOnly);
        slots.addProperty("subtitle_enabled", subtitleOnly || voiceAndText);
        if (!subtitleOnly && !voiceAndText) {
            slots.addProperty("voice_enabled", true);
            slots.addProperty("subtitle_enabled", has(text, "음성만", "voice only") ? false : true);
        }
        return simpleFree(original, "system_voice_task_control", "voice_policy", slots, "SET_VOICE_POLICY", "heuristic-voice-policy");
    }

    private DialogueIntent followIntent(DialogueIntentType type, String original, CompanionDirective directive, String family, String subaction, JsonObject slots, String action, String rationale) {
        return supported(new DialogueIntent(type, original, Optional.of(directive), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.82D, rationale), family, subaction, slots, List.of(action));
    }

    private DialogueIntent statusIntent(String original) {
        return supported(new DialogueIntent(DialogueIntentType.STATUS, original, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.8D, "heuristic-status"), "observation_reporting", "status_report", new JsonObject(), List.of("REPORT_STATUS"));
    }

    private DialogueIntent recoveryIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("recovery_mode", RecoveryTargeting.inferRequestedModeFromText(text));
        if (has(text, "안전한 데", "안전한 곳", "safe place")) {
            slots.addProperty("target_scope", "safe_place");
        }
        return supported(
            DialogueIntent.freeform(original, 0.85D, "heuristic-recovery"),
            "fluids_fire_hazards",
            "recover_to_safety",
            slots,
            List.of("RECOVER_TO_SAFETY")
        );
    }

    private DialogueIntent combatIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        String target = CombatTargeting.inferRequestedTargetFromText(text);
        TargetReferenceParser.TargetReference targetReference = this.targetReferenceParser.parseTarget(text);
        slots.addProperty("entity_target", target.isBlank() ? TARGET_HOSTILE : target);
        slots.addProperty("entity_filter", target.isBlank() ? TARGET_HOSTILE : target);
        applyCombatTargetReference(slots, targetReference);
        if (CombatTargeting.isNearbyOnlyRequest(text)) {
            slots.addProperty("nearby_only", true);
            slots.addProperty("target_scope", TARGET_SCOPE_NEARBY);
        }
        return supported(new DialogueIntent(DialogueIntentType.COMBAT, original, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.84D, "heuristic-combat"), "protection_combat", "attack_target", slots, List.of("COMBAT_SUPPORT"));
    }

    private DialogueIntent protectPlayerIntent(String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("protect_target", "player");
        slots.addProperty("entity_target", TARGET_HOSTILE);
        slots.addProperty("entity_filter", TARGET_HOSTILE);
        slots.addProperty("nearby_only", true);
        slots.addProperty("target_scope", TARGET_SCOPE_NEARBY);
        return supported(new DialogueIntent(DialogueIntentType.COMBAT, original, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.84D, "heuristic-protect"), "protection_combat", "protect_player", slots, List.of("PROTECT_PLAYER"));
    }

    private DialogueIntent combatPriorityIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        String target = CombatTargeting.inferRequestedTargetFromText(text);
        if (!target.isBlank()) {
            slots.addProperty("priority_target", target);
        }
        if (RegistryLexicon.matchesCombatPriorityRanged(text)) {
            slots.addProperty("priority_mode", "ranged");
        }
        return supported(new DialogueIntent(DialogueIntentType.COMBAT, original, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.82D, "heuristic-combat-priority"), "protection_combat", "target_priority", slots, List.of("COMBAT_SUPPORT"));
    }

    private DialogueIntent combatStyleIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        if (RegistryLexicon.matchesCombatAggressionHigh(text)) {
            slots.addProperty("aggression", "high");
        } else {
            slots.addProperty("aggression", "low");
            slots.addProperty("retreat_threshold", 0.4D);
        }
        return supported(new DialogueIntent(DialogueIntentType.COMBAT, original, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.82D, "heuristic-combat-style"), "protection_combat", "combat_style", slots, List.of("COMBAT_SUPPORT"));
    }

    private DialogueIntent gatherIntent(String text, String original) {
        String target = extractResourceTarget(text);
        if (target.isBlank()) target = "resource";
        JsonObject slots = json("resource_type", target);
        int amount = extractRequestedAmount(original);
        if (amount > 0) slots.addProperty("item_count", amount);
        return supported(new DialogueIntent(DialogueIntentType.GATHER, original, Optional.of(CompanionDirective.GATHER_RESOURCE), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(target), Optional.empty(), Optional.empty(), false, 0.84D, "heuristic-gather"), "gathering_resources", "gather_resource", slots, List.of("GATHER_RESOURCE"));
    }

    private DialogueIntent pickupDropsIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("resource_type", "drops");
        return supported(new DialogueIntent(DialogueIntentType.GATHER, original, Optional.of(CompanionDirective.GATHER_RESOURCE), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of("drops"), Optional.empty(), Optional.empty(), false, 0.83D, "heuristic-pickup-drops"), "gathering_resources", "pickup_drops", slots, List.of("GATHER_RESOURCE"));
    }

    private DialogueIntent chopTreeIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("resource_type", "wood");
        return supported(new DialogueIntent(DialogueIntentType.GATHER, original, Optional.of(CompanionDirective.GATHER_RESOURCE), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of("wood"), Optional.empty(), Optional.empty(), false, 0.83D, "heuristic-chop"), "mining_digging", "chop_tree", slots, List.of("GATHER_RESOURCE"));
    }

    private DialogueIntent storeItemIntent(String text, String original) {
        JsonObject slots = inventorySlots(text);
        boolean singleItem = slots.has("item_target") && !slots.get("item_target").getAsString().isBlank()
            && !isCategoryTarget(slots.get("item_target").getAsString());
        return singleItem
            ? simpleFree(original, "inventory_storage", "store_item", slots, "STORE_ITEM", "heuristic-store-item")
            : simpleFreeWithAliases(original, "inventory_storage", "store_items", slots, List.of("STORE_ITEMS_IN_CONTAINER", "STORE_ITEM"), "heuristic-store-items");
    }

    private static boolean isCategoryTarget(String target) {
        return target != null && (target.equals("ore") || target.equals("wood") || target.equals("food"));
    }

    private DialogueIntent craftItemIntent(String text, String original) {
        JsonObject slots = itemSlots(extractCraftItemTarget(text));
        int amount = extractRequestedAmount(original);
        if (amount > 0) {
            slots.addProperty("item_count", amount);
        }
        return simpleFreeWithAliases(original, "crafting_processing", "craft_item", slots, List.of("CRAFT_RECIPE", "CRAFT"), "heuristic-craft-item");
    }

    private DialogueIntent portalIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("subaction", has(text, "찾아", "찾아줘") ? "find" : "use");
        if (RegistryLexicon.matchesPortalReturn(text)) {
            slots.addProperty("dimension_target", "overworld");
        } else if (has(text, "네더", "nether")) {
            slots.addProperty("dimension_target", "nether");
        } else if (has(text, "엔드", "end")) {
            slots.addProperty("dimension_target", "end");
        }
        return simpleFreeWithAliases(original, "dimension_portal", "portal_action", slots, List.of("ENTER_PORTAL", "PORTAL"), "heuristic-portal");
    }

    private DialogueIntent piglinBarterIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        slots.addProperty("entity_target", "piglin");
        slots.addProperty("entity_filter", "piglin");
        if (RegistryLexicon.matchesRepeatTrade(text)) {
            slots.addProperty("repeat", true);
        }
        return supported(
            DialogueIntent.freeform(original, 0.82D, "heuristic-piglin-barter"),
            "villagers_trade",
            "piglin_barter",
            slots,
            List.of("BARTER_PIGLIN")
        );
    }

    private DialogueIntent containerUtilityIntent(String text, String original, String action, String subaction) {
        JsonObject slots = itemSlots(extractInventoryTarget(text));
        slots.addProperty(
            "container_mode",
            RegistryLexicon.matchesInspectContainer(text)
                ? "inspect"
                : RegistryLexicon.matchesWithdrawContainer(text) ? "withdraw" : "deposit"
        );
        return simpleFree(original, "redstone_utility", subaction, slots, action, "heuristic-" + subaction);
    }

    private DialogueIntent toggleBlockIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        String blockTarget = RegistryLexicon.resolveBlock(text);
        slots.addProperty("block_target", blockTarget.isBlank() ? "door" : blockTarget);
        return simpleFree(original, "redstone_utility", "toggle_block", slots, "TOGGLE_BLOCK", "heuristic-toggle");
    }

    private DialogueIntent animalInteractIntent(String text, String original) {
        JsonObject slots = new JsonObject();
        boolean isHunt = RegistryLexicon.matchesHuntAnimal(text) || RegistryLexicon.matchesAnimalHunt(text);
        slots.addProperty("subaction", isHunt ? "kill" : "interact");
        String animalType = RegistryLexicon.resolveEntity(text);
        if (!animalType.isBlank()) {
            slots.addProperty("entity_target", animalType);
            slots.addProperty("entity_filter", animalType);
        }
        String action = isHunt ? "HUNT_ANIMAL" : "FEED_ANIMALS";
        return supported(DialogueIntent.freeform(original, 0.81D, "heuristic-animal-interact"), "animals_husbandry", "animal_interact", slots, List.of(action));
    }

    private DialogueIntent equipIntent(String text, String original) {
        JsonObject slots = itemSlots(extractEquipmentTarget(text));
        slots.addProperty("equipment_slot", "mainhand");
        return simpleFree(original, "inventory_storage", "equip_item", slots, "EQUIP_ITEM", "heuristic-equip");
    }

    private DialogueIntent harvestIntent(String text, String original) {
        JsonObject slots = cropSlots(text);
        if (has(text, "다시 심어", "재심어", "replant")) slots.addProperty("replant_after_harvest", true);
        return simpleFree(original, "farming_crops", "harvest_ripe", slots, "HARVEST_RIPE_CROPS", "heuristic-farming");
    }

    private DialogueIntent buildIntent(String original) {
        return supported(new DialogueIntent(DialogueIntentType.BUILD, original, Optional.of(CompanionDirective.BUILD_STRUCTURE), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(original), Optional.empty(), false, 0.82D, "heuristic-build"), "building_placing", "build_structure", json("structure_type", original), List.of("BUILD_STRUCTURE"));
    }

    private DialogueIntent digIntent(DialogueIntentType type, String original, String subaction, String terrain) {
        return supported(new DialogueIntent(type, original, Optional.of(CompanionDirective.DIG_TERRAIN), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(terrain), false, 0.82D, "heuristic-dig"), "mining_digging", subaction, json("terrain_target", terrain), List.of("DIG_TERRAIN"));
    }

    private DialogueIntent miningIntent(String text, String original) {
        String terrainTask = resolveMiningTerrainTask(text);
        JsonObject slots = json("terrain_target", terrainTask);
        if (deicticMiningTarget(text)) {
            slots.addProperty("block_target", TARGET_DEICTIC_BLOCK);
        }
        int amount = extractRequestedAmount(original);
        if (amount > 0) {
            slots.addProperty("item_count", amount);
        }
        return supported(
            new DialogueIntent(
                DialogueIntentType.DIG,
                original,
                Optional.of(CompanionDirective.DIG_TERRAIN),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.of(terrainTask),
                false,
                0.83D,
                "heuristic-mining"
            ),
            "mining_digging",
            deicticMiningTarget(text) ? "dig_here" : "mine_target_block",
            slots,
            List.of("DIG_TERRAIN")
        );
    }

    private DialogueIntent simpleFree(String original, String family, String subaction, JsonObject slots, String action, String rationale) {
        return supported(DialogueIntent.freeform(original, 0.8D, rationale), family, subaction, slots, List.of(action));
    }

    private DialogueIntent simpleFreeWithAliases(String original, String family, String subaction, JsonObject slots, List<String> actions, String rationale) {
        return supported(DialogueIntent.freeform(original, 0.8D, rationale), family, subaction, slots, actions);
    }

    private Optional<DialogueIntent> inventoryStorageIntent(String text, String original) {
        if (RegistryLexicon.matchesStoreItems(text) && !RegistryLexicon.matchesStoreItemsNegative(text)) {
            return Optional.of(storeItemIntent(text, original));
        }
        if (has(text, "좀 줘", "나 줘", "give me") && !has(text, "모은 거", "모아온")) {
            return Optional.of(simpleFree(original, "inventory_storage", "give_item_to_player", itemSlots(extractInventoryTarget(text)), "DELIVER_ITEMS_TO_PLAYER", "heuristic-give"));
        }
        if (has(text, "상자에서", "배럴에서", "꺼내", "retrieve") || (RegistryLexicon.matchesBringAction(text) && has(text, "상자", "배럴"))) {
            return Optional.of(simpleFree(original, "inventory_storage", "retrieve_items", inventorySlots(text), "RETRIEVE_ITEMS_FROM_CONTAINER", "heuristic-retrieve"));
        }
        if (has(text, "받아", "take this", "pick this up") && !has(text, "우유", "milk", "모은 거 나한테 줘")) {
            return Optional.of(simpleFree(original, "inventory_storage", "take_item_from_player", itemSlots(extractInventoryTarget(text)), "TAKE_ITEMS_FROM_PLAYER", "heuristic-take"));
        }
        return Optional.empty();
    }

    private JsonObject rememberPoiSlots(String original, String poiKind) {
        JsonObject slots = new JsonObject();
        String locationHint = original == null ? "" : original.trim();
        slots.addProperty("poi_kind", poiKind);
        slots.addProperty("poi_name", poiKind);
        slots.addProperty("poi_label", resolveRememberPoiLabel(locationHint));
        slots.addProperty("location_hint", locationHint);
        return slots;
    }

    private String resolveRememberPoiLabel(String locationHint) {
        if (locationHint == null || locationHint.isBlank()) {
            return "saved waypoint";
        }
        return RegistryLexicon.resolvePoiName(locationHint);
    }

    private Optional<DialogueIntent> timeDirectiveIntent(String original, String text) {
        TimeExpressionCommandParser.TimeDirective directive = this.timeExpressionParser.parseTimeExpression(text);
        if (directive.pauseCurrent()) {
            return Optional.of(simpleFree(original, "system_voice_task_control", "pause_resume", boolJson("enabled", false), "PAUSE_TASK", "heuristic-time-pause"));
        }
        if (TimeExpressionCommandParser.STATUS_RESUME.equals(directive.statusCode()) || directive.interruptNow()) {
            JsonObject slots = boolJson("enabled", true);
            if (directive.interruptNow()) {
                slots.addProperty("interrupt_now", true);
            }
            return Optional.of(simpleFree(original, "system_voice_task_control", "pause_resume", slots, "RESUME_TASK", "heuristic-time-resume"));
        }
        return Optional.empty();
    }

    private Optional<DialogueIntent> undoRedoIntent(String original) {
        String undoRedo = this.undoRedoDetector.detectUndoRedo(original);
        if (UndoRedoDetector.UNDO_INTENT_CODE.equals(undoRedo)) {
            return Optional.of(simpleFree(original, "system_voice_task_control", "cancel_task", json("task_scope", "current"), "CANCEL_TASK", "heuristic-undo-cancel"));
        }
        if (UndoRedoDetector.REDO_INTENT_CODE.equals(undoRedo)) {
            JsonObject slots = boolJson("enabled", true);
            slots.addProperty("redo_requested", true);
            return Optional.of(simpleFree(original, "system_voice_task_control", "pause_resume", slots, "RESUME_TASK", "heuristic-redo-resume"));
        }
        return Optional.empty();
    }

    private Optional<DialogueIntent> questionReportIntent(String original) {
        if (this.questionParser.parseInventoryQuestion(original)) {
            return Optional.of(simpleFree(original, "observation_reporting", "inventory_report", new JsonObject(), "REPORT_INVENTORY", "heuristic-question-inventory"));
        }
        if (this.questionParser.parseStatusQuestion(original) || this.questionParser.parseStatQuestion(original)) {
            return Optional.of(simpleFree(original, "observation_reporting", "status_report", new JsonObject(), "REPORT_STATUS", "heuristic-question-status"));
        }
        return Optional.empty();
    }

    private Optional<DialogueIntent> embodiedGameplayIntent(String text, String original) {
        String entityTarget = RegistryLexicon.resolveEntity(text);
        String poiName = RegistryLexicon.resolvePoiName(text);
        if (RegistryLexicon.matchesStopFishing(text)) {
            return Optional.of(simpleFree(original, "animals_husbandry", "stop_fishing", new JsonObject(), "STOP_FISHING", "heuristic-stop-fishing"));
        }
        if (RegistryLexicon.matchesFishing(text)) {
            return Optional.of(simpleFree(original, "animals_husbandry", "fish", new JsonObject(), "FISH", "heuristic-fish"));
        }
        if (RegistryLexicon.matchesAnimalTame(text) && "tameable".equals(RegistryLexicon.entityFamily(entityTarget))) {
            JsonObject slots = new JsonObject();
            slots.addProperty("entity_target", entityTarget);
            return Optional.of(simpleFree(original, "animals_husbandry", "tame_entity", slots, "TAME_ENTITY", "heuristic-tame"));
        }
        if (RegistryLexicon.matchesPetNaming(text)) {
            JsonObject slots = new JsonObject();
            if (!entityTarget.isBlank()) {
                slots.addProperty("entity_target", entityTarget);
            }
            return Optional.of(simpleFree(original, "animals_husbandry", "name_entity", slots, "NAME_ENTITY", "heuristic-name-pet"));
        }
        if (RegistryLexicon.matchesPetSummon(text) && "tameable".equals(RegistryLexicon.entityFamily(entityTarget))) {
            JsonObject slots = new JsonObject();
            slots.addProperty("entity_target", entityTarget);
            return Optional.of(simpleFree(original, "animals_husbandry", "summon_pet", slots, "SUMMON_PET", "heuristic-summon-pet"));
        }
        if ("tameable".equals(RegistryLexicon.entityFamily(entityTarget)) && (RegistryLexicon.matchesSit(text) || RegistryLexicon.matchesStand(text))) {
            JsonObject slots = new JsonObject();
            slots.addProperty("entity_target", entityTarget);
            slots.addProperty("sitting", RegistryLexicon.matchesSit(text));
            return Optional.of(simpleFree(original, "animals_husbandry", "pet_posture", slots, "PET_POSTURE", "heuristic-pet-posture"));
        }
        if (RegistryLexicon.matchesPoiList(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "list_poi", new JsonObject(), "LIST_POI", "heuristic-poi-list"));
        }
        if (RegistryLexicon.matchesRememberPoiTrigger(text)) {
            JsonObject slots = rememberPoiSlots(original, poiName);
            return Optional.of(simpleFree(original, "observation_reporting", "save_poi", slots, "SAVE_POI", "heuristic-save-poi"));
        }
        if (RegistryLexicon.matchesNavigatePoi(text) && !"waypoint".equals(poiName)) {
            JsonObject slots = new JsonObject();
            slots.addProperty("poi_name", poiName);
            return Optional.of(simpleFree(original, "exploration_navigation", "navigate_to_poi", slots, "NAVIGATE_TO_POI", "heuristic-navigate-poi"));
        }
        if (RegistryLexicon.matchesPoiQuery(text) && !"waypoint".equals(poiName)) {
            JsonObject slots = new JsonObject();
            slots.addProperty("poi_name", poiName);
            return Optional.of(simpleFree(original, "observation_reporting", "query_poi", slots, "QUERY_POI", "heuristic-query-poi"));
        }
        if (RegistryLexicon.matchesMapView(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "view_map", new JsonObject(), "VIEW_MAP", "heuristic-view-map"));
        }
        if (RegistryLexicon.matchesCompassView(text)) {
            JsonObject slots = new JsonObject();
            slots.addProperty("poi_name", poiName);
            return Optional.of(simpleFree(original, "observation_reporting", "view_compass", slots, "VIEW_COMPASS", "heuristic-view-compass"));
        }
        if (RegistryLexicon.matchesScanArea(text)
            && !RegistryLexicon.matchesDirectionalExplore(text)
            && !RegistryLexicon.matchesGuardArea(text)
            && !RegistryLexicon.matchesProtectPlayer(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "scan_area", new JsonObject(), "SCAN_AREA", "heuristic-scan-area"));
        }
        if (RegistryLexicon.matchesObserveSurroundings(text) && !RegistryLexicon.matchesDirectionalExplore(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "observe_surroundings", new JsonObject(), "OBSERVE_SURROUNDINGS", "heuristic-observe-surroundings"));
        }
        if (RegistryLexicon.matchesBiomeReport(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "report_biome", new JsonObject(), "REPORT_BIOME", "heuristic-report-biome"));
        }
        if (RegistryLexicon.matchesTimeReport(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "report_time", new JsonObject(), "REPORT_TIME", "heuristic-report-time"));
        }
        if (RegistryLexicon.matchesWeatherReport(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "report_weather", new JsonObject(), "REPORT_WEATHER", "heuristic-report-weather"));
        }
        if (RegistryLexicon.matchesLocationReport(text)) {
            return Optional.of(simpleFree(original, "observation_reporting", "report_location", new JsonObject(), "REPORT_LOCATION", "heuristic-report-location"));
        }
        return Optional.empty();
    }

    private Optional<DialogueIntent> directionalMovementIntent(String text, String original) {
        if (RegistryLexicon.matchesDirectionalExplore(text)) {
            return Optional.empty();
        }
        if ((RegistryLexicon.matchesAttack(text) || RegistryLexicon.matchesCombatMisc(text)) && !RegistryLexicon.matchesAttackNegative(text)) {
            return Optional.empty();
        }
        if (RegistryLexicon.matchesProtectPlayer(text)) {
            return Optional.empty();
        }
        String direction = resolveMovementDirection(original, text);
        String modifier = this.commandModifierExtractor.extractModifier(original);
        if (modifier.isBlank()) {
            modifier = this.commandModifierExtractor.extractModifier(text);
        }
        if (direction.isBlank() && modifier.isBlank() && !RegistryLexicon.matchesFollowOffsetPrimary(text)) {
            return Optional.empty();
        }
        if (isDirectionalFollowRequest(text, direction, modifier)) {
            return Optional.of(directionalFollowIntent(original, direction, modifier));
        }
        if (isDirectionalLeadRequest(text, direction, modifier)) {
            return Optional.of(directionalLeadIntent(original, direction, modifier));
        }
        return Optional.empty();
    }

    private boolean isDirectionalFollowRequest(String text, String direction, String modifier) {
        boolean followVerb = RegistryLexicon.matchesFollow(text)
            || RegistryLexicon.matchesRegroup(text)
            || RegistryLexicon.matchesFollowOffsetPrimary(text)
            || has(text, "와", "와줘", "와 봐", "와봐", "합류", "붙어", "붙어줘");
        if (!followVerb) {
            return false;
        }
        return !modifier.isBlank()
            || RegistryLexicon.matchesFollowOffsetPrimary(text)
            || DirectionParser.DIRECTION_TOWARD_PLAYER.equals(direction)
            || DirectionParser.DIRECTION_BACK.equals(direction);
    }

    private boolean isDirectionalLeadRequest(String text, String direction, String modifier) {
        boolean moveVerb = RegistryLexicon.matchesLead(text)
            || RegistryLexicon.matchesDirectionalExplore(text)
            || has(text, "가줘", "가 봐", "가봐", "이동해", "향해", "앞장서", "안내해");
        if (!moveVerb) {
            return false;
        }
        return !direction.isBlank() || !modifier.isBlank();
    }

    private DialogueIntent directionalFollowIntent(String original, String direction, String modifier) {
        JsonObject slots = new JsonObject();
        if (!direction.isBlank()) {
            slots.addProperty(SLOT_MOVEMENT_DIRECTION, direction);
        }
        applyDirectionalFollowDistance(slots, direction, modifier);
        applyMovementModifier(slots, modifier);
        String subaction = DirectionParser.DIRECTION_TOWARD_PLAYER.equals(direction) || DirectionParser.DIRECTION_BACK.equals(direction)
            ? "regroup"
            : "follow_player";
        return supported(
            new DialogueIntent(DialogueIntentType.FOLLOW, original, Optional.of(CompanionDirective.FOLLOW_PLAYER), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.83D, "heuristic-directional-follow"),
            "follow_positioning",
            subaction,
            slots,
            List.of("FOLLOW_PLAYER")
        );
    }

    private void applyDirectionalFollowDistance(JsonObject slots, String direction, String modifier) {
        if (CommandModifierExtractor.MODIFIER_FAST.equals(modifier)) {
            slots.addProperty(SLOT_DISTANCE_POLICY, DISTANCE_POLICY_CLOSE);
            slots.addProperty(SLOT_DISTANCE_BLOCKS, FOLLOW_DISTANCE_CLOSE_BLOCKS);
            return;
        }
        if (CommandModifierExtractor.MODIFIER_SLOW.equals(modifier)) {
            slots.addProperty(SLOT_DISTANCE_POLICY, DISTANCE_POLICY_MEDIUM);
            slots.addProperty(SLOT_DISTANCE_BLOCKS, FOLLOW_DISTANCE_MEDIUM_BLOCKS);
            return;
        }
        if (CommandModifierExtractor.MODIFIER_CAREFUL.equals(modifier)) {
            slots.addProperty(SLOT_DISTANCE_POLICY, DISTANCE_POLICY_FAR);
            slots.addProperty(SLOT_DISTANCE_BLOCKS, FOLLOW_DISTANCE_FAR_BLOCKS);
            return;
        }
        if (DirectionParser.DIRECTION_TOWARD_PLAYER.equals(direction) || DirectionParser.DIRECTION_BACK.equals(direction)) {
            slots.addProperty(SLOT_DISTANCE_POLICY, DISTANCE_POLICY_CLOSE);
            slots.addProperty(SLOT_DISTANCE_BLOCKS, FOLLOW_DISTANCE_CLOSE_BLOCKS);
        }
    }

    private DialogueIntent directionalLeadIntent(String original, String direction, String modifier) {
        JsonObject slots = new JsonObject();
        slots.addProperty(SLOT_LOCATION, leadLocationFor(direction));
        if (!direction.isBlank()) {
            slots.addProperty(SLOT_MOVEMENT_DIRECTION, direction);
        }
        applyMovementModifier(slots, modifier);
        return supported(
            new DialogueIntent(DialogueIntentType.FOLLOW, original, Optional.of(CompanionDirective.EXPLORE_AREA), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.82D, "heuristic-directional-lead"),
            "follow_positioning",
            "lead_way",
            slots,
            List.of("LEAD_WAY")
        );
    }

    private String leadLocationFor(String direction) {
        return switch (direction) {
            case DirectionParser.DIRECTION_LEFT -> LOCATION_LEFT;
            case DirectionParser.DIRECTION_RIGHT -> LOCATION_RIGHT;
            case DirectionParser.DIRECTION_BACK -> LOCATION_BACK;
            case DirectionParser.DIRECTION_UP -> LOCATION_ABOVE;
            case DirectionParser.DIRECTION_DOWN -> LOCATION_BELOW;
            case DirectionParser.DIRECTION_TOWARD_PLAYER -> LOCATION_TOWARD_PLAYER;
            case LOCATION_NORTH -> LOCATION_NORTH;
            case LOCATION_SOUTH -> LOCATION_SOUTH;
            case LOCATION_EAST -> LOCATION_EAST;
            case LOCATION_WEST -> LOCATION_WEST;
            case LOCATION_NORTHEAST -> LOCATION_NORTHEAST;
            case LOCATION_NORTHWEST -> LOCATION_NORTHWEST;
            case LOCATION_SOUTHEAST -> LOCATION_SOUTHEAST;
            case LOCATION_SOUTHWEST -> LOCATION_SOUTHWEST;
            default -> LOCATION_AHEAD;
        };
    }

    private void applyMovementModifier(JsonObject slots, String modifier) {
        if (modifier == null || modifier.isBlank()) {
            return;
        }
        CommandModifierExtractor.ModifierProfile profile = this.commandModifierExtractor.applyModifier(modifier);
        slots.addProperty(SLOT_MOVEMENT_MODIFIER, modifier);
        slots.addProperty(SLOT_SPEED_MULTIPLIER, profile.speedMultiplier());
        slots.addProperty(SLOT_ACCURACY_BONUS, profile.accuracyBonus());
        if (CommandModifierExtractor.MODIFIER_CAREFUL.equals(modifier)) {
            slots.addProperty(SLOT_SAFETY_PRIORITY, true);
        }
    }

    private String resolveMovementDirection(String original, String text) {
        String relativeDirection = this.directionParser.parseDirection(original);
        if (relativeDirection.isBlank()) {
            relativeDirection = this.directionParser.parseDirection(text);
        }
        if (!relativeDirection.isBlank()) {
            return relativeDirection;
        }
        String cardinalDirection = cardinalDirectionOf(original);
        if (!cardinalDirection.isBlank()) {
            return cardinalDirection;
        }
        return cardinalDirectionOf(text);
    }

    private String cardinalDirectionOf(String text) {
        return DirectionExpressionParser.parseDirection(text)
            .map(direction -> switch (direction) {
                case NORTH -> LOCATION_NORTH;
                case SOUTH -> LOCATION_SOUTH;
                case EAST -> LOCATION_EAST;
                case WEST -> LOCATION_WEST;
                case NORTHEAST -> LOCATION_NORTHEAST;
                case NORTHWEST -> LOCATION_NORTHWEST;
                case SOUTHEAST -> LOCATION_SOUTHEAST;
                case SOUTHWEST -> LOCATION_SOUTHWEST;
                case UP -> LOCATION_ABOVE;
                case DOWN -> LOCATION_BELOW;
            })
            .orElse("");
    }

    private void applyCombatTargetReference(JsonObject slots, TargetReferenceParser.TargetReference targetReference) {
        if (targetReference == null || targetReference.value() == null || targetReference.value().isBlank()) {
            return;
        }
        if (TARGET_DEICTIC_ENTITY.equals(targetReference.value()) || TARGET_NEAREST_ENEMY.equals(targetReference.value())) {
            slots.addProperty("entity_target", TARGET_HOSTILE);
            slots.addProperty("entity_filter", TARGET_HOSTILE);
            slots.addProperty("nearby_only", true);
            slots.addProperty("target_scope", TARGET_SCOPE_NEARBY);
            slots.addProperty("target_reference", targetReference.value());
        }
    }

    private DialogueIntent supported(DialogueIntent base, String family, String subaction, JsonObject slots, List<String> actions) {
        return base.withPlan(List.of(new DialoguePlanStep(1, actions.get(0), slots, "The executor confirms the requested state change."))).withOmniMetadata(family, subaction, slots, false, null, actions);
    }

    private DialogueIntent unsupported(String original, String family, String subaction, String reason) {
        return DialogueIntent.freeform(original, 0.66D, reason).withPlan(List.of(new DialoguePlanStep(1, "CHAT", new JsonObject(), "The companion explains the current runtime limitation without claiming action success."))).withOmniMetadata(family, subaction, new JsonObject(), false, reason, List.of("CHAT"));
    }

    private DialogueIntent chat(String original, String family, String subaction, String reply) {
        return DialogueIntent.freeform(original, 0.72D, "heuristic-chat").withGeneratedReply(reply).withPlan(List.of(new DialoguePlanStep(1, "CHAT", new JsonObject(), "The companion replies naturally without claiming world action success."))).withOmniMetadata(family, subaction, new JsonObject(), false, null, List.of("CHAT"));
    }

    private JsonObject radiusSlots() {
        JsonObject slots = new JsonObject();
        slots.addProperty("radius", 6.0D);
        slots.addProperty("location", "current_area");
        return slots;
    }

    private JsonObject boolJson(String key, boolean value) {
        JsonObject slots = new JsonObject();
        slots.addProperty(key, value);
        return slots;
    }

    private JsonObject json(String key, String value) {
        JsonObject slots = new JsonObject();
        slots.addProperty(key, value);
        return slots;
    }

    private JsonObject itemSlots(String item) {
        JsonObject slots = new JsonObject();
        if (item != null && !item.isBlank()) slots.addProperty("item_target", item);
        return slots;
    }

    private JsonObject cropSlots(String text) {
        JsonObject slots = new JsonObject();
        String crop = extractCropTarget(text);
        if (!crop.isBlank()) slots.addProperty("crop_type", crop);
        return slots;
    }

    private JsonObject inventorySlots(String text) {
        JsonObject slots = itemSlots(extractInventoryTarget(text));
        String container = extractContainerType(text);
        if (!container.isBlank()) slots.addProperty("container_type", container);
        return slots;
    }

    private int extractRequestedAmount(String text) {
        Matcher matcher = COUNT_PATTERN.matcher(text == null ? "" : text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        Matcher englishMatcher = ENGLISH_COUNT_WORD_PATTERN.matcher(text == null ? "" : text);
        if (englishMatcher.find()) {
            return countValueForWord(englishMatcher.group(1));
        }
        Matcher koreanMatcher = KOREAN_COUNT_WORD_PATTERN.matcher(text == null ? "" : text);
        if (koreanMatcher.find()) {
            return countValueForWord(koreanMatcher.group(1));
        }
        return 0;
    }

    private String extractResourceTarget(String text) {
        if (has(text, "나무", "목재", "wood", "log")) return "wood";
        if (has(text, "석탄", "coal")) return "coal";
        if (has(text, "돌", "stone", "cobble")) return "stone";
        if (has(text, "흙", "dirt")) return "dirt";
        if (has(text, "모래", "sand")) return "sand";
        if (has(text, "food", "식량", "밀", "당근", "감자", "비트")) return "food";
        if (has(text, "utility", "작업대", "화로", "상자", "배럴")) return "utility";
        return "";
    }

    private String extractInventoryTarget(String text) {
        String storedMetalTarget = resolveStoredMetalTarget(text);
        if (!storedMetalTarget.isBlank()) {
            return storedMetalTarget;
        }
        String resolved = resolveCanonicalItemTarget(text);
        if (!resolved.isBlank()) {
            return resolved;
        }
        if (has(text, "횃불", "torch")) return "torch";
        if (has(text, "화살", "arrow")) return "arrow";
        if (has(text, "곡괭이", "pickaxe")) return "pickaxe";
        if (has(text, "검", "sword")) return "sword";
        if (has(text, "광물", "ore")) return "ore";
        if (has(text, "철", "iron")) return "iron";
        if (has(text, "금", "gold")) return "gold";
        if (has(text, "모래", "sand")) return "sand";
        if (has(text, "고기", "meat", "food")) return "meat";
        if (has(text, "나무", "wood")) return "wood";
        return "";
    }

    private String extractCraftItemTarget(String text) {
        if (has(text, "철", "iron") && has(text, "곡괭이", "pickaxe")) return "iron_pickaxe";
        if (has(text, "다이아", "diamond") && has(text, "검", "sword")) return "diamond_sword";
        if (has(text, "철", "iron") && has(text, "갑옷", "armor")) return "iron_chestplate";
        if (has(text, "곡괭이", "pickaxe")) return "pickaxe";
        if (has(text, "검", "sword")) return "sword";
        if (has(text, "갑옷", "armor")) return "iron_chestplate";
        if (has(text, "양동이", "bucket")) return "bucket";
        if (has(text, "침대", "bed")) return "white_bed";
        if (has(text, "문", "door")) return "oak_door";
        if (has(text, "도끼", "axe")) return "axe";
        if (has(text, "삽", "shovel")) return "shovel";
        return "";
    }

    private DialogueIntent directionOrSearchExploreIntent(String text, String original) {
        String modifier = this.commandModifierExtractor.extractModifier(original);
        if (modifier.isBlank()) {
            modifier = this.commandModifierExtractor.extractModifier(text);
        }
        JsonObject slots = new JsonObject();
        if (has(text, "동굴")) {
            slots.addProperty("search_target", "cave");
            applyMovementModifier(slots, modifier);
            return supported(DialogueIntent.freeform(original, 0.81D, "heuristic-directional-explore"), "exploration_navigation", "search_for_resource_area", slots, List.of("EXPLORE_AREA"));
        }
        slots.addProperty(SLOT_LOCATION, LOCATION_THERE);
        applyMovementModifier(slots, modifier);
        return supported(DialogueIntent.freeform(original, 0.81D, "heuristic-directional-lead-deictic"), "exploration_navigation", "explore_area", slots, List.of("EXPLORE_AREA"));
    }

    private String extractEquipmentTarget(String text) {
        if (has(text, "갑옷", "armor")) return "armor";
        if (has(text, "방패", "shield")) return "shield";
        if (has(text, "활", "bow")) return "bow";
        if (has(text, "검", "sword")) return "sword";
        if (has(text, "곡괭이", "pickaxe")) return "pickaxe";
        if (has(text, "도끼", "axe")) return "axe";
        if (has(text, "삽", "shovel")) return "shovel";
        return "";
    }

    private String extractContainerType(String text) {
        if (has(text, "배럴", "barrel")) return "barrel";
        if (has(text, "상자", "chest")) return "chest";
        return "";
    }

    private String extractCropTarget(String text) {
        if (has(text, "밀", "wheat")) return "wheat";
        if (has(text, "당근", "carrot")) return "carrot";
        if (has(text, "감자", "potato")) return "potato";
        if (has(text, "비트", "beetroot")) return "beetroot";
        if (has(text, "씨앗", "seed")) return "seed";
        return "";
    }

    private String extractCraftRecipeTarget(String text) {
        String resolved = resolveCanonicalItemTarget(text);
        if (!resolved.isBlank()) {
            return resolved;
        }
        if (has(text, "횃불", "torch")) return "torch";
        if (has(text, "상자", "chest")) return "chest";
        if (has(text, "화로", "furnace")) return "furnace";
        if (has(text, "막대기", "stick")) return "stick";
        if (has(text, "사다리", "ladder")) return "ladder";
        if (has(text, "울타리", "fence")) return "fence";
        if (has(text, "곡괭이", "pickaxe")) return "pickaxe";
        if (has(text, "양동이", "bucket")) return "bucket";
        if (has(text, "침대", "bed")) return "white_bed";
        if (has(text, "문", "door")) return "oak_door";
        if (has(text, "빵", "bread")) return "bread";
        if (has(text, "planks", "목재 판자")) return "planks";
        return "";
    }

    private String resolveCanonicalItemTarget(String text) {
        String resolvedItem = RegistryLexicon.resolveItem(text);
        if (!resolvedItem.isBlank()) {
            return resolvedItem;
        }
        String resolvedBlock = RegistryLexicon.resolveBlock(text);
        return switch (resolvedBlock) {
            case "chest", "furnace", "fence", "white_bed", "bed", "oak_door", "door" -> normalizeCraftableBlockTarget(resolvedBlock);
            default -> "";
        };
    }

    private String resolveStoredMetalTarget(String text) {
        if (has(text, "철괴", "iron ingot") || has(text, "철", "iron")) {
            return "iron_ingot";
        }
        if (has(text, "금괴", "gold ingot") || has(text, "금", "gold")) {
            return "gold_ingot";
        }
        if (has(text, "네더라이트 주괴", "netherite ingot")) {
            return "netherite_ingot";
        }
        return "";
    }

    private String normalizeCraftableBlockTarget(String target) {
        return switch (target) {
            case "bed" -> "white_bed";
            case "door" -> "oak_door";
            default -> target;
        };
    }

    private String extractBrewTarget(String text) {
        if (has(text, "힘", "strength")) return "strength";
        if (has(text, "회복", "healing")) return "healing";
        if (has(text, "화염 저항", "fire resistance")) return "fire_resistance";
        if (has(text, "속도", "speed")) return "speed";
        return "healing";
    }

    private String extractStonecutterTarget(String text) {
        if (has(text, "슬랩", "slab")) return "slab";
        if (has(text, "벽돌", "brick")) return "stone_bricks";
        return "stone_bricks";
    }

    private String extractRideTarget(String text) {
        if (RegistryLexicon.matchesRideBoat(text)) return "boat";
        if (RegistryLexicon.matchesRideMinecart(text)) return "minecart";
        String entity = RegistryLexicon.resolveEntity(text);
        return entity.isBlank() ? "horse" : entity;
    }

    private boolean isExplicitMiningRequest(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        boolean hasMiningVerb = has(
            text,
            "\uCE90",
            "\uCE90\uC918",
            "\uAE68",
            "\uAE68\uC918",
            "\uBD80\uC154",
            "\uBD80\uC154\uC918",
            "\uCC44\uAD74",
            "mine",
            "dig",
            "break"
        );
        if (!hasMiningVerb || has(text, "\uBAA8\uC544", "\uBAA8\uC544\uC918", "\uAC10\uC790", "\uC528\uC557")) {
            return false;
        }
        return deicticMiningTarget(text) || !extractMiningTarget(text).isBlank();
    }

    private boolean deicticMiningTarget(String text) {
        return TARGET_DEICTIC_BLOCK.equals(this.targetReferenceParser.parseTarget(text).value())
            || has(
                text,
                "\uAC70\uAE30 \uBE14\uB85D",
                "\uC800\uAE30 \uBE14\uB85D",
                "\uC5EC\uAE30 \uBE14\uB85D",
                "that block",
                "this block"
            );
    }

    private String resolveMiningTerrainTask(String text) {
        if (deicticMiningTarget(text)) {
            return "dig near player";
        }
        String miningTarget = extractMiningTarget(text);
        String inferredTask = ActionRegistry.inferDigTaskFromGatherTarget(miningTarget);
        return inferredTask.isBlank() ? "dig near player" : inferredTask;
    }

    private String extractMiningTarget(String text) {
        if (has(text, "\uCCA0\uAD11\uC11D", "iron ore")) return "iron";
        if (has(text, "\uC11D\uD0C4", "coal")) return "coal";
        if (has(text, "\uB3CC", "stone", "cobble")) return "stone";
        if (has(text, "\uD751\uC554\uC11D", "blackstone")) return "blackstone";
        if (has(text, "\uD604\uBB34\uC554", "basalt")) return "basalt";
        if (has(text, "\uC5D4\uB4DC\uC2A4\uD1A4", "end stone", "endstone")) return "end stone";
        if (has(text, "\uD751\uC694\uC11D", "obsidian")) return "obsidian";
        if (has(text, "\uB808\uB4DC\uC2A4\uD1A4", "redstone")) return "redstone";
        return "";
    }

    private int countValueForWord(String word) {
        if (word == null || word.isBlank()) {
            return 0;
        }
        return switch (word.toLowerCase(Locale.ROOT)) {
            case "one", "\uD55C", "\uD558\uB098" -> 1;
            case "two", "\uB450", "\uB458" -> 2;
            case "three", "\uC138", "\uC14B" -> 3;
            case "four", "\uB124", "\uB137" -> 4;
            case "five", "\uB2E4\uC12F" -> 5;
            case "six", "\uC5EC\uC12F" -> 6;
            case "seven", "\uC77C\uACF1" -> 7;
            case "eight", "\uC5EC\uB35F" -> 8;
            case "nine", "\uC544\uD649" -> 9;
            case "ten", "\uC5F4" -> 10;
            default -> 0;
        };
    }

    private static final Pattern RENAME_PATTERN = Pattern.compile(
        "(?:\uC774\uB984\\s*\uBC14\uAFD4|\uC774\uB984\\s*\uBC14\uAFB8|\uC774\uB984\\s*\uBC14\uAFC0|\uC774\uB984\\s*\uBCC0\uACBD|rename)\\s+(.+)",
        Pattern.CASE_INSENSITIVE
    );

    private boolean isRenameRequest(String text) {
        return RENAME_PATTERN.matcher(text).find();
    }

    private DialogueIntent renameIntent(String text, String original) {
        Matcher matcher = RENAME_PATTERN.matcher(text);
        String newName = matcher.find() ? matcher.group(1).trim() : "";
        JsonObject slots = new JsonObject();
        slots.addProperty("new_name", newName);
        return supported(
            new DialogueIntent(DialogueIntentType.RENAME, original, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), false, 0.9D, "heuristic-rename"),
            "system_voice_task_control", "rename_companion", slots, List.of("RENAME_COMPANION")
        );
    }

    private boolean has(String text, String... parts) {
        for (String part : parts) if (text.contains(part.toLowerCase(Locale.ROOT))) return true;
        return false;
    }
}
