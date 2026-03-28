package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;

import java.lang.reflect.Method;
import java.util.Comparator;

/**
 * 야생 동물을 길들이는 스킬.
 * - Wolf = bone, Cat = cod/salmon, Horse = 접근+상호작용, Parrot = seeds
 * - setOwner(player) 리플렉션으로 소유자 설정
 */
public final class TameSkill implements Skill {
    private static final double REACH_SQ = 9.0D;
    private static final double SCAN_RADIUS = 12.0D;

    private AnimalEntity target;
    private boolean tamed;
    private String targetAnimalType; // optional: from ctx.args() "target" field

    @Override
    public String name() { return "tame"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("tame")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (ctx != null && ctx.args() != null && ctx.args().has("target")) {
            String raw = ctx.args().get("target").getAsString().toLowerCase(java.util.Locale.ROOT);
            String resolved = RegistryLexicon.resolveEntity(raw);
            this.targetAnimalType = resolved.isEmpty() ? raw : resolved;
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        if (this.tamed) {
            return SkillResult.success("animal tamed");
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_inventory", true);
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "no_owner", true);
        }

        if (this.target == null || !this.target.isAlive()) {
            this.target = findTameableAnimal(companion);
            if (this.target == null) {
                return SkillResult.failed(FailureCode.TARGET_GONE, "no_tameable_animal", true);
            }
        }

        double distSq = companion.squaredDistanceTo(this.target);
        if (distSq > REACH_SQ) {
            double speed = (this.target instanceof CatEntity) ? 0.6 : 0.9;
            companion.getNavigation().startMovingTo(
                this.target.getX(), this.target.getY(), this.target.getZ(), speed);
            return SkillResult.running("approaching " + getAnimalType(this.target), 0.3f);
        }

        String type = getAnimalType(this.target);

        // Check and consume required item
        if (this.target instanceof WolfEntity) {
            if (inv.countMatchingTarget("bone") <= 0) {
                return SkillResult.failed(FailureCode.NO_ITEM, "no_bone", true);
            }
            inv.extractMatchingStacks("bone", 1);
        } else if (this.target instanceof CatEntity) {
            if (inv.countMatchingTarget("cod") > 0) {
                inv.extractMatchingStacks("cod", 1);
            } else if (inv.countMatchingTarget("salmon") > 0) {
                inv.extractMatchingStacks("salmon", 1);
            } else {
                return SkillResult.failed(FailureCode.NO_ITEM, "no_fish", true);
            }
        } else if (this.target instanceof ParrotEntity) {
            boolean hasSeeds = false;
            for (String seedName : new String[]{"wheat_seeds", "melon_seeds", "pumpkin_seeds", "beetroot_seeds"}) {
                if (inv.countMatchingTarget(seedName) > 0) {
                    inv.extractMatchingStacks(seedName, 1);
                    hasSeeds = true;
                    break;
                }
            }
            if (!hasSeeds) {
                return SkillResult.failed(FailureCode.NO_ITEM, "no_seeds", true);
            }
        } else if (this.target instanceof HorseEntity horse) {
            // Horse taming: try to bond
            companion.swingHand(Hand.MAIN_HAND);
            if (tryBondHorse(horse, owner)) {
                this.tamed = true;
                return SkillResult.success("tamed horse");
            }
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "horse_tame_failed", true);
        }

        // Attempt tame via setOwner reflection
        companion.swingHand(Hand.MAIN_HAND);
        if (trySetOwner(this.target, owner)) {
            this.tamed = true;
            return SkillResult.success("tamed " + type);
        }

        return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "tame_failed: " + type, true);
    }

    @Override
    public void cancel() {
        this.target = null;
        this.tamed = false;
        this.targetAnimalType = null;
    }

    private AnimalEntity findTameableAnimal(CompanionEntity companion) {
        // If a specific target type was requested, try only that type
        if (this.targetAnimalType != null && !this.targetAnimalType.isEmpty()) {
            if (this.targetAnimalType.contains("wolf")) return findUntamed(companion, WolfEntity.class);
            if (this.targetAnimalType.contains("cat")) return findUntamed(companion, CatEntity.class);
            if (this.targetAnimalType.contains("parrot")) return findUntamedParrot(companion);
            if (this.targetAnimalType.contains("horse")) return findUntamedHorse(companion);
        }
        // Try Wolf
        AnimalEntity found = findUntamed(companion, WolfEntity.class);
        if (found != null) return found;
        // Try Cat
        found = findUntamed(companion, CatEntity.class);
        if (found != null) return found;
        // Try Parrot
        found = findUntamedParrot(companion);
        if (found != null) return found;
        // Try Horse
        found = findUntamedHorse(companion);
        return found;
    }

    @SuppressWarnings("unchecked")
    private <T extends AnimalEntity> T findUntamed(CompanionEntity companion, Class<T> clazz) {
        return companion.getWorld()
            .getEntitiesByClass(clazz, companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive() && !isTamed(entity) && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private ParrotEntity findUntamedParrot(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(ParrotEntity.class, companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive() && !entity.isTamed() && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private HorseEntity findUntamedHorse(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(HorseEntity.class, companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive() && !entity.isTame() && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private boolean isTamed(AnimalEntity animal) {
        if (animal instanceof WolfEntity wolf) return wolf.isTamed();
        if (animal instanceof CatEntity cat) return cat.isTamed();
        return false;
    }

    private boolean trySetOwner(AnimalEntity animal, ServerPlayerEntity owner) {
        try {
            for (Method method : animal.getClass().getMethods()) {
                if ("setOwner".equals(method.getName()) && method.getParameterCount() == 1) {
                    if (method.getParameterTypes()[0].isAssignableFrom(owner.getClass())) {
                        method.invoke(animal, owner);
                        return true;
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            AiCompanionMod.LOGGER.warn("[TameSkill] setOwner reflection failed for {}: {}",
                animal.getType().getUntranslatedName(), e.getMessage());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("[TameSkill] Unexpected error in setOwner for {}: {}",
                animal.getType().getUntranslatedName(), e.getMessage(), e);
        }
        return false;
    }

    private boolean tryBondHorse(HorseEntity horse, ServerPlayerEntity owner) {
        try {
            Method bond = horse.getClass().getMethod("bondWithPlayer",
                net.minecraft.entity.player.PlayerEntity.class);
            bond.invoke(horse, owner);
            return horse.isTame();
        } catch (NoSuchMethodException e) {
            AiCompanionMod.LOGGER.warn("[TameSkill] bondWithPlayer method not found on {}: {}",
                horse.getClass().getSimpleName(), e.getMessage());
        } catch (ReflectiveOperationException e) {
            AiCompanionMod.LOGGER.warn("[TameSkill] bondWithPlayer reflection failed: {}", e.getMessage());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("[TameSkill] Unexpected error in bondWithPlayer: {}", e.getMessage(), e);
        }
        return false;
    }

    private String getAnimalType(AnimalEntity animal) {
        if (animal instanceof WolfEntity) return "wolf";
        if (animal instanceof CatEntity) return "cat";
        if (animal instanceof ParrotEntity) return "parrot";
        if (animal instanceof HorseEntity) return "horse";
        return "animal";
    }

    /**
     * Check if a tamed pet has nearby hostile threats (from CompanionPetSystem.nearestThreat).
     */
    private HostileEntity findThreatNearPet(ServerWorld world, LivingEntity pet, double threatRadius) {
        return world.getEntitiesByClass(
                HostileEntity.class,
                pet.getBoundingBox().expand(threatRadius),
                hostile -> hostile.isAlive() && hostile.squaredDistanceTo(pet) <= threatRadius * threatRadius)
            .stream()
            .min(Comparator.comparingDouble(hostile -> hostile.squaredDistanceTo(pet)))
            .orElse(null);
    }
}
