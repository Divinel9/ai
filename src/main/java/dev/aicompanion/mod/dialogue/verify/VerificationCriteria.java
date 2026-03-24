package dev.aicompanion.mod.dialogue.verify;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class VerificationCriteria {
    private final List<Criterion> conditions;

    private VerificationCriteria(List<Criterion> conditions) {
        this.conditions = List.copyOf(conditions);
    }

    public List<String> evaluate(VerificationContext context) {
        List<String> failed = new ArrayList<>();
        for (Criterion criterion : this.conditions) {
            if (!criterion.predicate().test(context)) {
                failed.add(criterion.name());
            }
        }
        return failed;
    }

    public int size() {
        return this.conditions.size();
    }

    List<Criterion> conditions() {
        return this.conditions;
    }

    public static Builder builder() {
        return new Builder();
    }

    public record Criterion(String name, Predicate<VerificationContext> predicate) {
    }

    public static final class Builder {
        private final List<Criterion> conditions = new ArrayList<>();

        public Builder require(String name, Predicate<VerificationContext> predicate) {
            if (name == null || name.isBlank() || predicate == null) {
                return this;
            }
            this.conditions.add(new Criterion(name, predicate));
            return this;
        }

        public VerificationCriteria build() {
            return new VerificationCriteria(this.conditions);
        }
    }
}
