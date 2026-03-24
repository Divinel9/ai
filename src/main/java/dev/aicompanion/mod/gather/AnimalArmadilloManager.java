package dev.aicompanion.mod.gather;

final class AnimalArmadilloManager {
    String emitCode(int armadillos, int scutes, boolean curled) {
        return "animal:armadillo:armadillos=" + Math.max(0, armadillos)
            + ":scutes=" + Math.max(0, scutes)
            + ":curled=" + curled;
    }
}
