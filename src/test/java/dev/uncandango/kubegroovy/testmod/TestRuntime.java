package dev.uncandango.kubegroovy.testmod;

import dev.uncandango.kubegroovy.color.KubeColor;
import dev.uncandango.kubegroovy.entity.KubeEntityEvent;
import dev.uncandango.kubegroovy.level.LevelBlock;
import dev.uncandango.kubegroovy.script.annotations.RemapForGY;
import dev.uncandango.kubegroovy.testmod.assertion.KubeEntityEventAssert;
import dev.uncandango.kubegroovy.testmod.assertion.LevelBlockAssert;
import dev.uncandango.kubegroovy.util.Tristate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import org.assertj.core.api.AbstractBooleanAssert;
import org.assertj.core.api.AbstractDoubleAssert;
import org.assertj.core.api.AbstractIntegerAssert;
import org.assertj.core.api.AbstractStringAssert;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.IterableAssert;
import org.assertj.core.api.ObjectAssert;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;


/// Count script markers independently so concurrent tests clear only their own state. Preserve startup markers
/// across clears and capture script assertion failures for rethrow on the game-test thread.
public class TestRuntime {
	private static final Map<String, Integer> COUNTS = new ConcurrentHashMap<>();
	private static final Set<String> STARTUP = ConcurrentHashMap.newKeySet();
	private static final Map<String, AssertionError> FAILURES = new ConcurrentHashMap<>();

	public static void pass(String id) {
		COUNTS.merge(id, 1, Integer::sum);
	}

	public static boolean passed(String id) {
		return COUNTS.containsKey(id);
	}

	public static int count(String id) {
		return COUNTS.getOrDefault(id, 0);
	}

	public static void clear(String... ids) {
		for (var id : ids) {
			COUNTS.remove(id);
			FAILURES.remove(id);
		}
	}

	public static void passStartup(String id) {
		STARTUP.add(id);
	}

	public static boolean passedStartup(String id) {
		return STARTUP.contains(id);
	}

	public static Map<String, Integer> snapshotCounts() {
		return Map.copyOf(COUNTS);
	}

	public static Map<String, String> snapshotFailures() {
		var out = new HashMap<String, String>();
		FAILURES.forEach((id, error) -> out.put(id, String.valueOf(error.getMessage())));
		return Map.copyOf(out);
	}

	public static Set<String> snapshotStartup() {
		return Set.copyOf(STARTUP);
	}

	
	/// Capture script assertion failures for verify(), including wrapped Groovy failures and load-time errors that
	/// would otherwise abort fixture loading.
	public static void check(String id, Runnable assertions) {
		pass(id);

		try {
			assertions.run();
		} catch (Throwable error) {
			FAILURES.put(id, asAssertionError(id, error));
		}
	}

	private static AssertionError asAssertionError(String id, Throwable error) {
		for (var current = error; current != null; current = current.getCause()) {
			if (current instanceof AssertionError assertionError) {
				return new AssertionError("[" + id + "] " + assertionError.getMessage(), assertionError);
			}

			if (current.getCause() == current) {
				break;
			}
		}

		return new AssertionError("[" + id + "] " + error.toString(), error);
	}

	
	/// Re-throws any assertion failure captured under {@code id}, so the game test fails on its own
	/// thread with AssertJ's message instead of merely timing out.
	public static void verify(String id) {
		var error = FAILURES.get(id);

		if (error != null) {
			throw error;
		}
	}

	public static void assertDefined(String label, @Nullable Object value) {
		if (value == null) {
			throw new AssertionError("Expected '" + label + "' to be defined but was: " + value);
		}
	}

	public static AbstractStringAssert<?> assertThat(String actual) {
		return Assertions.assertThat(actual);
	}

	public static AbstractBooleanAssert<?> assertThat(boolean actual) {
		return Assertions.assertThat(actual);
	}

	public static AbstractDoubleAssert<?> assertThat(double actual) {
		return Assertions.assertThat(actual);
	}

	public static AbstractIntegerAssert<?> assertThat(int actual) {
		return Assertions.assertThat(actual);
	}

	public static KubeEntityEventAssert assertThat(KubeEntityEvent actual) {
		return new KubeEntityEventAssert(actual);
	}

	public static LevelBlockAssert assertThat(LevelBlock actual) {
		return new LevelBlockAssert(actual);
	}

	public static <T> IterableAssert<T> assertThat(Iterable<? extends T> actual) {
		return Assertions.assertThat(actual);
	}

	public static ObjectAssert<Object> assertThat(@Nullable Object actual) {
		return Assertions.assertThat(actual);
	}


	public static Vec3 asVec3(Vec3 value) {
		return value;
	}

	public static BlockPos asBlockPos(BlockPos value) {
		return value;
	}

	public static ItemStack asItemStack(ItemStack value) {
		return value;
	}

	public static MutableComponent asComponent(MutableComponent value) {
		return value;
	}

	public static CompoundTag asCompoundTag(CompoundTag value) {
		return value;
	}

	public static KubeColor asColor(KubeColor value) {
		return value;
	}

	public static Identifier asId(Identifier value) {
		return value;
	}

	public static UUID asUUID(UUID value) {
		return value;
	}

	public static Tristate asTristate(Tristate value) {
		return value;
	}

	public static Duration asDuration(Duration value) {
		return value;
	}

	public static Pattern asPattern(Pattern value) {
		return value;
	}

	public static IntProvider asIntProvider(IntProvider value) {
		return value;
	}

	public static MapColor asMapColor(MapColor value) {
		return value;
	}

	public static String nestedComponentText(List<List<Component>> values) {
		return values.getFirst().getFirst().getString();
	}

	@RemapForGY("wrappedComponentMapText")
	public static String componentMapText(Map<Component, List<Component>> values) {
		var entry = values.entrySet().iterator().next();
		return entry.getKey().getString() + ":" + entry.getValue().getFirst().getString();
	}

	public static String componentSetText(Set<Component> values) {
		return values.iterator().next().getString();
	}

}
