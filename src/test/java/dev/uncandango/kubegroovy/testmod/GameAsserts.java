package dev.uncandango.kubegroovy.testmod;

import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;

import static org.assertj.core.api.Assertions.assertThat;


/// Convert AssertJ AssertionError failures to GameTestAssertException so the game-test framework reports and
/// retries them instead of allowing an Error to escape.
public final class GameAsserts {
	private GameAsserts() {
	}

	public static void assertj(Runnable assertions) {
		try {
			assertions.run();
		} catch (AssertionError error) {
			throw new GameTestAssertException(Component.literal(String.valueOf(error.getMessage())), 0);
		}
	}

	public static void assertj(GameTestHelper helper, Runnable assertions) {
		try {
			assertions.run();
		} catch (AssertionError error) {
			throw new GameTestAssertException(Component.literal(String.valueOf(error.getMessage())), (int) helper.getTick());
		}
	}

	public static void assertFired(GameTestHelper helper, String id) {
		assertj(helper, () -> assertThat(TestRuntime.passed(id)).as("%s should have fired", id).isTrue());
	}

	public static void assertCount(GameTestHelper helper, String id, int expected) {
		assertj(helper, () -> assertThat(TestRuntime.count(id)).as("%s fire count", id).isEqualTo(expected));
	}

	public static void assertVerified(GameTestHelper helper, String id) {
		assertj(helper, () -> TestRuntime.verify(id));
	}
}
