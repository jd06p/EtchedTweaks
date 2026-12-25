package dev.karma.etchedtweaks.compat.etched;

import net.neoforged.neoforge.common.NeoForge;

/** Loaded only after both optional Sophisticated mods have been detected. */
public final class BackpackIntegration {
    private BackpackIntegration() {}
    public static void register() {
        NeoForge.EVENT_BUS.register(EtchedJukeboxSessions.class);
        com.mojang.logging.LogUtils.getLogger().info("Etched Tweaks: extended native Etched handler with optional backpack sessions.");
    }
}
