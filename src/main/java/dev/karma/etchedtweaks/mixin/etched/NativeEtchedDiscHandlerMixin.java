package dev.karma.etchedtweaks.mixin.etched;

import dev.karma.etchedtweaks.compat.etched.EtchedJukeboxSessions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.UUID;

/** Extends Etched's one native component-aware handler instead of registering a competing adapter. */
@Pseudo
@Mixin(targets="gg.moonflower.etched.core.compat.EtchedDiscHandler", remap=false)
public abstract class NativeEtchedDiscHandlerMixin {
    @Inject(method="playDisc(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/util/UUID;Lnet/minecraft/world/item/ItemStack;Ljava/lang/Runnable;)V", at=@At("HEAD"), cancellable=true)
    private void etchedtweaks$block(ServerLevel level, BlockPos pos, UUID storage, ItemStack disc, Runnable callback, CallbackInfo ci) {
        EtchedJukeboxSessions.start(level, Vec3.atCenterOf(pos), storage, disc, -1, callback);
        ci.cancel();
    }
    @Inject(method="playDisc(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Ljava/util/UUID;Lnet/minecraft/world/item/ItemStack;ILjava/lang/Runnable;)V", at=@At("HEAD"), cancellable=true)
    private void etchedtweaks$entity(ServerLevel level, Vec3 pos, UUID storage, ItemStack disc, int entity, Runnable callback, CallbackInfo ci) {
        EtchedJukeboxSessions.start(level, pos, storage, disc, entity, callback);
        ci.cancel();
    }
}
