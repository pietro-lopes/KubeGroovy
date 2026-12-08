package dev.uncandango.kubegroovy.block.callback;

import dev.uncandango.kubegroovy.typings.Info;
import dev.uncandango.kubegroovy.script.annotations.HideFromGY;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public class BlockStateRotateCallback extends BlockStateModifyCallback {

	private final Rotation rotation;

	public BlockStateRotateCallback(BlockState state, Rotation rotation) {
		super(state);
		this.rotation = rotation;
	}

	@Info("Rotates the specified direction")
	public Direction rotate(Direction dir) {
		return rotation.rotate(dir);
	}

	@HideFromGY // Hide this overload from script dispatch to avoid ambiguity with the script-facing callback.
	@Override
	public BlockStateModifyCallback rotate(Rotation rotation) {
		throw new IllegalCallerException("Do not call this or you will get stuck in a loop!");
	}

	@Info("Get the Rotation that this block is being rotated by")
	public Rotation getRotation() {
		return rotation;
	}
}
