package dev.karma.etchedtweaks.smoke;

import dev.karma.etchedtweaks.compat.etched.*;
import dev.karma.etchedtweaks.mixin.etched.StorageSoundAccessor;
import gg.moonflower.etched.api.record.PlayableRecord;
import gg.moonflower.etched.api.record.TrackData;
import gg.moonflower.etched.common.component.MusicTrackComponent;
import gg.moonflower.etched.core.registry.EtchedComponents;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.DiscHandlerRegistry;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.ServerStorageSoundHandler;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

final class BackpackCheck {
    static void nativeHandlerCount() {
        long count=DiscHandlerRegistry.getHandlers().stream().filter(h -> h.getClass().getName().equals("gg.moonflower.etched.core.compat.EtchedDiscHandler")).count();
        if(count!=1) throw new AssertionError("Expected one native handler, got "+count);
    }
    private static void check(boolean condition,String message) {if(!condition)throw new AssertionError(message);}
    static void verify(ServerLevel level) throws Exception {
        ItemStack disc=new ItemStack(Items.PAPER);
        disc.set(EtchedComponents.MUSIC.get(), new MusicTrackComponent(List.of(
                new TrackData("https://example.invalid/one.mp3","Test",Component.literal("One")),
                new TrackData("https://example.invalid/two.mp3","Test",Component.literal("Two")))));
        var handler=DiscHandlerRegistry.findHandler(disc).orElseThrow();
        check(handler.getClass().getName().equals("gg.moonflower.etched.core.compat.EtchedDiscHandler"),"Competing handler");
        check(handler.getMusicLengthInTicks(disc,level).isEmpty(),"Guessed duration returned");
        var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());
        UUID storage=UUID.randomUUID(), token=UUID.randomUUID();
        try {
            var packet=new EtchedJukeboxNetwork.Playback(storage,token,disc,new Vec3(1,2,3),42);
            EtchedJukeboxNetwork.Playback.CODEC.encode(buffer,packet);
            var decoded=EtchedJukeboxNetwork.Playback.CODEC.decode(buffer);
            check(decoded.storage().equals(storage)&&decoded.token().equals(token)&&decoded.entityId()==42&&decoded.position().equals(packet.position()),"Payload identity/position changed");
            check(PlayableRecord.getTracks(level.registryAccess(),decoded.disc()).size()==2,"Multi-track components lost in payload");
            buffer.clear();
            EtchedJukeboxNetwork.Playback.CODEC.encode(buffer,new EtchedJukeboxNetwork.Playback(storage,token,ItemStack.EMPTY,Vec3.ZERO,-1));
            check(EtchedJukeboxNetwork.Playback.CODEC.decode(buffer).disc().isEmpty(),"Stop packet stack changed");
            buffer.clear();
            var completion=new EtchedJukeboxNetwork.Completed(storage,token);
            EtchedJukeboxNetwork.Completed.CODEC.encode(buffer,completion);
            check(completion.equals(EtchedJukeboxNetwork.Completed.CODEC.decode(buffer)),"Completion payload changed");
        } finally {buffer.release();}
        AtomicInteger callbacks=new AtomicInteger();
        handler.playDisc(level,BlockPos.ZERO,storage,disc,callbacks::incrementAndGet);
        var field=EtchedJukeboxSessions.class.getDeclaredField("SESSIONS");field.setAccessible(true);
        Map<?,?> sessions=(Map<?,?>)field.get(null);
        check(sessions.containsKey(storage),"Native handler mixin did not route to sessions");
        Object session=sessions.get(storage);
        var callback=session.getClass().getDeclaredField("completion");callback.setAccessible(true);
        check(callback.get(session) instanceof Runnable,"Session does not strongly own completion");
        EtchedJukeboxSessions.complete(null,storage,token);
        check(callbacks.get()==0,"Unauthenticated completion accepted");
        StorageSoundAccessor.etchedtweaks$finish(level,storage,true);
        StorageSoundAccessor.etchedtweaks$finish(level,storage,true);
        check(callbacks.get()==1&&!sessions.containsKey(storage),"Native completion did not retire exactly once");
        handler.playDisc(level,BlockPos.ZERO,storage,disc,callbacks::incrementAndGet);
        ServerStorageSoundHandler.stopPlayingDisc(level,Vec3.ZERO,storage);
        check(callbacks.get()==1&&!sessions.containsKey(storage),"Manual stop advanced or leaked session");
        handler.playDisc(level,BlockPos.ZERO,storage,disc,callbacks::incrementAndGet);
        handler.playDisc(level,BlockPos.ZERO,UUID.randomUUID(),disc,callbacks::incrementAndGet);
        EtchedJukeboxSessions.stopped(null);
        check(sessions.isEmpty()&&callbacks.get()==1,"Two-session shutdown failed");
        System.out.println("PASS: one native handler; component payload round-trips; session routing; strong callback; native completion once; manual stop; two-session cleanup.");
    }
}
