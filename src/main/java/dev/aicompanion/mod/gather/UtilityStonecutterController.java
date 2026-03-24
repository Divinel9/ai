package dev.aicompanion.mod.gather;

final class UtilityStonecutterController {
    private final UtilityStonecutterOptimizer utilityStonecutterOptimizer = new UtilityStonecutterOptimizer();

    String emitCode(String inputBlock, String outputBlock) {
        return this.utilityStonecutterOptimizer.optimizeRecipe(inputBlock, outputBlock);
    }
}
