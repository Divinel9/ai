package dev.aicompanion.mod.ai.personality;

/**
 * 동료의 사회적 성격 스타일.
 * PersonalityType(전투/탐색 성향)과 별도 축으로,
 * 대화 빈도, 장난 확률, 말투를 결정합니다.
 *
 * GUI 설정 화면에서 유저가 선택 가능합니다.
 */
public enum SocialStyle {
    /** 장난꾸러기 — 욕심, 농담, 과장, 겁쟁이 모먼트 */
    PLAYFUL(0.20D, 1.5D, "playful"),

    /** 충실한 동료 — 성실, 보고 중심, 안정적 */
    FAITHFUL(0.02D, 1.0D, "faithful"),

    /** 조용한 타입 — 말 적음, 행동 위주 */
    QUIET(0.0D, 0.3D, "quiet"),

    /** 자유영혼 — 독립적, 가끔 반항 */
    FREEBIRD(0.15D, 1.3D, "freebird"),

    /** 자동 적응 — 플레이어 스타일에 맞춰 변화 */
    ADAPTIVE(0.08D, 1.0D, "adaptive");

    private final double mischiefChance;
    private final double dialogueFrequencyMultiplier;
    private final String promptKey;

    SocialStyle(double mischiefChance, double dialogueFrequencyMultiplier, String promptKey) {
        this.mischiefChance = mischiefChance;
        this.dialogueFrequencyMultiplier = dialogueFrequencyMultiplier;
        this.promptKey = promptKey;
    }

    /** 장난/욕심 모먼트 발생 확률 (0.0~1.0) */
    public double mischiefChance() {
        return this.mischiefChance;
    }

    /** 자발적 대화 빈도 배율 (1.0 = 기본) */
    public double dialogueFrequencyMultiplier() {
        return this.dialogueFrequencyMultiplier;
    }

    /** LLM 프롬프트에 포함될 성격 키 */
    public String promptKey() {
        return this.promptKey;
    }

    /** 이 스타일이 장난을 칠 수 있는지 */
    public boolean canMischief() {
        return this.mischiefChance > 0.0D;
    }

    /** 이 스타일이 자발적으로 말을 많이 하는지 */
    public boolean isTalkative() {
        return this.dialogueFrequencyMultiplier >= 1.0D;
    }
}
