package dev.aicompanion.mod.dialogue;

import java.util.Locale;

public final class KoreanTextNormalizer {
    public String normalize(String message) {
        if (message == null) {
            return "";
        }

        return message.toLowerCase(Locale.ROOT)
            .replace(",", " ")
            .replace(".", " ")
            .replace("!", " ")
            .replace("?", " ")
            .replace("~", " ")
            .replace("동료 야", "동료")
            .replace("동료야", "동료")
            .replace("컴패니언아", "컴패니언")
            .replace("말 좀 줄여", "조용")
            .replace("말좀줄여", "조용")
            .replace("말 많이 해", "많이 말해")
            .replace("따라 와", "따라와")
            .replace("기달", "기다려")
            .replace("가만히 있어", "기다려")
            .replace("스탑", "멈춰")
            .replace("인벤", "인벤토리")
            .replace("모아 줘", "모아줘")
            .replace("말해 줘", "말해줘")
            .replaceAll("\\s+", " ")
            .trim();
    }
}