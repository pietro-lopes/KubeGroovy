package dev.uncandango.kubegroovy.core.mixin;

import dev.uncandango.kubegroovy.block.BlockPickedKubeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.extensions.IBlockStateExtension;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IBlockStateExtension.class)
public interface IBlockStateExtensionMixin {
	@SuppressWarnings("DataFlowIssue")
	@Shadow
	private BlockState self() {
		return null;
	}

	@Inject(method = "getCloneItemStack", at = @At("HEAD"), cancellable = true)
	private void kgy$getCloneItemStack(BlockPos pos, LevelReader level, boolean includeData, @Nullable Player player, CallbackInfoReturnable<ItemStack> cir) {
		// Some blocks ask another state for its clone stack without a player (Ex Deorum's infested leaves
		// pass null when delegating to the leaves they mimic). BlockEvents.picked is a player event, so skip it.
		if (player == null) {
			return;
		}

		BlockHitResult hit;
		if (level instanceof Level actualLevel) {
			double reach = player.blockInteractionRange();
			hit = actualLevel.clip(new ClipContext(
				player.getEyePosition(),
				player.getEyePosition().add(player.getLookAngle().scale(reach)),
				ClipContext.Block.OUTLINE,
				ClipContext.Fluid.NONE,
				player
			));
		} else {
			hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		}

		var override = BlockPickedKubeEvent.handle(self(), hit, level, pos, player);
		if (override != null) {
			cir.setReturnValue(override);
		}
	}
}
