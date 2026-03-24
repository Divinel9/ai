package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.voice.SpeechInput;
import dev.aicompanion.mod.voice.VoiceReplyRequest;
import dev.aicompanion.mod.voice.VoiceSkillEvolution;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;

public final class DialogueSkillEvolutionManager {
    public static final long EVOLUTION_UPDATE_INTERVAL_TICKS = 6000L;
    public static final long DECAY_INTERVAL_TICKS = 72000L;
    public static final double DECAY_RATE = 0.05D;

    private static final String NBT_PATTERN = "PatternSkill";
    private static final String NBT_OPTIMIZER = "ResponseOptimizer";
    private static final String NBT_HUMOR = "HumorTracker";
    private static final String NBT_PREFERENCE = "PreferenceTracker";
    private static final String NBT_VOICE = "VoiceEvolution";
    private static final String NBT_LAST_STATUS = "LastStatus";
    private static final String NBT_LAST_REPORT = "LastReport";
    private static final String NBT_LAST_TICK = "LastTick";

    private final DialoguePatternSkill patternSkill = new DialoguePatternSkill();
    private final SituationalResponseOptimizer responseOptimizer = new SituationalResponseOptimizer();
    private final HumorTracker humorTracker = new HumorTracker();
    private final PlayerPreferenceTracker preferenceTracker = new PlayerPreferenceTracker();
    private final VoiceSkillEvolution voiceSkillEvolution = new VoiceSkillEvolution();
    private String lastStatus = "dialogue.evolution:idle";
    private String lastReport = "dialogue.evolution:report:none";
    private long lastUpdateTick = Long.MIN_VALUE;

    public String optimizeReply(CompanionEntity companion, ServerPlayerEntity player, String message, DialogueIntent intent, String reply, long tick) {
        String situationKey = situationKey(companion, intent, tick);
        Set<String> tags = DialoguePatternSkill.buildTags(companion, intent == null ? "" : intent.intentFamily().orElse("general"), tick);
        String patternReply = this.patternSkill.matchBestResponse(situationKey, tags, tick);
        String candidate = patternReply.isBlank() ? this.responseOptimizer.chooseBestResponse(situationKey, reply) : patternReply;
        String adjusted = adaptToStyleAndPreference(companion, candidate.isBlank() ? reply : candidate, tick);
        this.lastStatus = "dialogue.evolution:optimize:situation=" + situationKey;
        return adjusted;
    }

    public void observeDialogueTurn(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String message,
        DialogueIntent intent,
        String reply,
        long tick
    ) {
        if (companion == null) {
            return;
        }
        String situationKey = situationKey(companion, intent, tick);
        Set<String> tags = DialoguePatternSkill.buildTags(companion, intent == null ? "" : intent.intentFamily().orElse("general"), tick);
        boolean positive = inferPositiveReaction(message, intent);
        this.patternSkill.recordPattern(companion, situationKey, tags, reply, positive, tick);
        this.responseOptimizer.recordOutcome(situationKey, reply, positive, tick);
        this.preferenceTracker.observeMessage(message, tick);
        String humorType = this.humorTracker.detectHumorType(message, reply);
        if (!humorType.isBlank()) {
            this.humorTracker.recordReaction(humorType, positive, tick);
        }
        if (intent != null) {
            this.voiceSkillEvolution.observeCommandPattern(message, intent);
        }
        this.lastStatus = "dialogue.evolution:observe:situation=" + situationKey + ":positive=" + positive;
    }

    public void observeVoiceTranscript(SpeechInput input, DialogueIntent intent) {
        this.voiceSkillEvolution.observeTranscript(input);
        if (input != null) {
            this.voiceSkillEvolution.observeCommandPattern(input.transcript(), intent);
        }
    }

    public VoiceReplyRequest optimizeVoiceRequest(VoiceReplyRequest request) {
        return this.voiceSkillEvolution.optimizeTts(request);
    }

    public void recordVoiceOutcome(dev.aicompanion.mod.ai.emotion.EmotionState emotion, boolean positive) {
        this.voiceSkillEvolution.recordTtsOutcome(emotion, positive);
    }

    public void tick(CompanionEntity companion, long tick) {
        if (companion == null) {
            return;
        }
        if (this.lastUpdateTick != Long.MIN_VALUE && tick - this.lastUpdateTick < EVOLUTION_UPDATE_INTERVAL_TICKS) {
            return;
        }
        this.lastUpdateTick = tick;
        this.patternSkill.decayUnused(tick, DECAY_INTERVAL_TICKS, DECAY_RATE);
        applySocialStyleBias(companion.getBehaviorSettings().getSocialStyle());
        this.lastReport = buildEvolutionReport(companion);
        this.lastStatus = "dialogue.evolution:tick:patterns=" + this.patternSkill.learnedPatternCount()
            + ":optimized=" + this.responseOptimizer.optimizedResponseCount();
    }

    public String buildEvolutionReport(CompanionEntity companion) {
        String fallback = "dialogue:evolution:patterns=" + this.patternSkill.learnedPatternCount()
            + ":optimized=" + this.responseOptimizer.optimizedResponseCount()
            + ":humor=" + formatDouble(this.humorTracker.averageSuccessRate())
            + ":preference=" + this.preferenceTracker.responseMode()
            + ":topic=" + this.preferenceTracker.preferredTopic()
            + ":voice=" + this.voiceSkillEvolution.snapshot().getOrDefault("voice_evolution_status", "voice.evolution:idle");
        if (companion != null) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(fallback);
        }
        return ResponseTemplateLoader.get("dialogue_evolution_report", fallback);
    }

    public String lastReport() {
        return this.lastReport;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public VoiceSkillEvolution voiceSkillEvolution() {
        return this.voiceSkillEvolution;
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("dialogue_evolution_status", this.lastStatus);
        snapshot.put("dialogue_evolution_report", this.lastReport);
        snapshot.put("dialogue_evolution_patterns", String.valueOf(this.patternSkill.learnedPatternCount()));
        snapshot.put("dialogue_evolution_optimized", String.valueOf(this.responseOptimizer.optimizedResponseCount()));
        snapshot.put("dialogue_evolution_humor", formatDouble(this.humorTracker.averageSuccessRate()));
        snapshot.put("dialogue_evolution_preference", this.preferenceTracker.responseMode());
        snapshot.put("dialogue_evolution_topic", this.preferenceTracker.preferredTopic());
        snapshot.putAll(this.voiceSkillEvolution.snapshot());
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound patternNbt = new NbtCompound();
        this.patternSkill.writeNbt(patternNbt);
        nbt.put(NBT_PATTERN, patternNbt);
        NbtCompound optimizerNbt = new NbtCompound();
        this.responseOptimizer.writeNbt(optimizerNbt);
        nbt.put(NBT_OPTIMIZER, optimizerNbt);
        NbtCompound humorNbt = new NbtCompound();
        this.humorTracker.writeNbt(humorNbt);
        nbt.put(NBT_HUMOR, humorNbt);
        NbtCompound preferenceNbt = new NbtCompound();
        this.preferenceTracker.writeNbt(preferenceNbt);
        nbt.put(NBT_PREFERENCE, preferenceNbt);
        NbtCompound voiceNbt = new NbtCompound();
        this.voiceSkillEvolution.writeNbt(voiceNbt);
        nbt.put(NBT_VOICE, voiceNbt);
        nbt.putString(NBT_LAST_STATUS, this.lastStatus);
        nbt.putString(NBT_LAST_REPORT, this.lastReport);
        nbt.putLong(NBT_LAST_TICK, this.lastUpdateTick);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_PATTERN)) {
            this.patternSkill.readNbt(nbt.getCompound(NBT_PATTERN));
        }
        if (nbt.contains(NBT_OPTIMIZER)) {
            this.responseOptimizer.readNbt(nbt.getCompound(NBT_OPTIMIZER));
        }
        if (nbt.contains(NBT_HUMOR)) {
            this.humorTracker.readNbt(nbt.getCompound(NBT_HUMOR));
        }
        if (nbt.contains(NBT_PREFERENCE)) {
            this.preferenceTracker.readNbt(nbt.getCompound(NBT_PREFERENCE));
        }
        if (nbt.contains(NBT_VOICE)) {
            this.voiceSkillEvolution.readNbt(nbt.getCompound(NBT_VOICE));
        }
        this.lastStatus = nbt.contains(NBT_LAST_STATUS) ? normalize(nbt.getString(NBT_LAST_STATUS)) : "dialogue.evolution:idle";
        this.lastReport = nbt.contains(NBT_LAST_REPORT) ? nbt.getString(NBT_LAST_REPORT) : "dialogue.evolution:report:none";
        this.lastUpdateTick = nbt.contains(NBT_LAST_TICK) ? nbt.getLong(NBT_LAST_TICK) : Long.MIN_VALUE;
    }

    private void applySocialStyleBias(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        if (resolved == SocialStyle.PLAYFUL && this.humorTracker.averageSuccessRate() < 0.55D) {
            this.lastStatus = "dialogue.evolution:style=playful:humor_training";
            return;
        }
        if (resolved == SocialStyle.QUIET && !"concise".equals(this.preferenceTracker.responseMode())) {
            this.lastStatus = "dialogue.evolution:style=quiet:concise_focus";
            return;
        }
        if (resolved == SocialStyle.ADAPTIVE) {
            this.lastStatus = "dialogue.evolution:style=adaptive:player_pref";
        }
    }

    private String adaptToStyleAndPreference(CompanionEntity companion, String reply, long tick) {
        String candidate = reply == null ? "" : reply.trim();
        if (candidate.isBlank()) {
            return candidate;
        }
        String mode = this.preferenceTracker.responseMode();
        SocialStyle style = companion == null ? SocialStyle.ADAPTIVE : companion.getBehaviorSettings().getSocialStyle();
        if (style == SocialStyle.QUIET || "concise".equals(mode)) {
            int cut = candidate.indexOf('.');
            if (cut > 0) {
                return candidate.substring(0, cut + 1).trim();
            }
            return candidate;
        }
        if (style == SocialStyle.PLAYFUL) {
            String humorType = this.humorTracker.topHumorTypes().stream().findFirst().orElse("");
            if (!humorType.isBlank() && this.humorTracker.shouldReuse(humorType, tick)) {
                return candidate + " " + "dialogue:humor:" + humorType;
            }
        }
        if (style == SocialStyle.ADAPTIVE && this.preferenceTracker.preferredTopic().equals("combat") && !candidate.contains("combat")) {
            return candidate + " " + "dialogue:preference:combat";
        }
        return candidate;
    }

    private static boolean inferPositiveReaction(String message, DialogueIntent intent) {
        String normalized = normalize(message);
        if (normalized.isBlank()) {
            return false;
        }
        if (dev.aicompanion.mod.dialogue.RegistryLexicon.matchesPraiseKeyword(normalized)) {
            return true;
        }
        if (dev.aicompanion.mod.dialogue.RegistryLexicon.matchesCriticismKeyword(normalized)) {
            return false;
        }
        return intent != null && !intent.clarificationRequired() && intent.unsupportedReason().isEmpty();
    }

    private static String situationKey(CompanionEntity companion, DialogueIntent intent, long tick) {
        String family = intent == null ? "general" : intent.intentFamily().orElse(intent.type().name().toLowerCase(Locale.ROOT));
        String emotion = companion == null ? "calm" : companion.getEmotionController().getCurrent().name().toLowerCase(Locale.ROOT);
        String relation = companion == null ? "stranger" : companion.getRelationshipState().relationshipLevel();
        long hour = (Math.max(0L, tick) / 1000L) % 24L;
        return family + "|emotion=" + emotion + "|relation=" + relation + "|hour=" + hour;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
