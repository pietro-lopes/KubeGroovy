package dev.uncandango.kubegroovy.core.mixin;

import dev.uncandango.kubegroovy.core.ComponentKGY;
import dev.uncandango.kubegroovy.script.annotations.HideFromGY;
import dev.uncandango.kubegroovy.script.annotations.RemapPrefixForGY;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(MutableComponent.class)
@RemapPrefixForGY("kgy$")
public abstract class MutableComponentMixin implements ComponentKGY {

	
	// Hide the overload to avoid ambiguity; the text wrapper converts script strings to components.
	@HideFromGY
	@Shadow
	public abstract MutableComponent append(String string);
}
