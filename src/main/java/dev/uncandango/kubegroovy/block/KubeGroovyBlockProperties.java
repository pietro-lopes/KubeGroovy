package dev.uncandango.kubegroovy.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Modifier;

public class KubeGroovyBlockProperties extends BlockBehaviour.Properties {
	public final BlockBuilder blockBuilder;

	public KubeGroovyBlockProperties(BlockBuilder blockBuilder, @Nullable Block copyPropertiesFrom) {
		super();
		this.blockBuilder = blockBuilder;

		if (copyPropertiesFrom != null) {
			
			// Copy block properties reflectively to avoid maintaining an access transformer for every field.

			try {
				var from = copyPropertiesFrom.properties();

				for (var field : BlockBehaviour.Properties.class.getDeclaredFields()) {
					if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isFinal(field.getModifiers())) {
						field.setAccessible(true);
						field.set(this, field.get(from));
					}
				}
			} catch (Exception ex) {
				ex.printStackTrace();
			}
		}
	}
}
