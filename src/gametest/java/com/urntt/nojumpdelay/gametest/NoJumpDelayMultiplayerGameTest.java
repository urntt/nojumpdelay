package com.urntt.nojumpdelay.gametest;

import static com.urntt.nojumpdelay.gametest.GameTestSupport.bindKey;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.check;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.checkCooldownRemoved;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.checkVanillaCooldown;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.configure;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.isEnabled;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.isOneConfigEnabled;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.placeLowCeiling;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.unbindKey;

import com.urntt.nojumpdelay.NoJumpDelayClient;
import com.urntt.nojumpdelay.Scene;
import com.urntt.nojumpdelay.compat.OneConfigBridge;
import com.urntt.nojumpdelay.config.ConfigMode;
import com.urntt.nojumpdelay.config.MultiplayerMode;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.KeyMapping;

/**
 * Checks the multiplayer modes on a local dedicated server, which the client reaches as {@code localhost}, and, when
 * OneConfig is installed, that OneConfig mode has no multiplayer rules.
 */
@SuppressWarnings("UnstableApiUsage")
public final class NoJumpDelayMultiplayerGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		configure(context, config -> {
			// The multiplayer rules only exist in custom mode.
			config.setMode(ConfigMode.CUSTOM);
			config.setEnabled(true);
			config.setMultiplayerDefault(true);
			config.setResetOnWorldExit(false);
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(List.of());
		});
		KeyMapping toggleKey = bindKey(context, NoJumpDelayClient.TOGGLE_KEY_NAME, "key.keyboard.j");

		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
				TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			placeLowCeiling(context, server);
			Scene scene = context.computeOnClient(client -> NoJumpDelayClient.controller().scene());
			GameTestSupport.LOGGER.info("Connected to {}", scene);
			check(scene instanceof Scene.Multiplayer, "a dedicated server should count as multiplayer, got " + scene);

			checkVanillaCooldown(context, "on a server with multiplayer disabled");
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(isEnabled(context), "a blocked toggle should leave the state unchanged");
			context.takeScreenshot("nojumpdelay-blocked-on-server");

			configure(context, config -> {
				config.setServers(List.of("localhost"));
				config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			});
			checkCooldownRemoved(context, "on a whitelisted server");

			configure(context, config -> config.setMultiplayerMode(MultiplayerMode.BLACKLIST));
			checkVanillaCooldown(context, "on a blacklisted server");

			checkOneConfigMode(context, toggleKey);
		}

		configure(context, config -> {
			config.setEnabled(NoJumpDelayValues.DEFAULTS.enabled());
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(List.of());
		});
		unbindKey(context, toggleKey);
	}

	/**
	 * OneConfig mode has no multiplayer rules, so once its toggle is on, the cooldown is removed even on a server the
	 * custom rules rule out. Expects to run on such a server.
	 */
	private static void checkOneConfigMode(final ClientGameTestContext context, final KeyMapping toggleKey) {
		if (!OneConfigBridge.isAvailable()) {
			GameTestSupport.LOGGER.info("OneConfig is not installed, so OneConfig mode is not checked on a server");
			return;
		}
		configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		check(!isOneConfigEnabled(context), "OneConfig's toggle should be off before the server check");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isOneConfigEnabled(context), "in OneConfig mode the toggle key should work on any server");
		checkCooldownRemoved(context, "on a server in OneConfig mode");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!isOneConfigEnabled(context), "in OneConfig mode the toggle key should turn OneConfig's setting off again");
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}
}
