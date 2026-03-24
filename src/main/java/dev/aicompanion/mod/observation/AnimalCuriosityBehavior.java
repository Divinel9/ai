package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Box;

public final class AnimalCuriosityBehavior {
    static final int ANIMAL_DETECT_RANGE = 10;
    static final int CURIOSITY_DURATION = 60;
    static final double CURIOUS_CHANCE_BOOST = 2.0D;
    private static final long BASE_COOLDOWN_TICKS = 120L;
    private static final double APPROACH_SPEED = 0.6D;

    private long observeUntilTick = -1L;
    private long lastTriggerTick = -BASE_COOLDOWN_TICKS;
    private AnimalEntity targetAnimal;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        if (currentTick <= this.observeUntilTick && this.targetAnimal != null && this.targetAnimal.isAlive()) {
            observeAnimal(companion, this.targetAnimal, currentTick);
            return;
        }
        if (!shouldActivate(companion, currentTick)) {
            return;
        }
        AnimalEntity nearest = detectAndApproach(companion);
        if (nearest == null) {
            return;
        }
        this.targetAnimal = nearest;
        this.observeUntilTick = currentTick + CURIOSITY_DURATION;
        this.lastTriggerTick = currentTick;
        this.lastStatusCode = statusCodeFor(nearest, "approach");
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueReply(dialogueKey(nearest));
    }

    public String lastStatusCode() {
        return this.lastStatusCode;
    }

    AnimalEntity detectAndApproach(CompanionEntity companion) {
        Box box = new Box(companion.getBlockPos()).expand(ANIMAL_DETECT_RANGE);
        List<AnimalEntity> animals = companion.getWorld().getEntitiesByClass(
            AnimalEntity.class,
            box,
            animal -> animal.isAlive() && !animal.isBaby()
        );
        return animals.stream()
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .map(animal -> {
                companion.getNavigation().startMovingTo(animal, APPROACH_SPEED);
                return animal;
            })
            .orElse(null);
    }

    void observeAnimal(CompanionEntity companion, AnimalEntity animal, long currentTick) {
        if (animal == null || !animal.isAlive()) {
            this.targetAnimal = null;
            this.observeUntilTick = -1L;
            return;
        }
        double distance = companion.squaredDistanceTo(animal);
        String phase = distance <= 4.0D ? "watch" : "approach";
        this.lastStatusCode = statusCodeFor(animal, phase);
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        if (distance > 4.0D) {
            companion.getNavigation().startMovingTo(animal, APPROACH_SPEED);
            return;
        }
        companion.getNavigation().stop();
        companion.getLookControl().lookAt(animal, (float) 20.0D, (float) 20.0D);
        if (currentTick >= this.observeUntilTick) {
            this.targetAnimal = null;
        }
    }

    private boolean shouldActivate(CompanionEntity companion, long currentTick) {
        if (!companion.isIdle() || companion.getSitController().isSitting()) {
            return false;
        }
        if (companion.getBehaviorSettings().getLastDangerScore() >= 0.3D || companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            return false;
        }
        PersonalityType personality = companion.getOperationalPersonalityType();
        long cooldown = personality == PersonalityType.CURIOUS
            ? (long) Math.max(40.0D, BASE_COOLDOWN_TICKS / CURIOUS_CHANCE_BOOST)
            : BASE_COOLDOWN_TICKS;
        return companion.getPerceptionSnapshot().nearbyPassiveCount() > 0 && currentTick - this.lastTriggerTick >= cooldown;
    }

    private String statusCodeFor(AnimalEntity animal, String phase) {
        String type = Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
        return "observation:animal_curiosity:type=" + type + ":phase=" + phase;
    }

    private String dialogueKey(AnimalEntity animal) {
        if (animal instanceof CatEntity) {
            return ResponseTemplateLoader.get("animal_cat", "dialogue:animal:cat");
        }
        if (animal instanceof WolfEntity) {
            return ResponseTemplateLoader.get("animal_wolf", "dialogue:animal:wolf");
        }
        return ResponseTemplateLoader.get("animal_curiosity", ResponseTemplateLoader.get("animal_cute", "dialogue:animal:curiosity"));
    }
}
