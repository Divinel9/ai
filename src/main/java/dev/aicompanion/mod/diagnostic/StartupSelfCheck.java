package dev.aicompanion.mod.diagnostic;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.DialogueGeneratorV2;
import dev.aicompanion.mod.observation.ObserverHub;
import dev.aicompanion.mod.skill.CommandIntentRouter;
import dev.aicompanion.mod.skill.DefaultSkillRegistry;
import dev.aicompanion.mod.skill.PromptSkillDescriptor;
import dev.aicompanion.mod.skill.RouteDescriptor;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillExecutorV2;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.TaskPlanner;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One-shot startup diagnostic that validates wiring between
 * registry, router, planner, dialogue, and executor.
 * <p>
 * Call {@link #run} once after all V2 components are constructed.
 * Results are logged; nothing is thrown.
 */
public final class StartupSelfCheck {

    private static final Logger LOG = AiCompanionMod.LOGGER;
    private static final String TAG = "[SELF-CHECK] ";

    private StartupSelfCheck() {}

    // ── Result counters ─────────────────────────────────────────────────────

    private enum Level { OK, WARN, ERROR }

    private static final class Results {
        int ok;
        int warn;
        int error;

        void record(Level level, String message) {
            switch (level) {
                case OK -> {
                    ok++;
                    LOG.info("{}\u2713 {}", TAG, message);
                }
                case WARN -> {
                    warn++;
                    LOG.warn("{}\u2717 [WARN] {}", TAG, message);
                }
                case ERROR -> {
                    error++;
                    LOG.error("{}\u2717 [ERROR] {}", TAG, message);
                }
            }
        }
    }

    // ── Public entry point ──────────────────────────────────────────────────

    public static void run(
            DefaultSkillRegistry registry,
            CommandIntentRouter router,
            TaskPlanner planner,
            DialogueGeneratorV2 dialogue,
            SkillExecutorV2 executor,
            ObserverHub observers) {

        Results r = new Results();

        LOG.info("{}═══════════════════════════════════", TAG);

        List<String> allNames = registry.allSkillNames();
        List<PromptSkillDescriptor> catalog = registry.promptCatalog();
        List<String> promptNames = registry.promptVisibleSkillNames();

        LOG.info("{}Registry: {} skills registered", TAG, allNames.size());
        LOG.info("{}Prompt catalog: {} skills visible", TAG, promptNames.size());

        // 1. Registry <-> Prompt catalog match
        checkCatalogMatch(registry, allNames, catalog, promptNames, r);

        // 2 & 3. Manifest existence and validity
        checkManifests(registry, allNames, r);

        // 4. Router skill names
        checkRouterSkillNames(registry, allNames, r);

        // 5. Speech template coverage
        checkSpeechTemplates(dialogue, allNames, r);

        LOG.info("{}═══════════════════════════════════", TAG);
        LOG.info("{}Result: {} OK / {} WARN / {} ERROR", TAG, r.ok, r.warn, r.error);
        LOG.info("{}═══════════════════════════════════", TAG);

        if (r.error > 0) {
            LOG.error("{}Startup self-check found {} error(s) — some skills may not work correctly!", TAG, r.error);
        }
    }

    // ── Check 1: Registry <-> Prompt catalog match ──────────────────────────

    private static void checkCatalogMatch(
            DefaultSkillRegistry registry,
            List<String> allNames,
            List<PromptSkillDescriptor> catalog,
            List<String> promptNames,
            Results r) {

        Set<String> allNamesSet = new HashSet<>(allNames);
        Set<String> catalogNames = new HashSet<>();
        for (PromptSkillDescriptor desc : catalog) {
            catalogNames.add(desc.name());
        }

        // Every catalog skill must exist in registry
        List<String> catalogNotInRegistry = new ArrayList<>();
        for (String name : catalogNames) {
            if (!allNamesSet.contains(name)) {
                catalogNotInRegistry.add(name);
            }
        }

        // Every promptVisible registry skill must be in catalog
        Set<String> promptVisibleSet = new HashSet<>(promptNames);
        List<String> registryNotInCatalog = new ArrayList<>();
        for (String name : promptVisibleSet) {
            if (!catalogNames.contains(name)) {
                registryNotInCatalog.add(name);
            }
        }

        if (catalogNotInRegistry.isEmpty() && registryNotInCatalog.isEmpty()) {
            r.record(Level.OK, "Registry <-> Prompt catalog match");
        } else {
            if (!catalogNotInRegistry.isEmpty()) {
                r.record(Level.ERROR, "Catalog references missing registry skills: " + catalogNotInRegistry);
            }
            if (!registryNotInCatalog.isEmpty()) {
                r.record(Level.ERROR, "PromptVisible skills missing from catalog: " + registryNotInCatalog);
            }
        }
    }

    // ── Check 2 & 3: Manifest existence and validity ────────────────────────

    private static void checkManifests(
            DefaultSkillRegistry registry,
            List<String> allNames,
            Results r) {

        List<String> nullManifests = new ArrayList<>();
        List<String> emptyControls = new ArrayList<>();
        List<String> badTimeout = new ArrayList<>();

        for (String name : allNames) {
            try {
                Skill skill = registry.create(name, new JsonObject());
                if (skill == null) {
                    nullManifests.add(name + " (create returned null)");
                    continue;
                }

                SkillManifest manifest = skill.manifest();
                if (manifest == null) {
                    nullManifests.add(name);
                    continue;
                }

                if (manifest.controls() == null || manifest.controls().isEmpty()) {
                    emptyControls.add(name);
                }
                if (manifest.timeoutTicks() <= 0) {
                    badTimeout.add(name);
                }
            } catch (Exception e) {
                nullManifests.add(name + " (exception: " + e.getMessage() + ")");
            }
        }

        if (nullManifests.isEmpty()) {
            r.record(Level.OK, "All skills have manifests");
        } else {
            r.record(Level.ERROR, "Null manifests: " + nullManifests);
        }

        if (emptyControls.isEmpty()) {
            r.record(Level.OK, "All manifests have controls");
        } else {
            r.record(Level.WARN, "Empty controls (using default lanes): " + emptyControls);
        }

        if (badTimeout.isEmpty()) {
            r.record(Level.OK, "All manifests have valid timeoutTicks");
        } else {
            r.record(Level.ERROR, "Invalid timeoutTicks (<= 0): " + badTimeout);
        }
    }

    // ── Check 4: Router skill names exist in registry ───────────────────────

    private static void checkRouterSkillNames(
            DefaultSkillRegistry registry,
            List<String> allNames,
            Results r) {

        Set<String> allNamesSet = new HashSet<>(allNames);
        List<RouteDescriptor> routes = registry.fastPathRoutes();
        List<String> missing = new ArrayList<>();

        for (RouteDescriptor route : routes) {
            if (!allNamesSet.contains(route.skillName())) {
                missing.add(route.skillName());
            }
        }

        if (missing.isEmpty()) {
            r.record(Level.OK, "All router routes reference valid skills (" + routes.size() + " routes)");
        } else {
            r.record(Level.ERROR, "Router references missing skills: " + missing);
        }
    }

    // ── Check 5: Speech template coverage ───────────────────────────────────

    private static void checkSpeechTemplates(
            DialogueGeneratorV2 dialogue,
            List<String> allNames,
            Results r) {

        // Check common speech keys that should have templates.
        // Convention: <skillName>.ack for each skill, plus system keys.
        List<String> systemKeys = List.of(
            "lifecycle.locked", "error.unknown_skill", "busy.ack",
            "stop.requires_cancel", "idle.comment",
            "morning.greet", "celebrate.success"
        );

        List<String> missingTemplates = new ArrayList<>();

        // Check system keys
        for (String key : systemKeys) {
            if (!hasTemplate(dialogue, key)) {
                missingTemplates.add(key);
            }
        }

        // Check skill ack keys: <skillName>.ack
        for (String name : allNames) {
            String ackKey = name + ".ack";
            if (!hasTemplate(dialogue, ackKey)) {
                // Also check shortened forms (e.g. "mine.ack" for "mine_block")
                String shortKey = name.contains("_")
                    ? name.substring(0, name.indexOf('_')) + ".ack"
                    : null;
                if (shortKey == null || !hasTemplate(dialogue, shortKey)) {
                    missingTemplates.add(ackKey);
                }
            }
        }

        if (missingTemplates.isEmpty()) {
            r.record(Level.OK, "All speech templates present");
        } else {
            r.record(Level.WARN, "Missing speech templates (will show raw key): " + missingTemplates);
        }
    }

    /**
     * Tests whether DialogueGeneratorV2 has a template for the given key
     * by creating a SpeechEnvelope and checking if the chat text equals the key
     * (meaning no template was found, so it fell back to the key itself).
     */
    private static boolean hasTemplate(DialogueGeneratorV2 dialogue, String key) {
        try {
            DialogueGeneratorV2.SpeechEnvelope envelope =
                DialogueGeneratorV2.SpeechEnvelope.template(key, java.util.UUID.randomUUID());
            // If chatText equals the key, no template was found
            return !key.equals(envelope.chatText());
        } catch (Exception e) {
            return false;
        }
    }
}
