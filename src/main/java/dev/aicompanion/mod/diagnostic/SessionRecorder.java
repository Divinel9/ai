package dev.aicompanion.mod.diagnostic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.aicompanion.mod.AiCompanionMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Records every player command interaction as a JSON entry for offline replay testing.
 * <p>
 * Entries accumulate in memory and flush to {@code ai-companion-replays/replay-{date}.json}
 * on world save, exit, or when {@link #flush()} is called explicitly.
 * <p>
 * Thread-safe: record() may be called from async planner threads.
 */
public final class SessionRecorder {

    private static final String REPLAY_DIR = "ai-companion-replays";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // ── ReplayEntry ────────────────────────────────────────────────────────

    /**
     * A single recorded interaction.
     *
     * @param timestamp         System.currentTimeMillis() at record time
     * @param inputText         The player's raw chat/voice message
     * @param routeResult       FAST_PATH, PLANNER, or REJECT
     * @param routeSkill        Skill name for fast-path routes, empty otherwise
     * @param plannerRawResponse The raw JSON string from the LLM (null if fast-path)
     * @param planSkills        Skill names in the parsed plan (empty if fast-path)
     * @param speechEmitted     Speech text delivered to the player
     * @param speechSource      TEMPLATE, DIRECT, or LLM_PLAN
     * @param finalStatus       DISPATCHED (recorded at dispatch time; completion recorded separately)
     * @param failureCode       FailureCode if known, empty otherwise
     * @param failureCategory   ROUTING, CONTRACT, EXECUTION, or PRESENTATION
     * @param hotStateJson      Serialized HotState snapshot at record time
     * @param sharedTruthJson   Serialized SharedTruth snapshot at record time
     */
    public record ReplayEntry(
        long timestamp,
        String inputText,
        String routeResult,
        String routeSkill,
        String plannerRawResponse,
        List<String> planSkills,
        String speechEmitted,
        String speechSource,
        String finalStatus,
        String failureCode,
        String failureCategory,
        String hotStateJson,
        String sharedTruthJson
    ) {}

    // ── State ──────────────────────────────────────────────────────────────

    private final List<ReplayEntry> buffer = Collections.synchronizedList(new ArrayList<>());

    // ── Public API ─────────────────────────────────────────────────────────

    /**
     * Records a replay entry. Thread-safe.
     */
    public void record(ReplayEntry entry) {
        if (entry == null) return;
        buffer.add(entry);
        AiCompanionMod.LOGGER.debug("[SESSION-RECORDER] Recorded entry: input=\"{}\" route={}",
            entry.inputText(), entry.routeResult());
    }

    /**
     * Writes all accumulated entries to the replay file and clears the buffer.
     * Safe to call multiple times; only writes if there are entries.
     */
    public void flush() {
        if (buffer.isEmpty()) return;

        List<ReplayEntry> snapshot;
        synchronized (buffer) {
            snapshot = new ArrayList<>(buffer);
            buffer.clear();
        }

        try {
            Path dir = Path.of(REPLAY_DIR);
            Files.createDirectories(dir);

            String filename = "replay-" + LocalDate.now().format(DATE_FMT) + ".json";
            Path file = dir.resolve(filename);

            // Append: read existing entries if file exists, merge, rewrite
            List<ReplayEntry> allEntries = new ArrayList<>();
            if (Files.exists(file)) {
                try {
                    String existing = Files.readString(file);
                    ReplayEntry[] parsed = GSON.fromJson(existing, ReplayEntry[].class);
                    if (parsed != null) {
                        Collections.addAll(allEntries, parsed);
                    }
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.warn("[SESSION-RECORDER] Failed to read existing replay file, overwriting: {}",
                        e.getMessage());
                }
            }
            allEntries.addAll(snapshot);

            String json = GSON.toJson(allEntries);
            Files.writeString(file, json, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            AiCompanionMod.LOGGER.info("[SESSION-RECORDER] Flushed {} entries to {}", snapshot.size(), file);

        } catch (IOException e) {
            AiCompanionMod.LOGGER.error("[SESSION-RECORDER] Failed to flush replay entries", e);
            // Re-add entries to buffer so they aren't lost
            synchronized (buffer) {
                buffer.addAll(0, snapshot);
            }
        }
    }

    /**
     * Updates the finalStatus of the most recently recorded entry.
     * Called when a skill execution completes to replace the "DISPATCHED" placeholder.
     * Thread-safe.
     *
     * @param finalStatus the actual outcome status (e.g. "SUCCESS", "FAILED")
     */
    public void updateLastEntryStatus(String finalStatus) {
        if (finalStatus == null) return;
        synchronized (buffer) {
            if (buffer.isEmpty()) return;
            int lastIdx = buffer.size() - 1;
            ReplayEntry old = buffer.get(lastIdx);
            ReplayEntry updated = new ReplayEntry(
                old.timestamp(),
                old.inputText(),
                old.routeResult(),
                old.routeSkill(),
                old.plannerRawResponse(),
                old.planSkills(),
                old.speechEmitted(),
                old.speechSource(),
                finalStatus,
                old.failureCode(),
                old.failureCategory(),
                old.hotStateJson(),
                old.sharedTruthJson()
            );
            buffer.set(lastIdx, updated);
        }
        AiCompanionMod.LOGGER.debug("[SESSION-RECORDER] Updated last entry finalStatus to {}", finalStatus);
    }

    /**
     * Returns the current number of buffered (unflushed) entries.
     */
    public int bufferedCount() {
        return buffer.size();
    }
}
