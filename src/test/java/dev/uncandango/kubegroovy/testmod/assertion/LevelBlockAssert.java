package dev.uncandango.kubegroovy.testmod.assertion;

import dev.uncandango.kubegroovy.level.LevelBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import org.assertj.core.api.AbstractAssert;

public class LevelBlockAssert extends AbstractAssert<LevelBlockAssert, LevelBlock> {
	public LevelBlockAssert(LevelBlock actual) {
		super(actual, LevelBlockAssert.class);
	}

	public LevelBlockAssert hasId(String expected) {
		isNotNull();
		var id = BuiltInRegistries.BLOCK.getKey(actual.kgy$getBlock()).toString();

		if (!id.equals(expected)) {
			failWithMessage("Expected block id <%s> but was <%s>", expected, id);
		}

		return this;
	}

	public LevelBlockAssert hasProperty(String key, String value) {
		isNotNull();
		var actualValue = actual.getProperties().get(key);

		if (!value.equals(actualValue)) {
			failWithMessage("Expected block property <%s>=<%s> but was <%s>", key, value, actualValue);
		}

		return this;
	}
}
