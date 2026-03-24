package dev.aicompanion.mod.task.command;

public record CommandCondition(String conditionKey, String expectedValue) {
    public CommandCondition {
        conditionKey = conditionKey == null || conditionKey.isBlank() ? "any" : conditionKey;
        expectedValue = expectedValue == null || expectedValue.isBlank() ? "any" : expectedValue;
    }

    public boolean matches(String actualValue) {
        return "any".equals(this.expectedValue) || this.expectedValue.equalsIgnoreCase(actualValue == null ? "" : actualValue);
    }

    public String statusCode() {
        return "task:command:condition:key=" + this.conditionKey + ":expected=" + this.expectedValue;
    }
}
