package dev.uncandango.kubegroovy.testmod.player;

import dev.uncandango.kubegroovy.testmod.TestRuntime;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

import static dev.uncandango.kubegroovy.testmod.GameAsserts.assertFired;

@ForEachTest(groups = "kubegroovy.player.event")
public class PlayerEventTests {
	@GameTest
	@EmptyTemplate
	@TestHolder(value = "direct_mock_player_payload", description = "Direct custom payloads are ignored for embedded GameTest players")
	@SuppressWarnings("removal")
	static void directMockPlayerPayload(final DynamicTest test) {
		test.onGameTest(helper -> {
			var player = helper.makeMockServerPlayerInLevel();
			try {
				player.connection.send(new DiscardedPayload(Identifier.fromNamespaceAndPath("testmod", "unnegotiated_payload")));
			} finally {
				helper.getLevel().getServer().getPlayerList().remove(player);
			}
			helper.succeed();
		});
	}

	@GameTest
	@EmptyTemplate(floor = true)
	@TestHolder(value = "player_tick", description = "KubeGroovy PlayerEvents.tick fires while a player ticks")
	static void playerTick(final DynamicTest test) {
		test.onGameTest(helper -> helper.startSequence(() -> helper.makeTickingMockServerPlayerInCorner(GameType.SURVIVAL))
			.thenExecute(() -> TestRuntime.clear("player.tick"))
			.thenIdle(2)
			.thenWaitUntil(() -> assertFired(helper, "player.tick"))
			.thenSucceed());
	}
}
