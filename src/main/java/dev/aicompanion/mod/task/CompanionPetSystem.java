package dev.aicompanion.mod.task;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

public final class CompanionPetSystem {
    private static final int MAX_COMPANION_PETS = 2;
    private static final long TAME_ATTEMPT_COOLDOWN = 1200L;
    private static final double PET_FEED_HP_THRESHOLD = 0.5D;
    private static final String NBT_KEY = "CompanionPets";
    private static final double TAME_SCAN_RADIUS = 10.0D;
    private static final double PET_THREAT_RADIUS = 8.0D;
    private static final double PET_FOLLOW_RADIUS = 18.0D;
    private static final double PET_GUARD_SPEED = 1.1D;
    private static final double PET_HEAL_AMOUNT = 4.0D;

    private final Map<UUID, PetProfile> pets = new LinkedHashMap<>();
    private long lastTameAttemptTick = Long.MIN_VALUE;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        pruneMissingPets(serverWorld);
        managePet(companion);
        attemptTame(companion);
    }

    public void attemptTame(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        if (this.pets.size() >= MAX_COMPANION_PETS) {
            return;
        }
        long tick = serverWorld.getTime();
        if (this.lastTameAttemptTick != Long.MIN_VALUE && tick - this.lastTameAttemptTick < TAME_ATTEMPT_COOLDOWN) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.getRelationshipState().trust() < 20) {
            return;
        }
        InventoryController inventory = companion.getInventoryController();
        PetCandidate candidate = findBestCandidate(companion, inventory);
        if (candidate == null) {
            return;
        }
        this.lastTameAttemptTick = tick;
        if (!consumeTamingItem(inventory, candidate.type())) {
            return;
        }
        if (!tryTameWithOwner(companion, candidate.entity())) {
            return;
        }
        String petName = buildPetName(candidate.type(), nextOrdinal(candidate.type()));
        registerPet(candidate.entity(), candidate.type(), petName, tick);
        String status = "pet_tamed:type=" + sanitize(candidate.type()) + ":name=" + sanitize(petName);
        this.lastStatusCode = status;
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("pet_tamed", "dialogue:pet:tamed"));
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 2, tick, companion.getBlockPos());
        if (companion.getDialogueThrottle().trySpeak(tick, companion.getTarget() != null)) {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + ResponseTemplateLoader.get("pet_tamed", "dialogue:pet:tamed")), false);
        }
    }

    public void managePet(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld) || this.pets.isEmpty()) {
            return;
        }
        long tick = serverWorld.getTime();
        for (PetProfile profile : new ArrayList<>(this.pets.values())) {
            Entity entity = serverWorld.getEntity(profile.uuid());
            if (!(entity instanceof LivingEntity pet) || !pet.isAlive()) {
                this.pets.remove(profile.uuid());
                continue;
            }
            if (pet.distanceTo(companion) > PET_FOLLOW_RADIUS) {
                companion.getNavigation().startMovingTo(pet, 1.0D);
            }
            HostileEntity threat = nearestThreat(serverWorld, pet);
            if (threat != null) {
                String status = "pet:protect:type=" + sanitize(profile.type()) + ":distance=" + Math.round(pet.distanceTo(threat));
                this.lastStatusCode = status;
                companion.getBehaviorSettings().setLastWorkCycleSummary(status);
                companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("pet_guard", "dialogue:pet:guard"));
                companion.getMemorySystem().record(MemoryEventType.EVALUATION, status, 2, tick, pet.getBlockPos());
                companion.getNavigation().startMovingTo(pet, PET_GUARD_SPEED);
                companion.setTarget(threat);
                return;
            }
            double healthRatio = pet.getMaxHealth() <= 0.0D ? 1.0D : pet.getHealth() / pet.getMaxHealth();
            if (healthRatio <= PET_FEED_HP_THRESHOLD && feedPet(companion, pet, profile.type(), tick)) {
                return;
            }
        }
    }

    public void writeNbt(NbtCompound root) {
        if (root == null) {
            return;
        }
        root.putLong("LastTameAttemptTick", this.lastTameAttemptTick);
        root.putString("LastStatusCode", this.lastStatusCode);
        NbtList list = new NbtList();
        for (PetProfile profile : this.pets.values()) {
            NbtCompound petNbt = new NbtCompound();
            petNbt.putUuid("Uuid", profile.uuid());
            petNbt.putString("Name", profile.name());
            petNbt.putString("Type", profile.type());
            petNbt.putLong("BondedAt", profile.bondedAtTick());
            list.add(petNbt);
        }
        root.put(NBT_KEY, list);
    }

    public void readNbt(NbtCompound root) {
        this.pets.clear();
        this.lastTameAttemptTick = Long.MIN_VALUE;
        this.lastStatusCode = "";
        if (root == null) {
            return;
        }
        this.lastTameAttemptTick = root.contains("LastTameAttemptTick") ? root.getLong("LastTameAttemptTick") : Long.MIN_VALUE;
        this.lastStatusCode = root.getString("LastStatusCode");
        if (!root.contains(NBT_KEY)) {
            return;
        }
        NbtList list = root.getList(NBT_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound petNbt = list.getCompound(i);
            if (!petNbt.containsUuid("Uuid")) {
                continue;
            }
            UUID uuid = petNbt.getUuid("Uuid");
            this.pets.put(uuid, new PetProfile(
                uuid,
                petNbt.getString("Name"),
                petNbt.getString("Type"),
                petNbt.contains("BondedAt") ? petNbt.getLong("BondedAt") : 0L
            ));
        }
    }

    public List<String> dialogueContextCodes(int limit) {
        int max = Math.max(1, limit);
        ArrayList<String> context = new ArrayList<>();
        context.add("pet:count=" + this.pets.size());
        if (!this.lastStatusCode.isBlank()) {
            context.add(this.lastStatusCode);
        }
        this.pets.values().stream()
            .sorted(Comparator.comparing(PetProfile::type).thenComparing(PetProfile::name))
            .limit(Math.max(1, max - 1))
            .forEach(profile -> context.add("pet:tracked:type=" + sanitize(profile.type()) + ":name=" + sanitize(profile.name())));
        return context.stream().filter(code -> code != null && !code.isBlank()).distinct().limit(max + 1L).toList();
    }

    public String latestStatusCode() {
        return this.lastStatusCode;
    }

    static String buildPetName(String type, int ordinal) {
        String normalized = sanitize(type == null || type.isBlank() ? "pet" : type);
        return "pet_" + normalized + "_" + Math.max(1, ordinal);
    }

    private PetCandidate findBestCandidate(CompanionEntity companion, InventoryController inventory) {
        Box searchBox = companion.getBoundingBox().expand(TAME_SCAN_RADIUS);
        List<PetCandidate> candidates = new ArrayList<>();
        if (inventory.getCount(Items.BONE) > 0) {
            companion.getWorld().getEntitiesByClass(WolfEntity.class, searchBox, wolf -> wolf.isAlive() && !wolf.isTamed())
                .stream()
                .map(wolf -> new PetCandidate(wolf, "wolf"))
                .forEach(candidates::add);
        }
        if (inventory.getCount(Items.COD) > 0 || inventory.getCount(Items.SALMON) > 0) {
            companion.getWorld().getEntitiesByClass(CatEntity.class, searchBox, cat -> cat.isAlive() && !cat.isTamed())
                .stream()
                .map(cat -> new PetCandidate(cat, "cat"))
                .forEach(candidates::add);
        }
        return candidates.stream()
            .min(Comparator.comparingDouble(candidate -> candidate.entity().distanceTo(companion)))
            .orElse(null);
    }

    private boolean feedPet(CompanionEntity companion, LivingEntity pet, String type, long tick) {
        Item feedItem = feedItemFor(type, companion.getInventoryController());
        if (feedItem == null || !companion.getInventoryController().consume(feedItem, 1)) {
            return false;
        }
        pet.heal((float) PET_HEAL_AMOUNT);
        String status = "pet:heal:type=" + sanitize(type) + ":health=" + Math.round(pet.getHealth());
        this.lastStatusCode = status;
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("pet_heal", "dialogue:pet:heal"));
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, tick, pet.getBlockPos());
        return true;
    }

    private boolean consumeTamingItem(InventoryController inventory, String type) {
        if ("wolf".equals(type)) {
            return inventory.consume(Items.BONE, 1);
        }
        if ("cat".equals(type)) {
            return inventory.consume(Items.COD, 1) || inventory.consume(Items.SALMON, 1);
        }
        return false;
    }

    private Item feedItemFor(String type, InventoryController inventory) {
        if ("wolf".equals(type)) {
            if (inventory.getCount(Items.COOKED_BEEF) > 0) {
                return Items.COOKED_BEEF;
            }
            if (inventory.getCount(Items.BEEF) > 0) {
                return Items.BEEF;
            }
            if (inventory.getCount(Items.COOKED_CHICKEN) > 0) {
                return Items.COOKED_CHICKEN;
            }
            return null;
        }
        if ("cat".equals(type)) {
            if (inventory.getCount(Items.COD) > 0) {
                return Items.COD;
            }
            if (inventory.getCount(Items.SALMON) > 0) {
                return Items.SALMON;
            }
        }
        return null;
    }

    private HostileEntity nearestThreat(ServerWorld serverWorld, LivingEntity pet) {
        return serverWorld.getEntitiesByClass(
                HostileEntity.class,
                pet.getBoundingBox().expand(PET_THREAT_RADIUS),
                hostile -> hostile.isAlive() && hostile.squaredDistanceTo(pet) <= PET_THREAT_RADIUS * PET_THREAT_RADIUS
            ).stream()
            .min(Comparator.comparingDouble(hostile -> hostile.squaredDistanceTo(pet)))
            .orElse(null);
    }

    private boolean tryTameWithOwner(CompanionEntity companion, AnimalEntity animal) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || animal == null) {
            return false;
        }
        try {
            Method setOwner = null;
            for (Method method : animal.getClass().getMethods()) {
                if ("setOwner".equals(method.getName()) && method.getParameterCount() == 1) {
                    setOwner = method;
                    break;
                }
            }
            if (setOwner != null) {
                setOwner.invoke(animal, owner);
            }
            Method setTamed = animal.getClass().getMethod("setTamed", boolean.class, boolean.class);
            setTamed.invoke(animal, true, true);
            Method isTamed = animal.getClass().getMethod("isTamed");
            boolean success = Boolean.TRUE.equals(isTamed.invoke(animal));
            if (success && animal instanceof LivingEntity living) {
                living.setHealth(living.getMaxHealth());
            }
            return success;
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    private void registerPet(AnimalEntity animal, String type, String name, long tick) {
        this.pets.put(animal.getUuid(), new PetProfile(animal.getUuid(), name, sanitize(type), tick));
    }

    private void pruneMissingPets(ServerWorld serverWorld) {
        this.pets.entrySet().removeIf(entry -> !(serverWorld.getEntity(entry.getKey()) instanceof LivingEntity living) || !living.isAlive());
    }

    private int nextOrdinal(String type) {
        String normalized = sanitize(type);
        return (int) this.pets.values().stream().filter(profile -> normalized.equals(profile.type())).count() + 1;
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private record PetCandidate(AnimalEntity entity, String type) {
    }

    private record PetProfile(UUID uuid, String name, String type, long bondedAtTick) {
    }
}
