package dev.karma.etchedtweaks.compat.etched;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import java.util.UUID;

/** Typed, registry-aware play payloads. Registered only when both optional mods exist. */
public final class EtchedJukeboxNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").executesOn(HandlerThread.MAIN);
        registrar.playToClient(Playback.TYPE, Playback.CODEC, (message, context) -> {
            if (FMLEnvironment.dist == Dist.CLIENT) EtchedJukeboxClient.receive(message);
        });
        registrar.playToServer(Completed.TYPE, Completed.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer sender)
                EtchedJukeboxSessions.complete(sender, message.storage(), message.token());
        });
    }
    public record Completed(UUID storage, UUID token) implements CustomPacketPayload {
        public static final Type<Completed> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("etchedtweaks", "completed"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Completed> CODEC = StreamCodec.ofMember(
                (message, buffer) -> { buffer.writeUUID(message.storage); buffer.writeUUID(message.token); },
                buffer -> new Completed(buffer.readUUID(), buffer.readUUID()));
        @Override public Type<Completed> type() { return TYPE; }
    }
    public record Playback(UUID storage, UUID token, ItemStack disc, Vec3 position, int entityId) implements CustomPacketPayload {
        public static final Type<Playback> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("etchedtweaks", "playback"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Playback> CODEC = StreamCodec.ofMember(Playback::write, Playback::new);
        public Playback(RegistryFriendlyByteBuf buffer) {
            this(buffer.readUUID(), buffer.readUUID(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                    new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readInt());
        }
        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeUUID(storage); buffer.writeUUID(token); ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, disc);
            buffer.writeDouble(position.x); buffer.writeDouble(position.y); buffer.writeDouble(position.z); buffer.writeInt(entityId);
        }
        @Override public Type<Playback> type() { return TYPE; }
    }
}
