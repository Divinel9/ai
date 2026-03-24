package dev.aicompanion.mod.gather;

final class UtilityLoomController {
    private final UtilityLoomPatternLibrary utilityLoomPatternLibrary = new UtilityLoomPatternLibrary();

    String emitCode(String firstPattern, String secondPattern) {
        this.utilityLoomPatternLibrary.registerPattern(firstPattern, firstPattern);
        this.utilityLoomPatternLibrary.registerPattern(secondPattern, secondPattern);
        return this.utilityLoomPatternLibrary.emitCode();
    }
}
