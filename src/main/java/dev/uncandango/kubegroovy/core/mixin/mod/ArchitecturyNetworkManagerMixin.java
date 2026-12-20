package dev.uncandango.kubegroovy.core.mixin.mod;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


/// Architectury sends directly through the player's connection. GameTest mock connections
/// have no negotiated payload channels.
@Pseudo
@Mixin(targets = "dev.architectury.networking.NetworkManager", remap = false)
public abstract class ArchitecturyNetworkManagerMixin {
	@Inject(method = "sendToPlayer(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
		at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private static void kgy$skipMockPlayerPayload(ServerPlayer player, CustomPacketPayload payload, CallbackInfo ci) {
		if ("test-mock-player".equals(player.getGameProfile().name())
			&& player.connection != null
			&& player.connection.getConnection().channel() instanceof EmbeddedChannel) {
			ci.cancel();
		}
	}
}