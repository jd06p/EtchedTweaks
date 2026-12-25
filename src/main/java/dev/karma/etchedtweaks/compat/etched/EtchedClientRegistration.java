package dev.karma.etchedtweaks.compat.etched;

import dev.karma.etchedtweaks.EtchedTweaks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class EtchedClientRegistration {
    public static void register(IEventBus modBus) { modBus.addListener(EtchedClientRegistration::setup); }
    private static void setup(FMLClientSetupEvent event) {
        if (EtchedTweaks.backpacksAvailable())
            event.enqueueWork(() -> NeoForge.EVENT_BUS.register(EtchedJukeboxClient.class));
    }
}
