package dev.aicompanion.mod.voice;

public final class VoiceInterruptHandler {
    private final VoiceInterruptDetector interruptDetector = new VoiceInterruptDetector();

    public InterruptDecision handle(boolean companionSpeaking, boolean playerSpeaking, boolean canResume) {
        boolean interrupted = this.interruptDetector.detectInterrupt(companionSpeaking, playerSpeaking);
        boolean resumeAllowed = canResume && !interrupted;
        return new InterruptDecision(interrupted, resumeAllowed, interrupted ? VoiceInterruptDetector.INTERRUPT_FADE_MS : 0L);
    }

    public record InterruptDecision(boolean interrupted, boolean resumeAllowed, long fadeOutMs) {
    }
}
