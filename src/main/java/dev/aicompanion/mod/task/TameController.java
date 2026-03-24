package dev.aicompanion.mod.task;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.AnimalTaskController;

public final class TameController {
    public boolean startTame(CompanionEntity companion, String entityType) {
        AnimalTaskController controller = animalController(companion);
        return controller != null && controller.startTaming(companion, entityType);
    }

    public boolean summonPet(CompanionEntity companion, String entityType) {
        AnimalTaskController controller = animalController(companion);
        return controller != null && controller.summonPet(companion, entityType);
    }

    public boolean namePet(CompanionEntity companion, String entityType, String petName) {
        AnimalTaskController controller = animalController(companion);
        return controller != null && controller.namePet(companion, entityType, petName);
    }

    public boolean setPetPosture(CompanionEntity companion, String entityType, boolean sitting) {
        AnimalTaskController controller = animalController(companion);
        return controller != null && controller.togglePetPosture(companion, entityType, sitting);
    }

    private AnimalTaskController animalController(CompanionEntity companion) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return null;
        }
        return companion.getCompanionBrain().getAnimalTaskController();
    }
}
