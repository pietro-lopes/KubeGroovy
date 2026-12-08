package dev.uncandango.kubegroovy.block.callback;

import dev.uncandango.kubegroovy.typings.Info;
import dev.uncandango.kubegroovy.script.annotations.HideFromGY;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public class BlockStateMirrorCallback extends BlockStateModifyCallback {
	private final Mirror mirror;

	public BlockStateMirrorCallback(BlockState state, Mirror mirror) {
		super(state);
		this.mirror = mirror;

	}

	@Info("Mirrors the direction passed in")
	public Direction mirror(Direction dir) {
		return mirror.mirror(dir);
	}

	@HideFromGY // Hide this overload from script dispatch to avoid ambiguity with the script-facing callback.
	@Override
	public BlockStateModifyCallback mirror(Mirror mirror) {
		throw new IllegalCallerException("Do not call this or you will get stuck in a loop!");
	}

	@Info("Gets the rotation of the direction passed in relative to this mirror")
	public Rotation getRotation(Direction dir) {
		return mirror.getRotation(dir);
	}

	@Info("Gets the Mirror")
	public Mirror getMirror() {
		return mirror;
	}
}
