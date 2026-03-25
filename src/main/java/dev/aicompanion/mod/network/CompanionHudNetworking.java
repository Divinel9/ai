package dev.aicompanion.mod.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Registers the companion developer HUD payload type.
 * Called from mod initialization.
 */
public final class CompanionHudNetworking {

    private CompanionHudNetworking() {}

    /**
     * Registers the S2C HUD payload type on the server side.
     */
    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(CompanionHudPayload.ID, CompanionHudPayload.CODEC);
    }
}
