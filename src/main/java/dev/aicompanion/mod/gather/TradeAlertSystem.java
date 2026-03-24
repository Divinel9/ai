package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class TradeAlertSystem {
    static final double ALERT_THRESHOLD = 0.2D;
    static final String RARE_TRADE_ALERT = "trade.alert.rare";

    record TradeAlert(String itemId, String alertType, double changePercent) {}

    List<TradeAlert> checkAlerts(Map<String, Integer> current, Map<String, Integer> previous) {
        if (current == null || previous == null || current.isEmpty() || previous.isEmpty()) {
            return List.of();
        }
        List<TradeAlert> alerts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : current.entrySet()) {
            int previousPrice = previous.getOrDefault(entry.getKey(), 0);
            int currentPrice = Math.max(0, entry.getValue());
            if (previousPrice <= 0) {
                continue;
            }
            double change = (currentPrice - previousPrice) / (double) previousPrice;
            if (change >= ALERT_THRESHOLD) {
                alerts.add(new TradeAlert(entry.getKey(), "price_surge", change));
            } else if (change <= -ALERT_THRESHOLD) {
                alerts.add(new TradeAlert(entry.getKey(), "price_drop", change));
            }
        }
        return alerts;
    }

    String emitAlertCode(TradeAlert alert) {
        if (alert == null) {
            return "trade:alert:item=item:type=stable:change=0";
        }
        return "trade:alert:item="
            + normalize(alert.itemId())
            + ":type="
            + normalize(alert.alertType())
            + ":change="
            + Math.round(alert.changePercent() * 100.0D);
    }

    String emitNewMerchantCode(String profession, BlockPos pos) {
        BlockPos normalizedPos = pos == null ? BlockPos.ORIGIN : pos;
        return "trade:alert:new_merchant:profession="
            + normalize(profession)
            + ":pos="
            + normalizedPos.getX()
            + ","
            + normalizedPos.getY()
            + ","
            + normalizedPos.getZ();
    }

    String alertRareTrade(String itemType, String villagerId) {
        return "trade:alert_rare:item="
            + normalize(itemType)
            + ":merchant="
            + normalize(villagerId)
            + ":channel="
            + normalize(RARE_TRADE_ALERT);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
