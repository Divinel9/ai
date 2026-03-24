package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MemoryCausalChain {
    private static final int MAX_CHAINS = 128;
    private static final int MAX_CHAIN_LENGTH = 10;
    private static final long CAUSAL_WINDOW_TICKS = 1200L;

    private final List<CausalChain> chains = new ArrayList<>();
    private final Map<String, List<CausalChain>> causeIndex = new HashMap<>();

    public CausalChain startChain(MemoryEvent cause) {
        try {
            CausalChain chain = new CausalChain(cause);
            chains.add(chain);
            indexCause(cause, chain);
            trimChains();
            return chain;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryCausalChain.startChain failed: {}", e.getMessage());
            return new CausalChain(cause);
        }
    }

    public boolean addEffect(CausalChain chain, MemoryEvent effect) {
        try {
            if (chain.events.size() >= MAX_CHAIN_LENGTH) {
                return false;
            }
            MemoryEvent last = chain.events.get(chain.events.size() - 1);
            long timeDiff = effect.gameTime() - last.gameTime();
            if (timeDiff < 0 || timeDiff > CAUSAL_WINDOW_TICKS) {
                return false;
            }
            chain.events.add(effect);
            return true;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryCausalChain.addEffect failed: {}", e.getMessage());
            return false;
        }
    }

    public List<CausalChain> findChainsByCause(String causeKeyword) {
        try {
            List<CausalChain> result = causeIndex.getOrDefault(causeKeyword.toLowerCase(), List.of());
            return new ArrayList<>(result);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryCausalChain.findChainsByCause failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<CausalChain> findChainsByOutcome(MemoryEventType outcomeType) {
        try {
            List<CausalChain> result = new ArrayList<>();
            for (CausalChain chain : chains) {
                if (!chain.events.isEmpty()) {
                    MemoryEvent lastEvent = chain.events.get(chain.events.size() - 1);
                    if (lastEvent.type() == outcomeType) {
                        result.add(chain);
                    }
                }
            }
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryCausalChain.findChainsByOutcome failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> extractLessons() {
        try {
            List<String> lessons = new ArrayList<>();
            for (CausalChain chain : chains) {
                if (chain.events.size() >= 2) {
                    MemoryEvent cause = chain.events.get(0);
                    MemoryEvent effect = chain.events.get(chain.events.size() - 1);
                    if (effect.type() == MemoryEventType.HAZARD || effect.importance() >= 7) {
                        lessons.add(cause.summary() + " -> " + effect.summary());
                    }
                }
            }
            return lessons;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryCausalChain.extractLessons failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<CausalChain> getNegativeChains() {
        try {
            List<CausalChain> negative = new ArrayList<>();
            for (CausalChain chain : chains) {
                if (!chain.events.isEmpty()) {
                    MemoryEvent last = chain.events.get(chain.events.size() - 1);
                    if (last.type() == MemoryEventType.HAZARD || last.importance() >= 8) {
                        negative.add(chain);
                    }
                }
            }
            return negative;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryCausalChain.getNegativeChains failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int chainCount() {
        return chains.size();
    }

    private void indexCause(MemoryEvent cause, CausalChain chain) {
        String[] words = cause.summary().toLowerCase().split("\\s+");
        for (String word : words) {
            if (word.length() > 2) {
                causeIndex.computeIfAbsent(word, k -> new ArrayList<>()).add(chain);
            }
        }
    }

    private void trimChains() {
        while (chains.size() > MAX_CHAINS) {
            CausalChain removed = chains.remove(0);
            for (List<CausalChain> indexed : causeIndex.values()) {
                indexed.remove(removed);
            }
        }
    }

    public static final class CausalChain {
        private final List<MemoryEvent> events = new ArrayList<>();

        CausalChain(MemoryEvent cause) {
            this.events.add(cause);
        }

        public List<MemoryEvent> getEvents() {
            return List.copyOf(events);
        }

        public MemoryEvent getCause() {
            return events.get(0);
        }

        public MemoryEvent getLatestEffect() {
            return events.get(events.size() - 1);
        }

        public int length() {
            return events.size();
        }

        public String describe() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < events.size(); i++) {
                if (i > 0) {
                    sb.append(" -> ");
                }
                sb.append(events.get(i).summary());
            }
            return sb.toString();
        }
    }
}
