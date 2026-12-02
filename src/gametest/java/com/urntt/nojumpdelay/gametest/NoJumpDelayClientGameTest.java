package com.urntt.nojumpdelay.gametest;

import static com.urntt.nojumpdelay.gametest.GameTestSupport.bindKey;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.check;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.checkCooldownRemoved;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.checkVanillaCooldown;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.configure;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.isEnabled;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.isOneConfigEnabled;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.loadSavedConfig;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.placeLowCeiling;
import static com.urntt.nojumpdelay.gametest.GameTestSupport.unbindKey;

import com.urntt.nojumpdelay.NoJumpDelayClient;
import com.urntt.nojumpdelay.compat.OneConfigBridge;
import com.urntt.nojumpdelay.config.ConfigMode;
import com.urntt.nojumpdelay.config.NoJumpDelayConfigScreen;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import com.urntt.nojumpdelay.config.SceneRules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;

/**
 * Checks the feature, the toggle key in each configuration mode, the reset on world exit, and the settings key in
 * singleplayer worlds. {@code NoJumpDelayConfigScreenGameTest} covers the settings screen itself.
 */
@SuppressWarnings("UnstableApiUsage")
public final class NoJumpDelayClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		configure(context, config -> {
			// The reset rules only exist in custom mode.
			config.setMode(ConfigMode.CUSTOM);
			config.setEnabled(true);
			config.setSingleplayerDefault(true);
			config.setResetOnWorldExit(false);
			config.setResetOnGameExit(false);
		});
		KeyMapping toggleKey = bindKey(context, NoJumpDelayClient.TOGGLE_KEY_NAME, "key.keyboard.j");
		KeyMapping openSettingsKey = bindKey(context, NoJumpDelayClient.OPEN_SETTINGS_KEY_NAME, "key.keyboard.k");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			placeLowCeiling(context, singleplayer.getServer());

			checkCooldownRemoved(context, "in singleplayer with the mod enabled");

			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable the feature");
			check(!loadSavedConfig().enabled(), "disabled state should be saved to the config file");
			context.takeScreenshot("nojumpdelay-toggled-off");

			checkVanillaCooldown(context, "in singleplayer with the mod disabled");

			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(isEnabled(context), "toggle key should enable the feature again");
			check(loadSavedConfig().enabled(), "enabled state should be saved to the config file");

			checkKeysInOtherModes(context, toggleKey);

			context.getInput().pressKey(openSettingsKey);
			context.waitForScreen(NoJumpDelayConfigScreen.class);
			context.setScreen(() -> null);

			// Leave this world disabled to check the reset on world exit below.
			configure(context, config -> config.setResetOnWorldExit(true));
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable the feature before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(isEnabled(context), "reset on world exit should restore the singleplayer default");

			configure(context, config -> config.setResetOnWorldExit(false));
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable the feature before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(!isEnabled(context), "without reset on world exit the state should carry over");
		}

		configure(context, config -> {
			config.setEnabled(NoJumpDelayValues.DEFAULTS.enabled());
			config.setSingleplayerDefault(SceneRules.DEFAULTS.singleplayerDefault());
		});
		unbindKey(context, toggleKey);
		unbindKey(context, openSettingsKey);
	}

	/**
	 * In disabled mode the toggle key changes nothing, says so, and the jump cooldown stays. In OneConfig mode, when
	 * OneConfig is installed, the toggle key changes OneConfig's setting and leaves the custom one alone, and
	 * OneConfig's setting decides whether the cooldown is removed. Expects the custom setting to be on.
	 */
	private static void checkKeysInOtherModes(final ClientGameTestContext context, final KeyMapping toggleKey) {
		configure(context, config -> config.setMode(ConfigMode.DISABLED));
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isEnabled(context), "the toggle key should change nothing in disabled mode");
		context.takeScreenshot("nojumpdelay-toggle-unavailable");
		checkVanillaCooldown(context, "in singleplayer in disabled mode");
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));

		if (!OneConfigBridge.isAvailable()) {
			GameTestSupport.LOGGER.info("OneConfig is not installed, so the toggle key in OneConfig mode is not checked");
			return;
		}
		configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		boolean before = isOneConfigEnabled(context);
		check(!before, "OneConfig's toggle should be off by default");
		checkVanillaCooldown(context, "in singleplayer in OneConfig mode with OneConfig's toggle off");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isOneConfigEnabled(context), "in OneConfig mode the toggle key should change OneConfig's setting");
		check(isEnabled(context), "in OneConfig mode the toggle key should leave the custom setting alone");
		context.takeScreenshot("nojumpdelay-toggled-in-oneconfig");
		checkCooldownRemoved(context, "in singleplayer in OneConfig mode with OneConfig's toggle on");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!isOneConfigEnabled(context), "in OneConfig mode the toggle key should turn OneConfig's setting off again");
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}
}
