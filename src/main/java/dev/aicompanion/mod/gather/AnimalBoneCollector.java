package dev.aicompanion.mod.gather;

final class AnimalBoneCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int skeletons, int bones) {
        return this.advancedCoordinator.collectorCode("bone", bones)
            + ":skeletons=" + Math.max(0, skeletons);
    }
}
