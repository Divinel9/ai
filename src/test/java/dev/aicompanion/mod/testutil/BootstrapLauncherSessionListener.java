package dev.aicompanion.mod.testutil;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Ensures the Minecraft bootstrap (SharedConstants.createGameVersion() + Bootstrap.initialize())
 * runs before JUnit discovers or loads any test classes. This prevents NoClassDefFoundError /
 * ExceptionInInitializerError when test classes have static fields referencing Minecraft
 * registry types like EntityType, Blocks, Items, etc.
 *
 * Registered via META-INF/services/org.junit.platform.launcher.LauncherSessionListener.
 */
public class BootstrapLauncherSessionListener implements LauncherSessionListener {
    @Override
    public void launcherSessionOpened(LauncherSession session) {
        MinecraftBootstrapHelper.ensureBootstrapped();
    }
}
