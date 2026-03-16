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

    public Optional<DialogueIntent> infer(String normalized, String original) {
        String safeOriginal = original == null ? "" : original;
        String text = ((normalized == null ? "" : normalized) + " " + safeOriginal).toLowerCase(Locale.ROOT);
        if (text.isBlank()) return Optional.of(chat(safeOriginal, "conversation_social", "chat", ""));

        if (has(text, "할 일 목록", "작업 목록", "task queue")) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "show_task_queue", new JsonObject(), "REPORT_TASK_QUEUE", "heuristic-task-queue"));
        if (has(text, "작업 취소", "명령 취소", "그만해", "cancel task")) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "cancel_task", json("task_scope", "current"), "CANCEL_TASK", "heuristic-task-cancel"));
        if (has(text, "잠깐 멈춰", "멈춰", "보류", "pause task")) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "pause_resume", boolJson("enabled", false), "PAUSE_TASK", "heuristic-task-pause"));
        if (has(text, "이어서 해", "다시 시작", "resume task")) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "pause_resume", boolJson("enabled", true), "RESUME_TASK", "heuristic-task-resume"));
        if (has(text, "진단", "왜 못 하고", "막힌 이유", "diagnostics")) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "diagnostics", new JsonObject(), "REPORT_DIAGNOSTICS", "heuristic-diagnostics"));
        if (has(text, "음성만", "채팅도 같이", "자막만", "voice", "subtitle")) return Optional.of(voicePolicyIntent(text, safeOriginal));
        if (has(text, "스탠바이", "조용히 대기", "호출할 때까지 쉬어", "standby")) return Optional.of(simpleFree(safeOriginal, "system_voice_task_control", "despawn_or_standby", json("mode", "standby"), "ENTER_STANDBY_MODE", "heuristic-standby"));

        if (has(text, "앞쪽", "정찰", "scout", "탐색", "동굴", "찾아봐", "찾아 봐")) return Optional.of(explorationIntent(text, safeOriginal));
        if (has(text, "주민 거래", "거래 확인", "trade villager", "open trade")) return Optional.of(simpleFree(safeOriginal, "villagers_trade", "open_trade", new JsonObject(), "OPEN_VILLAGER_TRADE", "heuristic-trade"));
        if (has(text, "좀 떨어져 있어", "조금 떨어져서", "조금만 떨어져서", "멀찍이", "거리 두고", "keep distance", "議곌툑留??⑥뼱?몄꽌")) return Optional.of(keepDistanceIntent(safeOriginal));
        if (has(text, "순찰", "한 바퀴 돌아", "patrol")) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.PATROL_AREA, "follow_positioning", "patrol_area", radiusSlots(), "PATROL_AREA", "heuristic-patrol"));
        if (has(text, "앞장서", "안내해", "lead")) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.LEAD_WAY, "follow_positioning", "lead_way", json("location", "ahead"), "LEAD_WAY", "heuristic-lead"));
        if (has(text, "지켜", "감시", "경계", "guard")) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.GUARD_AREA, "follow_positioning", "guard_area", radiusSlots(), "GUARD_AREA", "heuristic-guard"));
        if (has(text, "여기서 기다려", "기다려", "가만히 있어", "hold position")) return Optional.of(followIntent(DialogueIntentType.WAIT, safeOriginal, CompanionDirective.WAIT, "follow_positioning", "hold_position", new JsonObject(), "WAIT", "heuristic-wait"));
        if (has(text, "상태 보고", "상태 알려", "지금 상태", "status report")) return Optional.of(statusIntent(safeOriginal));
        if (has(text, "따라와", "따라", "follow")) return Optional.of(followIntent(DialogueIntentType.FOLLOW, safeOriginal, CompanionDirective.FOLLOW_PLAYER, "follow_positioning", "follow_player", json("distance_policy", "close"), "FOLLOW_PLAYER", "heuristic-follow"));
        if (RecoveryTargeting.isRecoveryRequest(text)) return Optional.of(recoveryIntent(text, safeOriginal));

        if (has(text, "네더 포탈", "포탈 만들어", "portal")) return Optional.of(unsupported(safeOriginal, "dimension_portal", "build_nether_portal", "portal-runtime-missing"));
        if (has(text, "표지판", "sign")) return Optional.of(unsupported(safeOriginal, "redstone_utility", "sign_text", "utility-runtime-partial"));
        if (has(text, "주크박스", "음악 틀어", "노래", "jukebox", "play music")) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "jukebox", new JsonObject(), "PLAY_JUKEBOX", "heuristic-utility-jukebox"));
        if (has(text, "종 울려", "종 쳐", "ring bell", "bell")) return Optional.of(simpleFree(safeOriginal, "redstone_utility", "ring_bell", json("block_target", "bell"), "RING_BELL", "heuristic-utility-bell"));

        if (has(text, "녹여", "구워", "smelt", "cook") && !has(text, "횃불", "torch")) return Optional.of(simpleFree(safeOriginal, "crafting_processing", "smelt_or_cook", itemSlots(extractInventoryTarget(text)), "SMELT_ITEMS", "heuristic-smelt"));
        if (has(text, "만들어", "조합", "craft") && has(text, "횃불", "torch", "상자", "막대기", "사다리", "planks")) return Optional.of(simpleFree(safeOriginal, "crafting_processing", "craft_recipe", itemSlots(extractCraftRecipeTarget(text)), "CRAFT_RECIPE", "heuristic-craft"));

        if (has(text, "farmland 준비", "밭 준비", "경작지 준비", "prepare farmland")) return Optional.of(simpleFree(safeOriginal, "farming_crops", "prepare_farmland", cropSlots(text), "PREPARE_FARMLAND", "heuristic-farming"));
        if (has(text, "수확", "익은 밀", "harvest ripe")) return Optional.of(harvestIntent(text, safeOriginal));
        if (has(text, "씨앗 심어", "plant crop") || (text.contains("심어") && !text.contains("표지판"))) return Optional.of(simpleFree(safeOriginal, "farming_crops", "plant_crops", cropSlots(text), "PLANT_CROPS", "heuristic-farming"));

        if (has(text, "리드로 데리고 가", "리드", "leash")) return Optional.of(unsupported(safeOriginal, "animals_husbandry", "leash_and_move", "animal-runtime-missing"));
        if (has(text, "양 털", "shear sheep") || (text.contains("깎아") && text.contains("양"))) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "shear_sheep", new JsonObject(), "SHEAR_SHEEP", "heuristic-animal"));
        if (has(text, "우유", "milk cow")) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "milk_cow", new JsonObject(), "MILK_COW", "heuristic-animal"));
        if (has(text, "교배", "번식", "breed animals")) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "breed_animals", new JsonObject(), "BREED_ANIMALS", "heuristic-animal"));
        if (has(text, "먹이", "feed animal")) return Optional.of(simpleFree(safeOriginal, "animals_husbandry", "feed_animals", new JsonObject(), "FEED_ANIMALS", "heuristic-animal"));

        if (has(text, "잡아줘", "처리해", "없애", "해치워", "공격", "전투", "attack") && !has(text, "표지판", "집 지어")) return Optional.of(combatIntent(text, safeOriginal));
        if (has(text, "모아줘", "모아와", "gather wood", "자원 모아", "utility 모아")) return Optional.of(gatherIntent(text, safeOriginal));
        if (has(text, "나한테 줘", "건네", "give me") && has(text, "모은 거", "모아온", "횃불", "화살", "광물")) return Optional.of(simpleFree(safeOriginal, "gathering_resources", "bring_to_player", itemSlots(extractInventoryTarget(text)), "DELIVER_ITEMS_TO_PLAYER", "heuristic-deliver"));
        if ((has(text, "상자에 넣어", "배럴에 넣어", "store") && !text.contains("꺼내"))) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "store_items", inventorySlots(text), "STORE_ITEMS_IN_CONTAINER", "heuristic-store"));
        if (has(text, "좀 줘", "나 줘", "give me") && !has(text, "모은 거", "모아온")) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "give_item_to_player", itemSlots(extractInventoryTarget(text)), "DELIVER_ITEMS_TO_PLAYER", "heuristic-give"));
        if (has(text, "상자에서", "배럴에서", "꺼내", "retrieve") || (text.contains("가져와") && has(text, "상자", "배럴"))) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "retrieve_items", inventorySlots(text), "RETRIEVE_ITEMS_FROM_CONTAINER", "heuristic-retrieve"));
        if (has(text, "받아", "take this", "pick this up") && !has(text, "우유", "milk", "모은 거 나한테 줘")) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "take_item_from_player", itemSlots(extractInventoryTarget(text)), "TAKE_ITEMS_FROM_PLAYER", "heuristic-take"));
        if ((has(text, "검 들어", "착용", "equip") || (text.contains("들어") && text.contains("검"))) && !text.contains("만들어")) return Optional.of(equipIntent(text, safeOriginal));
        if (has(text, "인벤 정리", "정리해", "sort inventory")) return Optional.of(simpleFree(safeOriginal, "inventory_storage", "sort_inventory", json("scope", "carried"), "SORT_INVENTORY", "heuristic-sort"));
        if (has(text, "집 지어", "창고 만들", "build shelter")) return Optional.of(buildIntent(safeOriginal));
        if (has(text, "평평하게", "평탄", "flatten area")) return Optional.of(digIntent(DialogueIntentType.DIG, safeOriginal, "flatten_area", "flatten near player"));
        if (has(text, "땅파", "dig here") && !has(text, "감자", "씨앗")) return Optional.of(digIntent(DialogueIntentType.DIG, safeOriginal, "dig_here", "dig near player"));

        if (isExplicitMiningRequest(text)) return Optional.of(miningIntent(text, safeOriginal));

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
        slots.addProperty("entity_target", target.isBlank() ? "hostile" : target);
        slots.addProperty("entity_filter", target.isBlank() ? "hostile" : target);
        if (CombatTargeting.isNearbyOnlyRequest(text)) {
            slots.addProperty("nearby_only", true);
            slots.addProperty("target_scope", "nearby");
        }
        return supported(new DialogueIntent(DialogueIntentType.COMBAT, original, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, 0.84D, "heuristic-combat"), "protection_combat", "attack_target", slots, List.of("COMBAT_SUPPORT"));
    }

    private DialogueIntent gatherIntent(String text, String original) {
        String target = extractResourceTarget(text);
        if (target.isBlank()) target = "resource";
        JsonObject slots = json("resource_type", target);
        int amount = extractRequestedAmount(original);
        if (amount > 0) slots.addProperty("item_count", amount);
        return supported(new DialogueIntent(DialogueIntentType.GATHER, original, Optional.of(CompanionDirective.GATHER_RESOURCE), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(target), Optional.empty(), Optional.empty(), false, 0.84D, "heuristic-gather"), "gathering_resources", "gather_resource", slots, List.of("GATHER_RESOURCE"));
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
        return supported(new DialogueIntent(DialogueIntentType.BUILD, original, Optional.of(CompanionDirective.BUILD_STRUCTURE), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of("small_survival_house"), Optional.empty(), false, 0.82D, "heuristic-build"), "building_placing", "build_structure", json("structure_type", "small_survival_house"), List.of("BUILD_STRUCTURE"));
    }

    private DialogueIntent digIntent(DialogueIntentType type, String original, String subaction, String terrain) {
        return supported(new DialogueIntent(type, original, Optional.of(CompanionDirective.DIG_TERRAIN), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(terrain), false, 0.82D, "heuristic-dig"), "mining_digging", subaction, json("terrain_target", terrain), List.of("DIG_TERRAIN"));
    }

    private DialogueIntent miningIntent(String text, String original) {
        String terrainTask = resolveMiningTerrainTask(text);
        JsonObject slots = json("terrain_target", terrainTask);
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
        if (has(text, "횃불", "torch")) return "torch";
        if (has(text, "화살", "arrow")) return "arrow";
        if (has(text, "곡괭이", "pickaxe")) return "pickaxe";
        if (has(text, "검", "sword")) return "sword";
        if (has(text, "광물", "ore")) return "ore";
        if (has(text, "철", "iron")) return "iron";
        if (has(text, "나무", "wood")) return "wood";
        return "";
    }

    private String extractEquipmentTarget(String text) {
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
        if (has(text, "횃불", "torch")) return "torch";
        if (has(text, "상자", "chest")) return "chest";
        if (has(text, "막대기", "stick")) return "stick";
        if (has(text, "사다리", "ladder")) return "ladder";
        if (has(text, "planks", "목재 판자")) return "planks";
        return "";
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
        return has(
            text,
            "\uC800 \uBE14\uB85D",
            "\uADF8 \uBE14\uB85D",
            "\uC774 \uBE14\uB85D",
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

    private boolean has(String text, String... parts) {
        for (String part : parts) if (text.contains(part.toLowerCase(Locale.ROOT))) return true;
        return false;
    }
}
