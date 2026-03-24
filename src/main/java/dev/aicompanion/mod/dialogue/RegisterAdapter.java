package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class RegisterAdapter {
    public static final int FORMAL_INDICATOR_THRESHOLD = 2;
    public static final double CASUAL_TRUST_THRESHOLD = 60.0D;

    public SpeechRegister detectRegister(String playerMessage) {
        String normalized = playerMessage == null ? "" : playerMessage;
        int formalHits = 0;
        for (String marker : List.of("하세요", "해줘요", "부탁", "습니다", "드립니다", "주세요")) {
            if (normalized.contains(marker)) {
                formalHits++;
            }
        }
        return formalHits >= FORMAL_INDICATOR_THRESHOLD ? SpeechRegister.FORMAL : SpeechRegister.CASUAL;
    }

    public SpeechRegister adjustRegisterByRelationship(double trustLevel) {
        return trustLevel >= CASUAL_TRUST_THRESHOLD ? SpeechRegister.CASUAL : SpeechRegister.FORMAL;
    }

    public enum SpeechRegister {
        FORMAL,
        CASUAL
    }
}
