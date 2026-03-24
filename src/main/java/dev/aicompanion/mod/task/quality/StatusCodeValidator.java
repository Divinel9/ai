package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class StatusCodeValidator {
    public static final String STATUS_CODE_PATTERN = "^[a-z]+:[a-z_]+.*";
    private static final Pattern COMPILED_PATTERN = Pattern.compile(STATUS_CODE_PATTERN);

    public boolean isValidFormat(String statusCode) {
        if (statusCode == null || statusCode.isBlank()) {
            return false;
        }
        return COMPILED_PATTERN.matcher(statusCode.trim()).matches();
    }

    public List<String> findInvalidCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        List<String> invalid = new ArrayList<>();
        for (String code : codes) {
            if (!isValidFormat(code)) {
                invalid.add(code == null ? "" : code);
            }
        }
        return List.copyOf(invalid);
    }
}
