package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class TradeNetworkManager {
    static final int MAX_CHAIN_LENGTH = 4;
    static final long NETWORK_REBUILD_INTERVAL = 12000L;
    static final double MIN_CHAIN_PROFIT = 0.2D;
    record TradeStep(String merchantId, String item, int price) {}
    record NetworkNode(String villageName, BlockPos pos, int villagerCount) {}

    private final Map<String, NetworkNode> nodes = new LinkedHashMap<>();
    private final Map<String, Set<String>> connections = new LinkedHashMap<>();

    Optional<List<TradeStep>> findArbitrage(List<TradeTaskController.MarketTradeOffer> offers) {
        return TradeTaskController.findBestTrade(offers).map(plan -> List.of(
            new TradeStep(plan.buy().merchantId(), plan.buy().item(), plan.buy().buyPrice()),
            new TradeStep(plan.sell().merchantId(), plan.sell().item(), plan.sell().sellPrice())
        ));
    }

    void addNode(String villageName, BlockPos pos, int villagerCount) {
        String key = normalize(villageName);
        nodes.put(key, new NetworkNode(key, pos == null ? BlockPos.ORIGIN : pos, Math.max(0, villagerCount)));
        connections.putIfAbsent(key, Set.of());
    }

    List<String> getRoute(String from, String to) {
        String start = normalize(from);
        String end = normalize(to);
        if (!nodes.containsKey(start) || !nodes.containsKey(end)) {
            return List.of();
        }
        if (start.equals(end)) {
            return List.of(start);
        }
        return List.of(start, end).stream().limit(MAX_CHAIN_LENGTH).toList();
    }

    String getBestNetwork(List<String> villages) {
        return (villages == null ? List.<String>of() : villages).stream()
            .map(this::normalize)
            .filter(nodes::containsKey)
            .max(java.util.Comparator.comparingInt(village -> nodes.get(village).villagerCount()))
            .orElse("unknown");
    }

    int getNetworkSize() {
        return nodes.size();
    }

    double chainProfit(List<TradeStep> steps) {
        if (steps == null || steps.size() < 2) {
            return 0.0D;
        }
        int buy = steps.getFirst().price();
        int sell = steps.getLast().price();
        if (buy <= 0) {
            return 0.0D;
        }
        return ((double) Math.max(0, sell - buy)) / (double) buy;
    }

    List<String> getConnectedVillages(String village) {
        return connections.getOrDefault(normalize(village), Set.of()).stream().sorted().toList();
    }

    String emitCode(int nodesCount, int connectionsCount) {
        return "trade:network:nodes=" + Math.max(0, nodesCount) + ":connections=" + Math.max(0, connectionsCount);
    }

    String emitCode(List<TradeStep> steps) {
        int count = steps == null ? 0 : steps.size();
        String merchant = count > 0 ? steps.getFirst().merchantId() : "none";
        return "trade:network:steps=" + count + ":entry=" + merchant;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
