package dev.aicompanion.mod.task.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import dev.aicompanion.mod.task.skill.SkillValidator;
import dev.aicompanion.mod.task.skill.TfIdfSkillEmbedding;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ObservationToSkillConverter {
    public static final long SEQUENCE_GAP_MS = 5000L;
    public static final int MAX_SEQUENCE_LENGTH = 50;
    public static final int MIN_REPEAT_COUNT = 3;
    public static final double MIN_OBSERVATION_QUALITY = 0.4D;
    public static final double OBSERVE_DISTANCE = 5.0D;
    public static final long MIN_OBSERVE_DURATION_MS = 10000L;
    public static final int MAX_CAPTURE_SIZE = 32;
    public static final int MAX_OBSERVATION_HISTORY = 200;
    public static final long TICK_INTERVAL = 20L;
    private static final int MAX_EVENTS = 120;
    private static final int MAX_GENERATED_SKILLS = 64;
    private static final String OBSERVED_TAG = "observed";
    private static final Set<String> REDSTONE_PATH_HINTS = Set.of("redstone_wire", "repeater", "comparator", "observer", "redstone_torch", "lever", "piston");
    private static final Set<String> FARM_PATH_HINTS = Set.of("wheat_seeds", "beetroot_seeds", "carrot", "potato", "farmland", "wheat", "pumpkin_seeds", "melon_seeds", "water_bucket", "hoe");

    public enum PatternType {
        NONE,
        BUILDING,
        MINING,
        COMBAT,
        FARMING,
        REDSTONE
    }

    public enum ObservationEvent {
        PATTERN_DETECTED,
        SKILL_GENERATED,
        SKILL_MERGED,
        OBSERVATION_DISCARDED
    }

    public record ObservationRecord(
        PatternType pattern,
        List<PlayerAction> actions,
        long observedAt,
        double quality,
        String skillName
    ) {
        public ObservationRecord {
            pattern = pattern == null ? PatternType.NONE : pattern;
            actions = actions == null ? List.of() : List.copyOf(actions);
            observedAt = Math.max(0L, observedAt);
            quality = clamp(quality);
            skillName = skillName == null ? "" : skillName.trim();
        }
    }

    public record ObservationEventRecord(
        ObservationEvent event,
        String code,
        long timestamp
    ) {
        public ObservationEventRecord {
            event = event == null ? ObservationEvent.OBSERVATION_DISCARDED : event;
            code = code == null ? "" : code.trim();
            timestamp = Math.max(0L, timestamp);
        }
    }

    private final ObservationNbtSerializer serializer = new ObservationNbtSerializer();
    private final Deque<PlayerAction> actionHistory = new ArrayDeque<>();
    private final List<ObservationRecord> observationHistory = new ArrayList<>();
    private final List<ObservationEventRecord> events = new ArrayList<>();
    private final List<Consumer<ObservationEventRecord>> listeners = new ArrayList<>();
    private final Set<String> generatedSkills = new LinkedHashSet<>();
    private final SkillValidator validator = new SkillValidator();
    private final TfIdfSkillEmbedding similarity = new TfIdfSkillEmbedding();
    private PlayerAction lastTrackedAction;
    private BlockPos lastPlayerPosition;
    private BlockPos lastTargetedBlock;
    private String lastTargetedBlockId = "";
    private ServerWorld lastObservedWorld;
    private long firstObservedAt;
    private long lastTick = Long.MIN_VALUE;
    private String lastStatus = "observation:idle";

    public void addListener(Consumer<ObservationEventRecord> listener) {
        if (listener != null) {
            this.listeners.add(listener);
        }
    }

    public void observe(PlayerAction action, SkillLibrary library) {
        if (action == null) {
            return;
        }
        long now = Math.max(0L, action.timestamp());
        if (this.firstObservedAt <= 0L) {
            this.firstObservedAt = now;
        }
        this.actionHistory.addLast(action);
        while (this.actionHistory.size() > MAX_SEQUENCE_LENGTH * 2) {
            this.actionHistory.removeFirst();
        }
        List<PlayerAction> sequence = collectSequence(MAX_SEQUENCE_LENGTH);
        if (sequence.size() < MIN_REPEAT_COUNT) {
            this.lastStatus = "observation:collecting:" + sequence.size();
            return;
        }
        PatternType pattern = recognizePattern(sequence);
        if (pattern == PatternType.NONE) {
            publishEvent(ObservationEvent.OBSERVATION_DISCARDED, "observation:pattern:none", now);
            this.lastStatus = "observation:pattern:none";
            return;
        }
        publishEvent(ObservationEvent.PATTERN_DETECTED, "observation:pattern:" + pattern.name().toLowerCase(Locale.ROOT), now);
        SkillRecord observedSkill = createObservedSkill(pattern, sequence, library);
        double quality = evaluateSkillQuality(observedSkill == null ? "" : observedSkill.code(), sequence);
        ObservationRecord record = new ObservationRecord(pattern, sequence, now, quality, observedSkill == null ? "" : observedSkill.name());
        appendObservation(record);
        if (quality < MIN_OBSERVATION_QUALITY || observedSkill == null) {
            publishEvent(ObservationEvent.OBSERVATION_DISCARDED, "observation:quality:low", now);
            this.lastStatus = "observation:discarded:quality";
            return;
        }
        SkillRecord merged = mergeWithExisting(observedSkill, library);
        if (merged != null) {
            this.generatedSkills.add(merged.name());
            trimGeneratedSkills();
            this.lastStatus = "observation:skill:" + merged.name();
        }
    }

    public PlayerAction trackPlayerAction(PlayerEntity player) {
        if (player == null || player.getWorld() == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        BlockPos currentPos = player.getBlockPos().toImmutable();
        Item heldItem = player.getMainHandStack().isEmpty() ? null : player.getMainHandStack().getItem();
        Entity target = player.getAttacking();
        HitResult hit = player.raycast(4.5D, (float) 1.0D, false);
        BlockPos hitPos = hit instanceof BlockHitResult blockHit ? blockHit.getBlockPos().toImmutable() : null;
        String hitBlockId = resolveBlockId(player, hitPos);
        PlayerAction.ActionType actionType = null;
        if (target != null && player.canSee(target)) {
            actionType = PlayerAction.ActionType.ATTACK;
        } else if (hitPos != null && this.lastTargetedBlock != null && this.lastTargetedBlock.equals(hitPos)) {
            if (!this.lastTargetedBlockId.isBlank() && !"air".equals(this.lastTargetedBlockId) && "air".equals(hitBlockId)) {
                actionType = PlayerAction.ActionType.BREAK_BLOCK;
            } else if ("air".equals(this.lastTargetedBlockId) && !"air".equals(hitBlockId) && heldItem instanceof BlockItem) {
                actionType = PlayerAction.ActionType.PLACE_BLOCK;
            }
        }
        if (actionType == null && player.isUsingItem()) {
            actionType = PlayerAction.ActionType.USE_ITEM;
        }
        if (actionType == null && player.currentScreenHandler != player.playerScreenHandler) {
            actionType = PlayerAction.ActionType.CRAFT;
        }
        if (actionType == null && this.lastPlayerPosition != null && this.lastPlayerPosition.getSquaredDistance(currentPos) >= 1.0D) {
            actionType = PlayerAction.ActionType.MOVE;
        }
        this.lastPlayerPosition = currentPos;
        this.lastTargetedBlock = hitPos;
        this.lastTargetedBlockId = hitBlockId;
        if (actionType == null) {
            return null;
        }
        PlayerAction action = new PlayerAction(actionType, currentPos, heldItem, target, now);
        if (Objects.equals(this.lastTrackedAction, action)) {
            return null;
        }
        this.lastTrackedAction = action;
        return action;
    }

    public List<PlayerAction> collectSequence(int maxLength) {
        int safeMax = Math.max(1, Math.min(MAX_SEQUENCE_LENGTH, maxLength));
        List<PlayerAction> actions = new ArrayList<>(this.actionHistory);
        if (actions.isEmpty()) {
            return List.of();
        }
        List<PlayerAction> sequence = new ArrayList<>();
        PlayerAction previous = null;
        for (int index = actions.size() - 1; index >= 0 && sequence.size() < safeMax; index--) {
            PlayerAction candidate = actions.get(index);
            if (previous != null && previous.timestamp() - candidate.timestamp() > SEQUENCE_GAP_MS) {
                break;
            }
            sequence.add(0, candidate);
            previous = candidate;
        }
        return List.copyOf(sequence);
    }

    public PatternType recognizePattern(List<PlayerAction> sequence) {
        if (sequence == null || sequence.size() < MIN_REPEAT_COUNT) {
            return PatternType.NONE;
        }
        long duration = sequence.get(sequence.size() - 1).timestamp() - sequence.get(0).timestamp();
        if (duration < MIN_OBSERVE_DURATION_MS) {
            return PatternType.NONE;
        }
        long breaks = countType(sequence, PlayerAction.ActionType.BREAK_BLOCK);
        long places = countType(sequence, PlayerAction.ActionType.PLACE_BLOCK);
        long attacks = countType(sequence, PlayerAction.ActionType.ATTACK);
        long crafts = countType(sequence, PlayerAction.ActionType.CRAFT);
        boolean redstone = sequence.stream().map(this::itemPath).anyMatch(REDSTONE_PATH_HINTS::contains);
        boolean farming = sequence.stream().map(this::itemPath).anyMatch(FARM_PATH_HINTS::contains);
        if (redstone && places >= MIN_REPEAT_COUNT) {
            return PatternType.REDSTONE;
        }
        if (farming && (places + breaks + crafts) >= MIN_REPEAT_COUNT) {
            return PatternType.FARMING;
        }
        if (attacks >= MIN_REPEAT_COUNT) {
            return PatternType.COMBAT;
        }
        if (places >= MIN_REPEAT_COUNT) {
            return PatternType.BUILDING;
        }
        if (breaks >= MIN_REPEAT_COUNT) {
            return PatternType.MINING;
        }
        return PatternType.NONE;
    }

    public SkillRecord convertBuildPattern(List<PlayerAction> actions) {
        List<PlayerAction> safeActions = safeActions(actions);
        if (safeActions.isEmpty()) {
            return null;
        }
        String dominantBlock = dominantItemPath(safeActions, "oak_planks");
        List<String> structure = captureStructure(boundsStart(safeActions), boundsEnd(safeActions));
        StringBuilder code = new StringBuilder(patternToCode(PatternType.BUILDING, safeActions));
        if (!structure.isEmpty()) {
            code.append("\nset:layout=").append(sanitizeValue(String.join("|", structure.subList(0, Math.min(8, structure.size())))));
        }
        code.append("\nset:block=").append(dominantBlock);
        return new SkillRecord(
            buildSkillName(PatternType.BUILDING, dominantBlock),
            "observation:build:" + dominantBlock,
            code.toString(),
            Map.of("anchor", "string:optional"),
            0.55D,
            1,
            System.currentTimeMillis(),
            System.currentTimeMillis(),
            SkillRegistry.SkillCategory.BUILDING,
            Set.of(OBSERVED_TAG, "building"),
            List.of()
        );
    }

    public SkillRecord convertMiningPattern(List<PlayerAction> actions) {
        List<PlayerAction> safeActions = safeActions(actions);
        if (safeActions.isEmpty()) {
            return null;
        }
        String tool = dominantItemPath(safeActions, "stone_pickaxe");
        String targetBlock = dominantTargetBlockId(safeActions, "stone");
        String code = patternToCode(PatternType.MINING, safeActions)
            + "\nrequire:item=" + tool
            + "\nrequire:block=" + targetBlock
            + "\nexpect:move>=2";
        return new SkillRecord(
            buildSkillName(PatternType.MINING, targetBlock),
            "observation:mining:" + targetBlock,
            code,
            Map.of("target_block", "string:optional"),
            0.55D,
            1,
            System.currentTimeMillis(),
            System.currentTimeMillis(),
            SkillRegistry.SkillCategory.MINING,
            Set.of(OBSERVED_TAG, "mining"),
            List.of()
        );
    }

    public SkillRecord convertCombatPattern(List<PlayerAction> actions) {
        List<PlayerAction> safeActions = safeActions(actions);
        if (safeActions.isEmpty()) {
            return null;
        }
        String targetEntity = dominantEntityPath(safeActions, "zombie");
        String weapon = dominantItemPath(safeActions, "stone_sword");
        String code = patternToCode(PatternType.COMBAT, safeActions)
            + "\nrequire:entity=" + targetEntity
            + "\nset:weapon=" + weapon
            + "\nrequire:distance<=8";
        return new SkillRecord(
            buildSkillName(PatternType.COMBAT, targetEntity),
            "observation:combat:" + targetEntity,
            code,
            Map.of("target_entity", "string:optional"),
            0.55D,
            1,
            System.currentTimeMillis(),
            System.currentTimeMillis(),
            SkillRegistry.SkillCategory.COMBAT,
            Set.of(OBSERVED_TAG, "combat"),
            List.of()
        );
    }

    public SkillRecord convertFarmingPattern(List<PlayerAction> actions) {
        List<PlayerAction> safeActions = safeActions(actions);
        if (safeActions.isEmpty()) {
            return null;
        }
        String crop = dominantItemPath(safeActions, "wheat_seeds");
        String code = patternToCode(PatternType.FARMING, safeActions)
            + "\nset:crop=" + crop
            + "\nrequire:item=" + crop
            + "\nincrement:farm_steps=" + Math.max(1, safeActions.size() / 2);
        return new SkillRecord(
            buildSkillName(PatternType.FARMING, crop),
            "observation:farming:" + crop,
            code,
            Map.of("crop", "string:optional"),
            0.55D,
            1,
            System.currentTimeMillis(),
            System.currentTimeMillis(),
            SkillRegistry.SkillCategory.FARMING,
            Set.of(OBSERVED_TAG, "farming"),
            List.of()
        );
    }

    public String patternToCode(PatternType pattern, List<PlayerAction> actions) {
        List<PlayerAction> safeActions = safeActions(actions);
        if (safeActions.isEmpty()) {
            return "";
        }
        BlockPos origin = safeActions.get(0).position();
        int steps = Math.max(1, safeActions.size());
        StringBuilder builder = new StringBuilder();
        String lowerPattern = pattern == null ? "none" : pattern.name().toLowerCase(Locale.ROOT);
        builder.append("status:skill.execute:observed:").append(lowerPattern).append(":start");
        builder.append("\nset:pattern=").append(lowerPattern);
        builder.append("\nset:origin=").append(origin.getX()).append(",").append(origin.getY()).append(",").append(origin.getZ());
        builder.append("\nincrement:observed_steps=").append(steps);
        for (int index = 0; index < safeActions.size() && index < 6; index++) {
            PlayerAction action = safeActions.get(index);
            BlockPos relative = action.position().subtract(origin);
            builder.append("\nset:step").append(index)
                .append('=')
                .append(action.type().name().toLowerCase(Locale.ROOT))
                .append('@')
                .append(relative.getX()).append(',').append(relative.getY()).append(',').append(relative.getZ());
        }
        builder.append("\nreturn:skill.execute:observed:").append(lowerPattern).append(":done");
        return builder.toString();
    }

    public double evaluateSkillQuality(String code) {
        return evaluateSkillQuality(code, List.of());
    }

    public double evaluateSkillQuality(String code, List<PlayerAction> actions) {
        if (code == null || code.isBlank()) {
            return 0.0D;
        }
        SkillValidator.ValidationResult validation = this.validator.validate(code);
        if (!validation.valid()) {
            return 0.0D;
        }
        List<PlayerAction> safeActions = safeActions(actions);
        double repeatScore = Math.min(1.0D, safeActions.size() / (double) (MIN_REPEAT_COUNT * 2));
        double consistencyScore = 0.0D;
        if (!safeActions.isEmpty()) {
            Map<PlayerAction.ActionType, Long> counts = new LinkedHashMap<>();
            for (PlayerAction action : safeActions) {
                counts.merge(action.type(), 1L, Long::sum);
            }
            long dominant = counts.values().stream().mapToLong(Long::longValue).max().orElse(0L);
            consistencyScore = dominant / (double) safeActions.size();
        }
        long instructionCount = code.lines().map(String::trim).filter(line -> !line.isBlank()).count();
        double compactness = instructionCount <= 12 ? 1.0D : Math.max(0.3D, 1.0D - ((instructionCount - 12.0D) / 20.0D));
        return clamp((repeatScore * 0.4D) + (consistencyScore * 0.35D) + (compactness * 0.25D));
    }

    public SkillRecord mergeWithExisting(SkillRecord newSkill, SkillLibrary library) {
        if (newSkill == null || library == null) {
            return null;
        }
        List<TfIdfSkillEmbedding.SimilarSkill> matches = library.search(newSkill.description(), 1);
        if (matches.isEmpty() || matches.get(0).similarity() < SkillLibrary.MIN_SIMILARITY_THRESHOLD) {
            if (library.store(newSkill)) {
                publishEvent(ObservationEvent.SKILL_GENERATED, "observation:skill:generated:" + newSkill.name(), System.currentTimeMillis());
                return library.retrieve(newSkill.name());
            }
            publishEvent(ObservationEvent.OBSERVATION_DISCARDED, "observation:skill:rejected", System.currentTimeMillis());
            return null;
        }
        SkillRecord existing = matches.get(0).skill();
        String mergedCode = longestCode(existing.code(), newSkill.code());
        double mergedRate = clamp((existing.successRate() + newSkill.successRate()) / 2.0D);
        LinkedHashSet<String> mergedTags = new LinkedHashSet<>(existing.tags());
        mergedTags.addAll(newSkill.tags());
        SkillRecord merged = new SkillRecord(
            existing.name(),
            existing.description(),
            mergedCode,
            existing.parameters().isEmpty() ? newSkill.parameters() : existing.parameters(),
            mergedRate,
            existing.version() + 1,
            System.currentTimeMillis(),
            Math.max(existing.lastUsedAt(), newSkill.lastUsedAt()),
            existing.category(),
            mergedTags,
            existing.dependencies()
        );
        library.registry().register(merged);
        publishEvent(ObservationEvent.SKILL_MERGED, "observation:skill:merged:" + merged.name(), System.currentTimeMillis());
        return merged;
    }

    public boolean shouldObserve(CompanionEntity companion, ServerPlayerEntity player) {
        if (companion == null || player == null || companion.getWorld() == null || companion.isInCombat()) {
            this.firstObservedAt = 0L;
            return false;
        }
        if (companion.squaredDistanceTo(player) > OBSERVE_DISTANCE * OBSERVE_DISTANCE) {
            this.firstObservedAt = 0L;
            return false;
        }
        if (!companion.canSee(player)) {
            this.firstObservedAt = 0L;
            return false;
        }
        long now = System.currentTimeMillis();
        if (this.firstObservedAt <= 0L) {
            this.firstObservedAt = now;
        }
        return now - this.firstObservedAt >= MIN_OBSERVE_DURATION_MS;
    }

    public List<String> captureStructure(BlockPos start, BlockPos end) {
        if (this.lastObservedWorld == null || start == null || end == null) {
            return List.of();
        }
        BlockPos min = new BlockPos(
            Math.min(start.getX(), end.getX()),
            Math.min(start.getY(), end.getY()),
            Math.min(start.getZ(), end.getZ())
        );
        BlockPos max = new BlockPos(
            Math.max(start.getX(), end.getX()),
            Math.max(start.getY(), end.getY()),
            Math.max(start.getZ(), end.getZ())
        );
        if (max.getX() - min.getX() > MAX_CAPTURE_SIZE || max.getY() - min.getY() > MAX_CAPTURE_SIZE || max.getZ() - min.getZ() > MAX_CAPTURE_SIZE) {
            return List.of();
        }
        List<String> structure = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(min, max)) {
            BlockState state = this.lastObservedWorld.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            Identifier id = Registries.BLOCK.getId(state.getBlock());
            BlockPos relative = pos.subtract(min);
            structure.add(relative.getX() + "," + relative.getY() + "," + relative.getZ() + "=" + id.getPath());
        }
        return List.copyOf(structure);
    }

    public String captureRedstonePattern(List<PlayerAction> actions) {
        List<PlayerAction> safeActions = safeActions(actions);
        if (safeActions.isEmpty()) {
            return "";
        }
        BlockPos origin = safeActions.get(0).position();
        List<String> lines = new ArrayList<>();
        lines.add("status:skill.execute:observed:redstone:start");
        lines.add("set:pattern=redstone");
        for (PlayerAction action : safeActions) {
            String path = itemPath(action);
            if (!REDSTONE_PATH_HINTS.contains(path)) {
                continue;
            }
            BlockPos relative = action.position().subtract(origin);
            lines.add("set:redstone=" + path + "@" + relative.getX() + "," + relative.getY() + "," + relative.getZ());
        }
        lines.add("increment:observed_steps=" + safeActions.size());
        lines.add("return:skill.execute:observed:redstone:done");
        return String.join("\n", lines);
    }

    public List<ObservationRecord> observationHistory() {
        return List.copyOf(this.observationHistory);
    }

    public List<ObservationEventRecord> events() {
        return List.copyOf(this.events);
    }

    public Set<String> generatedSkills() {
        return Set.copyOf(this.generatedSkills);
    }

    public long firstObservedAt() {
        return this.firstObservedAt;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("learning_observation_status", this.lastStatus);
        snapshot.put("learning_observation_count", String.valueOf(this.observationHistory.size()));
        snapshot.put("learning_observation_generated", String.valueOf(this.generatedSkills.size()));
        snapshot.put("learning_observation_recent", this.observationHistory.isEmpty() ? "none" : this.observationHistory.get(this.observationHistory.size() - 1).pattern().name().toLowerCase(Locale.ROOT));
        return snapshot;
    }

    public void writeNbt(net.minecraft.nbt.NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        net.minecraft.nbt.NbtCompound serialized = this.serializer.serialize(this);
        for (String key : serialized.getKeys()) {
            nbt.put(key, Objects.requireNonNull(serialized.get(key)).copy());
        }
    }

    public void readNbt(net.minecraft.nbt.NbtCompound nbt) {
        this.serializer.deserialize(nbt, this);
    }

    public void restoreState(
        List<ObservationRecord> history,
        List<ObservationEventRecord> eventRecords,
        Set<String> skills,
        long firstObserved,
        String status
    ) {
        this.observationHistory.clear();
        if (history != null) {
            this.observationHistory.addAll(history);
        }
        this.events.clear();
        if (eventRecords != null) {
            this.events.addAll(eventRecords);
        }
        this.generatedSkills.clear();
        if (skills != null) {
            this.generatedSkills.addAll(skills);
        }
        this.firstObservedAt = Math.max(0L, firstObserved);
        this.lastStatus = status == null || status.isBlank() ? "observation:idle" : status;
    }

    public void tick(CompanionEntity companion, SkillLibrary library) {
        if (companion == null || companion.getWorld() == null || library == null) {
            return;
        }
        long gameTime = companion.getWorld().getTime();
        if (this.lastTick != Long.MIN_VALUE && gameTime - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = gameTime;
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || !shouldObserve(companion, owner)) {
            this.lastStatus = owner == null ? "observation:owner:none" : "observation:waiting";
            return;
        }
        this.lastObservedWorld = owner.getServerWorld();
        PlayerAction action = trackPlayerAction(owner);
        if (action == null) {
            this.lastStatus = "observation:watching";
            return;
        }
        observe(action, library);
    }

    private SkillRecord createObservedSkill(PatternType pattern, List<PlayerAction> sequence, SkillLibrary library) {
        return switch (pattern) {
            case BUILDING -> convertBuildPattern(sequence);
            case MINING -> convertMiningPattern(sequence);
            case COMBAT -> convertCombatPattern(sequence);
            case FARMING -> convertFarmingPattern(sequence);
            case REDSTONE -> {
                String code = captureRedstonePattern(sequence);
                yield new SkillRecord(
                    buildSkillName(pattern, "circuit"),
                    "observation:redstone:circuit",
                    code,
                    Map.of("anchor", "string:optional"),
                    0.55D,
                    1,
                    System.currentTimeMillis(),
                    System.currentTimeMillis(),
                    SkillRegistry.SkillCategory.UTILITY,
                    Set.of(OBSERVED_TAG, "redstone"),
                    List.of()
                );
            }
            case NONE -> null;
        };
    }

    private void appendObservation(ObservationRecord record) {
        this.observationHistory.add(record);
        while (this.observationHistory.size() > MAX_OBSERVATION_HISTORY) {
            this.observationHistory.remove(0);
        }
    }

    private void publishEvent(ObservationEvent event, String code, long timestamp) {
        ObservationEventRecord record = new ObservationEventRecord(event, code, timestamp);
        this.events.add(record);
        while (this.events.size() > MAX_EVENTS) {
            this.events.remove(0);
        }
        for (Consumer<ObservationEventRecord> listener : this.listeners) {
            listener.accept(record);
        }
    }

    private void trimGeneratedSkills() {
        while (this.generatedSkills.size() > MAX_GENERATED_SKILLS) {
            String first = this.generatedSkills.iterator().next();
            this.generatedSkills.remove(first);
        }
    }

    private List<PlayerAction> safeActions(List<PlayerAction> actions) {
        return actions == null ? List.of() : actions.stream().filter(Objects::nonNull).toList();
    }

    private long countType(List<PlayerAction> sequence, PlayerAction.ActionType type) {
        return sequence.stream().filter(action -> action.type() == type).count();
    }

    private BlockPos boundsStart(List<PlayerAction> actions) {
        return actions.stream().map(PlayerAction::position)
            .min(Comparator.comparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ))
            .orElse(BlockPos.ORIGIN);
    }

    private BlockPos boundsEnd(List<PlayerAction> actions) {
        int minX = actions.stream().map(PlayerAction::position).mapToInt(BlockPos::getX).min().orElse(0);
        int minY = actions.stream().map(PlayerAction::position).mapToInt(BlockPos::getY).min().orElse(0);
        int minZ = actions.stream().map(PlayerAction::position).mapToInt(BlockPos::getZ).min().orElse(0);
        int maxX = actions.stream().map(PlayerAction::position).mapToInt(BlockPos::getX).max().orElse(0);
        int maxY = actions.stream().map(PlayerAction::position).mapToInt(BlockPos::getY).max().orElse(0);
        int maxZ = actions.stream().map(PlayerAction::position).mapToInt(BlockPos::getZ).max().orElse(0);
        if (maxX - minX > MAX_CAPTURE_SIZE || maxY - minY > MAX_CAPTURE_SIZE || maxZ - minZ > MAX_CAPTURE_SIZE) {
            return new BlockPos(minX + Math.min(MAX_CAPTURE_SIZE, maxX - minX), minY + Math.min(MAX_CAPTURE_SIZE, maxY - minY), minZ + Math.min(MAX_CAPTURE_SIZE, maxZ - minZ));
        }
        return new BlockPos(maxX, maxY, maxZ);
    }

    private String dominantItemPath(List<PlayerAction> actions, String fallback) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (PlayerAction action : actions) {
            String path = itemPath(action);
            if (!path.isBlank()) {
                counts.merge(path, 1L, Long::sum);
            }
        }
        return counts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(fallback);
    }

    private String dominantEntityPath(List<PlayerAction> actions, String fallback) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (PlayerAction action : actions) {
            String path = entityPath(action.target());
            if (!path.isBlank()) {
                counts.merge(path, 1L, Long::sum);
            }
        }
        return counts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(fallback);
    }

    private String dominantTargetBlockId(List<PlayerAction> actions, String fallback) {
        if (this.lastObservedWorld == null) {
            return fallback;
        }
        Map<String, Long> counts = new LinkedHashMap<>();
        for (PlayerAction action : actions) {
            String path = resolveBlockId(this.lastObservedWorld, action.position());
            if (!path.isBlank()) {
                counts.merge(path, 1L, Long::sum);
            }
        }
        return counts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(fallback);
    }

    private String itemPath(PlayerAction action) {
        if (action == null || action.item() == null || action.item() == Items.AIR) {
            return "";
        }
        return Registries.ITEM.getId(action.item()).getPath();
    }

    private String entityPath(Entity entity) {
        return entity == null ? "" : Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
    }

    private String resolveBlockId(PlayerEntity player, BlockPos pos) {
        if (player == null || !(player.getWorld() instanceof ServerWorld serverWorld) || pos == null) {
            return "";
        }
        return resolveBlockId(serverWorld, pos);
    }

    private String resolveBlockId(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return "";
        }
        BlockState state = world.getBlockState(pos);
        Identifier id = Registries.BLOCK.getId(state.getBlock());
        return id == null ? "" : id.getPath();
    }

    private String buildSkillName(PatternType pattern, String detail) {
        String safeDetail = sanitizeValue(detail);
        return "observed_" + pattern.name().toLowerCase(Locale.ROOT) + "_" + (safeDetail.isBlank() ? "pattern" : safeDetail);
    }

    private String longestCode(String left, String right) {
        String safeLeft = left == null ? "" : left;
        String safeRight = right == null ? "" : right;
        return safeRight.length() > safeLeft.length() ? safeRight : safeLeft;
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static String sanitizeValue(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
