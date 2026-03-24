package dev.aicompanion.mod.gather;

final class AnimalLlamaCaravan {
    String emitCode(int llamas, int carriers, int storage) {
        return "animal:llama_caravan:llamas=" + Math.max(0, llamas)
            + ":carriers=" + Math.max(0, carriers)
            + ":storage=" + Math.max(0, storage);
    }
}
