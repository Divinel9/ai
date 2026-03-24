package dev.aicompanion.mod.gather;

final class AnimalPenBuilder {
    private final PenDesigner penDesigner = new PenDesigner();

    String emitCode(String animalType, int capacity) {
        PenDesigner.PenBlueprint blueprint = this.penDesigner.designPen(animalType, capacity);
        return "animal:pen_builder:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":width=" + blueprint.width()
            + ":depth=" + blueprint.depth()
            + ":blocks=" + blueprint.blocks().size();
    }
}
