package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.network.ServerPlayerEntity;

public record VoiceReplyRequest(
    CompanionEntity companion,
    ServerPlayerEntity player,
    String text,
    String locale,
    boolean lowLatencyPreferred,
    VoiceEmotionTone emotionTone,
    EmotionState emotionState
) {
    private static final String SEGMENT_DELIMITER_REGEX = "\\|";
    private static final String SEGMENT_DELIMITER = ",";
    private static final String DIALOGUE_PREFIX = "dialogue:";
    private static final String PLAYER_CONTEXT_PREFIX = "dialogue:player_context:";
    private static final String VOICE_PREFIX = "voice:";
    private static final String VOICE_SPEED_PREFIX = "voice:speed=";
    private static final String VOICE_PITCH_PREFIX = "voice:pitch=";
    private static final String VOICE_VOLUME_PREFIX = "voice:volume=";
    private static final String VOICE_HINT_PREFIX = "voice:hint=";
    private static final String VOICE_INSTRUCTION_PREFIX = "voice:instruction=";
    private static final String VOICE_PAUSE_PREFIX = "voice:pause_ms=";
    private static final String TONE_PREFIX = "tone:";
    private static final String EMOTION_PREFIX = "emotion:";
    private static final String NLU_PREFIX = "nlu:";
    private static final String RELATIONSHIP_PREFIX = "relationship:";
    private static final String PERSONALITY_TONE_PREFIX = "personality:tone:";
    private static final String DEFAULT_SPOKEN_FALLBACK = ResponseTemplateLoader.getFirst("ack.new_command", "알겠어.");
    private static final String RELATIONSHIP_FORMAL_REPLY = "곁에서 차분하게 도울게.";
    private static final String RELATIONSHIP_FRIENDLY_REPLY = "내가 바로 옆에서 같이 할게.";
    private static final String RELATIONSHIP_WARM_REPLY = "걱정하지 마. 내가 계속 붙어 있을게.";
    private static final String RELATIONSHIP_SECRET_REPLY = "이번에도 내가 끝까지 같이 갈게.";
    private static final String COMBAT_ENGAGE_REPLY = "적을 확인했어. 바로 붙을게.";
    private static final String COMBAT_VICTORY_REPLY = "정리했어. 주변도 계속 볼게.";
    private static final String COMBAT_RETREAT_REPLY = "지금은 위험해. 바로 거리 벌릴게.";
    private static final String COMBAT_WARNING_REPLY = "지금 전투가 길어지고 있어. 조심해서 움직일게.";
    private static final String DISCOVERY_REPLY = "새로운 걸 찾았어. 바로 확인해 볼게.";
    private static final String ALERT_REPLY = "지금 위험 신호가 보여. 바로 대응할게.";
    private static final String STATUS_REPLY = "지금 상태를 정리해서 보고할게.";
    private static final String OBSERVE_REPLY = "주변을 계속 살피고 있어.";
    private static final String SUGGEST_REPLY = "지금은 다른 방법도 괜찮아 보여.";
    private static final String WEATHER_REPLY = "주변 날씨가 바뀌고 있어. 대비할게.";
    private static final String CARE_REPLY = "지금은 조심하는 게 좋아.";
    private static final String PRAISE_REPLY = "좋아. 지금처럼 계속 해볼게.";
    private static final String CRITICISM_REPLY = "바로 조정해서 더 낫게 움직일게.";
    private static final String TASK_COMPLETE_REPLY = "지금 맡은 일은 잘 마무리했어.";
    private static final String STANDBY_REPLY = "지금은 대기하면서 주변을 보고 있어.";
    private static final String VOICE_COMBAT_SHIELD_BLOCK_KEY = "voice.combat.shield.block";
    private static final String VOICE_COMBAT_SHIELD_DISABLED_KEY = "voice.combat.shield.disabled";
    private static final String VOICE_COMBAT_SHIELD_RAISED_KEY = "voice.combat.shield.raised";
    private static final String VOICE_COMBAT_COOLDOWN_KEY = "voice.combat.cooldown";
    private static final String VOICE_COMBAT_RETREAT_KEY = "voice.combat.retreat";
    private static final String VOICE_COMBAT_ENGAGE_KEY = "voice.combat.engage";
    private static final String VOICE_COMBAT_VICTORY_KEY = "voice.combat.victory";
    private static final String VOICE_COMBAT_SEARCH_KEY = "voice.combat.search";
    private static final String VOICE_COMBAT_PURSUIT_KEY = "voice.combat.pursuit";
    private static final String VOICE_COMBAT_ABORT_KEY = "voice.combat.abort";
    private static final String VOICE_COMBAT_HELP_REQUEST_KEY = "voice.combat.help_request";
    private static final String VOICE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT_KEY = "voice.combat.owner_out_of_sight_support";
    private static final String VOICE_COMBAT_CREEPER_RETREAT_KEY = "voice.combat.creeper.retreat";
    private static final String VOICE_COMBAT_CREEPER_REPOSITION_KEY = "voice.combat.creeper.reposition";
    private static final String VOICE_COMBAT_CREEPER_RANGED_READY_KEY = "voice.combat.creeper.ranged_ready";
    private static final String VOICE_FOLLOW_RECOVERY_REROUTE_KEY = "voice.follow_recovery.reroute";
    private static final String VOICE_FOLLOW_RECOVERY_BREAK_OBSTACLE_KEY = "voice.follow_recovery.break_obstacle";
    private static final String VOICE_COMMAND_ACKNOWLEDGE_KEY = "voice.command_acknowledge";
    private static final String VOICE_COMBAT_SOUND_GENERIC_KEY = "voice.combat.sound.generic";
    private static final String VOICE_COMBAT_SOUND_FOOTSTEP_KEY = "voice.combat.sound.footstep";
    private static final String VOICE_COMBAT_SOUND_DANGER_KEY = "voice.combat.sound.danger";
    private static final String VOICE_COMBAT_LOST_TARGET_SEARCH_KEY = "voice.combat.lost_target.search";
    private static final String VOICE_COMBAT_LOST_TARGET_GONE_KEY = "voice.combat.lost_target.gone";
    private static final String VOICE_MOVEMENT_WAITING_KEY = "voice.movement.waiting";
    private static final String VOICE_MOVEMENT_ARRIVED_KEY = "voice.movement.arrived";
    private static final String VOICE_MOVEMENT_SEARCHING_OWNER_KEY = "voice.movement.searching_owner";
    private static final String VOICE_MOVEMENT_PATH_BLOCKED_KEY = "voice.movement.path_blocked";
    private static final String VOICE_MOVEMENT_HOME_NOT_SET_KEY = "voice.movement.home_not_set";
    private static final String VOICE_MOVEMENT_RETURN_UNKNOWN_KEY = "voice.movement.return_unknown";
    private static final String VOICE_MOVEMENT_DEICTIC_FAILED_KEY = "voice.movement.deictic_failed";
    private static final Map<String, String> EXACT_DIALOGUE_SPOKEN = Map.ofEntries(
        Map.entry("dialogue:greet:morning", "좋은 아침이야. 오늘도 바로 도울게."),
        Map.entry("dialogue:greet:evening", "이제 슬슬 어두워진다. 옆에서 같이 있을게."),
        Map.entry("dialogue:greet:post_combat", "방금 전투는 넘겼어. 계속 경계할게."),
        Map.entry("dialogue:greet:long_absence", "오랜만이야. 다시 같이 움직이자."),
        Map.entry("dialogue:status:standby", STANDBY_REPLY),
        Map.entry("dialogue:idle:observe", OBSERVE_REPLY),
        Map.entry("dialogue:observe:sunset", "곧 해가 져. 밤 준비를 해두는 게 좋아."),
        Map.entry("dialogue:weather:thunder_start", "천둥이 쳐. 피할 곳을 찾는 게 좋겠어."),
        Map.entry("dialogue:weather:rain_start", "비가 오기 시작했어. 주변을 더 조심해서 볼게."),
        Map.entry("dialogue:weather:clear", "날씨가 개었어. 다시 움직이기 좋아졌어."),
        Map.entry("dialogue:action:seek_shelter:rain", "비를 피할 수 있는 곳으로 움직일게."),
        Map.entry("dialogue:suggest:sleep", "이제는 쉬거나 잠잘 준비를 하는 게 좋아."),
        Map.entry("dialogue:care:low_health", "지금 많이 다쳤어. 바로 회복부터 챙기자."),
        Map.entry("dialogue:care:relief", "이제 좀 나아 보여서 다행이야."),
        Map.entry("dialogue:care:warning", CARE_REPLY),
        Map.entry("dialogue:player:health_recovered", "체력이 돌아온 것 같아. 다시 움직일 수 있겠어."),
        Map.entry("dialogue:player:far_away:worried", "너무 멀어졌어. 바로 따라갈게."),
        Map.entry("dialogue:player:returned:happy", "다시 보여서 다행이야. 곁에 붙을게."),
        Map.entry("dialogue:night_safety:follow_owner", "밤이라 네 옆을 지키면서 따라갈게."),
        Map.entry("dialogue:night_safety:hold_near_owner", "밤이라 멀리 안 가고 근처를 지킬게."),
        Map.entry("dialogue:combat:callout:engage", COMBAT_ENGAGE_REPLY),
        Map.entry("dialogue:combat:callout:victory", COMBAT_VICTORY_REPLY),
        Map.entry("dialogue:combat:evasion:zigzag", "상대 공격을 피하면서 지그재그로 붙을게."),
        Map.entry("dialogue:combat:terrain:high_ground", "높은 지형을 잡고 유리하게 싸울게."),
        Map.entry("dialogue:combat:strategy:flank", "옆으로 돌아서 틈을 만들게."),
        Map.entry("dialogue:suggest:crops_ready", "익은 작물이 보여. 바로 수확할 수 있어."),
        Map.entry("dialogue:suggest:safe_night", "지금 밤을 버틸 만한 자리는 확보됐어."),
        Map.entry("dialogue:suggest:container_nearby", "근처에 상자를 둘 만한 자리가 보여."),
        Map.entry("dialogue:guard:returning", "지정한 경계 위치로 다시 돌아가고 있어."),
        Map.entry("dialogue:guard:holding", "지금은 이 자리 지키고 있어."),
        Map.entry("dialogue:patrol:returning", "순찰 경로로 다시 복귀하고 있어."),
        Map.entry("dialogue:patrol:holding", "순찰 지점에서 잠깐 멈춰서 보고 있어."),
        Map.entry("dialogue:patrol:moving", "순찰 경로를 따라 계속 움직이고 있어."),
        Map.entry("dialogue:lead:regroup", "잠깐 정비하고 다시 합류할게."),
        Map.entry("dialogue:survival_recover:fallback_owner", "안전하게 네 쪽으로 다시 붙을게."),
        Map.entry("dialogue:first_contact:intro", "이제부터 내가 곁에서 같이 움직일게."),
        Map.entry("dialogue:praise_response:v1", PRAISE_REPLY),
        Map.entry("dialogue:praise_response:v2", PRAISE_REPLY),
        Map.entry("dialogue:praise_response:v3", PRAISE_REPLY),
        Map.entry("dialogue:praise_response:v4", PRAISE_REPLY),
        Map.entry("dialogue:praise_response:v5", PRAISE_REPLY),
        Map.entry("dialogue:criticism_response:v1", CRITICISM_REPLY),
        Map.entry("dialogue:criticism_response:v2", CRITICISM_REPLY),
        Map.entry("dialogue:criticism_response:v3", CRITICISM_REPLY),
        Map.entry("dialogue:criticism_response:v4", CRITICISM_REPLY),
        Map.entry("dialogue:criticism_response:v5", CRITICISM_REPLY),
        Map.entry("dialogue:relationship:formal:v1", RELATIONSHIP_FORMAL_REPLY),
        Map.entry("dialogue:relationship:formal:v2", RELATIONSHIP_FORMAL_REPLY),
        Map.entry("dialogue:relationship:formal:v3", RELATIONSHIP_FORMAL_REPLY),
        Map.entry("dialogue:relationship:friendly:v1", RELATIONSHIP_FRIENDLY_REPLY),
        Map.entry("dialogue:relationship:friendly:v2", RELATIONSHIP_FRIENDLY_REPLY),
        Map.entry("dialogue:relationship:friendly:v3", RELATIONSHIP_FRIENDLY_REPLY),
        Map.entry("dialogue:relationship:warm:v1", RELATIONSHIP_WARM_REPLY),
        Map.entry("dialogue:relationship:warm:v2", RELATIONSHIP_WARM_REPLY),
        Map.entry("dialogue:relationship:warm:v3", RELATIONSHIP_WARM_REPLY),
        Map.entry("dialogue:relationship:secret:v1", RELATIONSHIP_SECRET_REPLY),
        Map.entry("dialogue:relationship:secret:v2", RELATIONSHIP_SECRET_REPLY),
        Map.entry("dialogue:relationship:secret:v3", RELATIONSHIP_SECRET_REPLY),
        Map.entry("dialogue:relationship:trust_up", "점점 더 호흡이 잘 맞아가고 있어."),
        Map.entry("dialogue:relationship:trust_down", "방금은 조금 엇갈렸어. 바로 맞춰볼게."),
        Map.entry("dialogue:relationship:steady", "지금처럼 안정적으로 같이 움직일게.")
    );

    public VoiceReplyRequest(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String text,
        String locale,
        boolean lowLatencyPreferred
    ) {
        this(companion, player, text, locale, lowLatencyPreferred, VoiceEmotionTone.CALM, EmotionState.CALM);
    }

    public VoiceReplyRequest(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String text,
        String locale,
        boolean lowLatencyPreferred,
        VoiceEmotionTone emotionTone
    ) {
        this(companion, player, text, locale, lowLatencyPreferred, emotionTone, EmotionState.CALM);
    }

    @Override
    public VoiceEmotionTone emotionTone() {
        return this.emotionTone == null ? VoiceEmotionTone.CALM : this.emotionTone;
    }

    @Override
    public EmotionState emotionState() {
        return this.emotionState == null ? EmotionState.CALM : this.emotionState;
    }

    public boolean isEmotional() {
        EmotionState state = emotionState();
        return state != EmotionState.CALM && state != EmotionState.BORED;
    }

    public double suggestedSpeed() {
        return readVoiceDouble(VOICE_SPEED_PREFIX).orElseGet(() -> VoiceEmotionToneMapper.mapSpeed(emotionState()));
    }

    public String suggestedVoice() {
        return readVoiceString(VOICE_HINT_PREFIX).orElseGet(() -> VoiceEmotionToneMapper.mapVoiceHint(emotionState()));
    }

    public double suggestedPitch() {
        return readVoiceDouble(VOICE_PITCH_PREFIX).orElseGet(() -> VoiceEmotionToneMapper.mapPitch(emotionState()));
    }

    public double suggestedVolume() {
        return readVoiceDouble(VOICE_VOLUME_PREFIX).orElseGet(() -> VoiceEmotionToneMapper.mapVolume(emotionState()));
    }

    public int suggestedPauseMillis() {
        return (int) Math.round(readVoiceDouble(VOICE_PAUSE_PREFIX).orElse((double) VoiceEmotionToneMapper.mapPauseDuration(emotionState())));
    }

    public String suggestedInstruction() {
        return readVoiceString(VOICE_INSTRUCTION_PREFIX).orElseGet(() -> VoiceEmotionToneMapper.buildTtsInstruction(emotionState(), isEmotional() ? 1.0D : 0.3D));
    }

    public String contextTag() {
        if (this.text == null || this.text.isBlank()) {
            return "";
        }
        return Arrays.stream(this.text.split(SEGMENT_DELIMITER_REGEX))
            .map(String::trim)
            .filter(segment -> segment.startsWith(PLAYER_CONTEXT_PREFIX) || segment.startsWith(VOICE_PREFIX))
            .reduce((left, right) -> left + SEGMENT_DELIMITER + right)
            .orElse("");
    }

    public String spokenText() {
        if (this.text == null || this.text.isBlank()) {
            return "";
        }
        Set<String> spokenSegments = new LinkedHashSet<>();
        for (String rawSegment : this.text.split(SEGMENT_DELIMITER_REGEX)) {
            String segment = rawSegment == null ? "" : rawSegment.trim();
            if (segment.isBlank() || isContextSegment(segment)) {
                continue;
            }
            String rendered = segment.startsWith(DIALOGUE_PREFIX)
                ? renderDialogueSegment(segment)
                : segment;
            if (!rendered.isBlank()) {
                spokenSegments.add(rendered);
            }
        }
        if (!spokenSegments.isEmpty()) {
            return String.join(" ", spokenSegments);
        }
        return DEFAULT_SPOKEN_FALLBACK;
    }

    private static boolean isContextSegment(String segment) {
        if (segment == null || segment.isBlank()) {
            return false;
        }
        return segment.startsWith(PLAYER_CONTEXT_PREFIX)
            || segment.startsWith(VOICE_PREFIX)
            || segment.startsWith(TONE_PREFIX)
            || segment.startsWith(EMOTION_PREFIX)
            || segment.startsWith(NLU_PREFIX)
            || segment.startsWith(RELATIONSHIP_PREFIX)
            || segment.startsWith(PERSONALITY_TONE_PREFIX);
    }

    private String renderDialogueSegment(String segment) {
        String exact = EXACT_DIALOGUE_SPOKEN.get(segment);
        if (exact != null) {
            return exact;
        }
        if (segment.startsWith("dialogue:combat:callout:low_health")) {
            return COMBAT_RETREAT_REPLY;
        }
        if (segment.startsWith("dialogue:combat:callout:half_health")) {
            return COMBAT_WARNING_REPLY;
        }
        String templateReply = renderDialogueTemplate(segment);
        if (!templateReply.isBlank()) {
            return templateReply;
        }
        if (segment.startsWith("dialogue:combat:")) {
            return COMBAT_ENGAGE_REPLY;
        }
        if (segment.startsWith("dialogue:discover:")
            || segment.startsWith("dialogue:discovery:")
            || segment.startsWith("dialogue:rare_discovery:")
            || segment.startsWith("dialogue:explore:found:")
            || segment.startsWith("dialogue:explore:structure_found")) {
            return DISCOVERY_REPLY;
        }
        if (segment.startsWith("dialogue:alert:")
            || segment.startsWith("dialogue:danger:")
            || segment.startsWith("dialogue:player_health_critical")
            || segment.startsWith("dialogue:player_health_low")) {
            return ALERT_REPLY;
        }
        if (segment.startsWith("dialogue:weather:")
            || segment.startsWith("dialogue:night:")) {
            return WEATHER_REPLY;
        }
        if (segment.startsWith("dialogue:care:")) {
            return CARE_REPLY;
        }
        if (segment.startsWith("dialogue:praise")
            || segment.startsWith("dialogue:sentiment:praise")) {
            return PRAISE_REPLY;
        }
        if (segment.startsWith("dialogue:criticism")
            || segment.startsWith("dialogue:sentiment:criticism")) {
            return CRITICISM_REPLY;
        }
        if (segment.startsWith("dialogue:task_complete:")
            || segment.startsWith("dialogue:success:")) {
            return TASK_COMPLETE_REPLY;
        }
        if (segment.startsWith("dialogue:failure:")
            || segment.startsWith("dialogue:suggest:")
            || segment.startsWith("dialogue:suggest_alternative:")) {
            return SUGGEST_REPLY;
        }
        if (segment.startsWith("dialogue:observe:")
            || segment.startsWith("dialogue:idle:")
            || segment.startsWith("dialogue:status:")) {
            return OBSERVE_REPLY;
        }
        if (segment.startsWith("dialogue:relationship:")) {
            return RELATIONSHIP_FRIENDLY_REPLY;
        }
        if (segment.startsWith("dialogue:greet:")) {
            return "곁에서 바로 도울 준비가 됐어.";
        }
        return renderDialogueFallback(segment);
    }

    private String renderDialogueTemplate(String segment) {
        if (segment == null || segment.isBlank()) {
            return "";
        }
        if ("dialogue:combat:shield:block".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SHIELD_BLOCK_KEY, COMBAT_WARNING_REPLY);
        }
        if ("dialogue:combat:shield:disabled".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SHIELD_DISABLED_KEY, ALERT_REPLY);
        }
        if ("dialogue:combat:shield:raised".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SHIELD_RAISED_KEY, COMBAT_WARNING_REPLY);
        }
        if ("dialogue:combat:callout:engage".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_ENGAGE_KEY, COMBAT_ENGAGE_REPLY);
        }
        if ("dialogue:combat:callout:victory".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_VICTORY_KEY, COMBAT_VICTORY_REPLY);
        }
        if ("dialogue:combat:search".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SEARCH_KEY, ALERT_REPLY);
        }
        if ("dialogue:combat:pursuit".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_PURSUIT_KEY, COMBAT_ENGAGE_REPLY);
        }
        if ("dialogue:combat:abort".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_ABORT_KEY, COMBAT_RETREAT_REPLY);
        }
        if ("dialogue:combat:retreat".equals(segment)) {
            return ResponseTemplateLoader.getWithRelation(VOICE_COMBAT_RETREAT_KEY, COMBAT_RETREAT_REPLY, relationTrust());
        }
        if ("dialogue:combat:help_request".equals(segment)) {
            return ResponseTemplateLoader.getWithRelation(VOICE_COMBAT_HELP_REQUEST_KEY, ALERT_REPLY, relationTrust());
        }
        if ("dialogue:combat:owner_out_of_sight_support".equals(segment)) {
            return ResponseTemplateLoader.getWithRelation(
                VOICE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT_KEY,
                ALERT_REPLY,
                relationTrust()
            );
        }
        if ("dialogue:command:acknowledge".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMMAND_ACKNOWLEDGE_KEY, DEFAULT_SPOKEN_FALLBACK);
        }
        if (segment.startsWith("dialogue:combat:sound:generic")) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SOUND_GENERIC_KEY, ALERT_REPLY);
        }
        if (segment.startsWith("dialogue:combat:sound:footstep")) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SOUND_FOOTSTEP_KEY, ALERT_REPLY);
        }
        if (segment.startsWith("dialogue:combat:sound:danger")) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_SOUND_DANGER_KEY, ALERT_REPLY);
        }
        if ("dialogue:combat:lost_target:search".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_LOST_TARGET_SEARCH_KEY, ALERT_REPLY);
        }
        if ("dialogue:combat:lost_target:gone".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_LOST_TARGET_GONE_KEY, ALERT_REPLY);
        }
        if (segment.startsWith("dialogue:combat:cooldown:progress=")) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_COOLDOWN_KEY, COMBAT_WARNING_REPLY);
        }
        if (segment.startsWith("dialogue:combat:creeper:retreat")) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_CREEPER_RETREAT_KEY, ALERT_REPLY);
        }
        if ("dialogue:combat:creeper:reposition".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_CREEPER_REPOSITION_KEY, ALERT_REPLY);
        }
        if ("dialogue:combat:creeper:ranged_ready".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_COMBAT_CREEPER_RANGED_READY_KEY, COMBAT_ENGAGE_REPLY);
        }
        if ("dialogue:movement:waiting".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_WAITING_KEY, STANDBY_REPLY);
        }
        if ("dialogue:movement:arrived".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_ARRIVED_KEY, DEFAULT_SPOKEN_FALLBACK);
        }
        if ("dialogue:movement:searching_owner".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_SEARCHING_OWNER_KEY, OBSERVE_REPLY);
        }
        if ("dialogue:movement:path_blocked".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_PATH_BLOCKED_KEY, ALERT_REPLY);
        }
        if ("dialogue:movement:home_not_set".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_HOME_NOT_SET_KEY, OBSERVE_REPLY);
        }
        if ("dialogue:movement:return_unknown".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_RETURN_UNKNOWN_KEY, OBSERVE_REPLY);
        }
        if ("dialogue:movement:deictic_failed".equals(segment)) {
            return ResponseTemplateLoader.get(VOICE_MOVEMENT_DEICTIC_FAILED_KEY, OBSERVE_REPLY);
        }
        if (segment.startsWith("dialogue:follow_recovery:teleport")) {
            return ResponseTemplateLoader.get(VOICE_FOLLOW_RECOVERY_REROUTE_KEY, OBSERVE_REPLY);
        }
        if (segment.startsWith("dialogue:follow_recovery:reroute")) {
            return ResponseTemplateLoader.get(VOICE_FOLLOW_RECOVERY_REROUTE_KEY, OBSERVE_REPLY);
        }
        if (segment.startsWith("dialogue:follow_recovery:break_obstacle")) {
            return ResponseTemplateLoader.get(VOICE_FOLLOW_RECOVERY_BREAK_OBSTACLE_KEY, OBSERVE_REPLY);
        }
        return "";
    }

    private int relationTrust() {
        if (this.companion == null || this.companion.getRelationshipState() == null) {
            return 0;
        }
        return this.companion.getRelationshipState().trust();
    }

    private Optional<Double> readVoiceDouble(String prefix) {
        return readVoiceString(prefix).flatMap(value -> {
            try {
                return Optional.of(Double.parseDouble(value));
            } catch (NumberFormatException ignored) {
                return Optional.empty();
            }
        });
    }

    private Optional<String> readVoiceString(String prefix) {
        if (this.text == null || this.text.isBlank() || prefix == null || prefix.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(this.text.split(SEGMENT_DELIMITER_REGEX))
            .map(String::trim)
            .filter(segment -> segment.startsWith(prefix))
            .map(segment -> segment.substring(prefix.length()))
            .filter(value -> !value.isBlank())
            .findFirst();
    }

    private static String renderDialogueFallback(String segment) {
        if (segment == null || segment.isBlank()) {
            return "";
        }
        String normalized = segment.toLowerCase(Locale.ROOT);
        if (normalized.startsWith(DIALOGUE_PREFIX + "answer:")
            || normalized.startsWith(DIALOGUE_PREFIX + "quantity:")
            || normalized.startsWith(DIALOGUE_PREFIX + "distance_report:")
            || normalized.startsWith(DIALOGUE_PREFIX + "health_report:")
            || normalized.startsWith(DIALOGUE_PREFIX + "progress_report:")) {
            return STATUS_REPLY;
        }
        if (normalized.startsWith(DIALOGUE_PREFIX + "explore:")
            || normalized.startsWith(DIALOGUE_PREFIX + "lead:")) {
            return "주변을 더 확인하면서 길을 잡고 있어.";
        }
        return DEFAULT_SPOKEN_FALLBACK;
    }
}
