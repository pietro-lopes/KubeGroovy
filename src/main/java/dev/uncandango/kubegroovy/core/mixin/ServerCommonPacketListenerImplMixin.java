package dev.uncandango.kubegroovy.core.mixin;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


/// GameTest mock connections have no negotiated payload channels. Drop custom payloads before
/// NeoForge validates direct sends to those connections.
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerImplMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
		at = @At("HEAD"), cancellable = true)
	private void kgy$skipMockPayload(Packet<?> packet, @Nullable ChannelFutureListener completion, CallbackInfo ci) {
		if (packet instanceof ClientboundCustomPayloadPacket
			&& (Object) this instanceof ServerGamePacketListenerImpl listener
			&& "test-mock-player".equals(listener.getPlayer().getGameProfile().name())
			&& listener.getConnection().channel() instanceof EmbeddedChannel) {
			ci.cancel();
		}
	}
}