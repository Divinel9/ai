package dev.aicompanion.mod.gather;

final class UtilitySculkManager {
    String emitCode(int sensors, int shriekers, boolean stealth) {
        return "utility:sculk:sensors=" + Math.max(0, sensors)
            + ":shriekers=" + Math.max(0, shriekers)
            + ":stealth=" + stealth;
    }
}
