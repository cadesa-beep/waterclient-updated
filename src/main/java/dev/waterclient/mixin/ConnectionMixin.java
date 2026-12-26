package dev.waterclient.mixin;

import dev.waterclient.network.PacketPause;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V", at = @At("HEAD"), cancellable = true)
    private void waterclient$pauseOutgoing(Packet<?> packet, ChannelFutureListener listener, CallbackInfo ci) {
        if (PacketPause.hold(Minecraft.getInstance(), (Connection) (Object) this, packet, listener)) {
            ci.cancel();
        }
    }
}
