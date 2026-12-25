package dev.karma.etchedtweaks;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
import dev.karma.etchedtweaks.compat.etched.BackpackIntegration;
import dev.karma.etchedtweaks.compat.etched.EtchedJukeboxNetwork;

@Mod(EtchedTweaks.MOD_ID)
public final class EtchedTweaks {
    public static final String MOD_ID = "etchedtweaks";

    public EtchedTweaks(IEventBus modBus) {
        if (ModList.get().isLoaded("sophisticatedbackpacksetchedintegration"))
            throw new IllegalStateException("Etched Tweaks replaces the old standalone Etched integration; remove that JAR.");
        modBus.addListener(this::setup);
        if (backpacksAvailable()) modBus.addListener(EtchedJukeboxNetwork::register);
        if (FMLEnvironment.dist == Dist.CLIENT)
            dev.karma.etchedtweaks.compat.etched.EtchedClientRegistration.register(modBus);
    }

    public static boolean backpacksAvailable() {
        return ModList.get().isLoaded("sophisticatedbackpacks") && ModList.get().isLoaded("sophisticatedcore");
    }

    private void setup(FMLCommonSetupEvent event) {
        if (backpacksAvailable()) event.enqueueWork(BackpackIntegration::register);
        LogUtils.getLogger().info("Etched Tweaks SoundCloud fixes active; backpack session extension={}", backpacksAvailable());
    }
}
