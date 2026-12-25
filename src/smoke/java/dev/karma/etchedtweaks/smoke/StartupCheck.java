package dev.karma.etchedtweaks.smoke;

import dev.karma.etchedtweaks.EtchedTweaks;
import dev.karma.etchedtweaks.compat.etched.SoundCloudDuration;
import gg.moonflower.etched.common.sound.download.SoundCloudSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Enabled only by -Psmoke; absent from the delivered mod. */
@EventBusSubscriber(modid="etchedtweaks")
public final class StartupCheck {
    @SubscribeEvent public static void started(ServerStartedEvent event) throws Exception {
        var mods=ModList.get();
        String profile=System.getProperty("etchedtweaks.smoke.profile");
        boolean expectedBackpacks="backpacks".equals(profile), expectedCore=!"etched".equals(profile);
        if(mods.isLoaded("sophisticatedbackpacks")!=expectedBackpacks || mods.isLoaded("sophisticatedcore")!=expectedCore)
            throw new AssertionError("Incorrect optional runtime profile");
        requireVersion("neoforge","21.1.268"); requireVersion("etched","5.1.0");
        if(expectedCore) requireVersion("sophisticatedcore","1.5.52");
        if(expectedBackpacks) requireVersion("sophisticatedbackpacks","3.26.27");
        if(EtchedTweaks.backpacksAvailable()!=expectedBackpacks) throw new AssertionError("Optional gate mismatch");
        var source=new SoundCloudSource();
        if(!((Object)source instanceof SoundCloudDuration)) throw new AssertionError("SoundCloud mixin missing");
        if(!source.isValidUrl("https://ON.SoundCloud.com/test") || source.isValidUrl("https://notsoundcloud.com/test")
                || source.isValidUrl("https://bandcamp.com/test") || source.isValidUrl("https://cdn.discordapp.com/test.mp3"))
            throw new AssertionError("Provider boundary changed");
        Class.forName("gg.moonflower.etched.common.menu.EtchingMenu");
        if(expectedCore) BackpackCheck.nativeHandlerCount();
        if(expectedBackpacks) BackpackCheck.verify(event.getServer().overworld());
        System.out.println("ETCHED_TWEAKS_SMOKE_PASS profile="+profile+"; exact target mods loaded; SoundCloud hooks applied");
        event.getServer().execute(() -> event.getServer().halt(false));
    }
    private static void requireVersion(String id,String expected) {
        String actual=ModList.get().getModContainerById(id).orElseThrow().getModInfo().getVersion().toString();
        if(!actual.equals(expected)) throw new AssertionError(id+" expected "+expected+" got "+actual);
    }
}
