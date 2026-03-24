package dev.aicompanion.mod.relationship;

public final class RelationshipNicknameEvolution {
    public NicknameState evolve(int trust, int dialogueCount, boolean milestone) {
        String stage = trust >= 80 ? "close" : trust >= 45 ? "friendly" : "formal";
        String nicknameKey = milestone ? "nickname:" + stage + ":milestone" : "nickname:" + stage + ":" + (dialogueCount >= 100 ? "seasoned" : "default");
        return new NicknameState(stage, nicknameKey);
    }

    public record NicknameState(String stage, String nicknameKey) {
    }
}
