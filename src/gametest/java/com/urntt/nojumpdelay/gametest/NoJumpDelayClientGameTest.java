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

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.urntt.nojumpdelay.NoJumpDelayClient;
import com.urntt.nojumpdelay.compat.OneConfigBridge;
import com.urntt.nojumpdelay.config.ConfigMode;
import com.urntt.nojumpdelay.config.NoJumpDelayConfigScreen;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import com.urntt.nojumpdelay.config.SceneRules;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import org.jspecify.annotations.Nullable;

/**
 * Checks the feature, the toggle key in each configuration mode, the reset on world exit, and the settings key in
 * singleplayer worlds. {@code NoJumpDelayConfigScreenGameTest} covers the settings screen itself.
 */
@SuppressWarnings("UnstableApiUsage")
public final class NoJumpDelayClientGameTest implements FabricClientGameTest {
	/** Ticks to wait for OneConfig to write its file. */
	private static final int ONECONFIG_FILE_TIMEOUT_TICKS = 100;
	/** Ticks for OneConfig's screen to fade in before a screenshot. */
	private static final int ONECONFIG_SCREEN_TICKS = 20;
	/**
	 * The smallest share of the screenshot, in percent, that the name bar of the mod's card in OneConfig's mod list
	 * must cover. It covers about 0.65% of the 854 x 480 window.
	 */
	private static final double MIN_NAME_BAR_PERCENT = 0.3;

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
	 * OneConfig is installed, the toggle key changes OneConfig's setting and leaves the custom one alone, OneConfig's
	 * setting decides whether the cooldown is removed, and OneConfig's file and the mod's card in its mod list follow
	 * the change. Expects the custom setting to be on.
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
		// Before anything opens OneConfig's screen: closing it saves, which would hide a change that was never saved.
		checkOneConfigFile(context, true);
		context.takeScreenshot("nojumpdelay-toggled-in-oneconfig");
		checkCooldownRemoved(context, "in singleplayer in OneConfig mode with OneConfig's toggle on");
		Path cardOn = screenshotOneConfigModList(context, "nojumpdelay-oneconfig-card-on");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!isOneConfigEnabled(context), "in OneConfig mode the toggle key should turn OneConfig's setting off again");
		Path cardOff = screenshotOneConfigModList(context, "nojumpdelay-oneconfig-card-off");
		checkCardFollowsToggle(cardOn, cardOff);
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}

	/**
	 * Waits until OneConfig's file for the mod holds {@code enabled} as the main toggle. OneConfig writes its file
	 * only when it saves, so this fails if a change was never saved.
	 */
	private static void checkOneConfigFile(final ClientGameTestContext context, final boolean enabled) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(OneConfigBridge.CONFIG_FILE_NAME);
		for (int tick = 0; tick < ONECONFIG_FILE_TIMEOUT_TICKS; tick++) {
			if (Boolean.valueOf(enabled).equals(readOneConfigToggle(file))) {
				GameTestSupport.LOGGER.info("OneConfig's file holds {} = {}", OneConfigBridge.ENABLED_PROPERTY, enabled);
				return;
			}
			context.waitTick();
		}
		throw new AssertionError("OneConfig's file " + file + " should hold " + OneConfigBridge.ENABLED_PROPERTY + " = "
				+ enabled + ", but holds: " + readOrMissing(file));
	}

	/** The main toggle in OneConfig's file, or {@code null} if the file or the value is missing or unreadable. */
	private static @Nullable Boolean readOneConfigToggle(final Path file) {
		try {
			JsonElement value = JsonParser.parseString(Files.readString(file)).getAsJsonObject()
					.get(OneConfigBridge.ENABLED_PROPERTY);
			return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()
					? value.getAsBoolean()
					: null;
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	private static String readOrMissing(final Path file) {
		try {
			return Files.readString(file);
		} catch (IOException e) {
			return "(unreadable: " + e + ")";
		}
	}

	/**
	 * Opens OneConfig's mod list the way the settings screen's "Open in OneConfig" button does, takes a screenshot
	 * with the cursor in a corner, and closes it again.
	 */
	private static Path screenshotOneConfigModList(final ClientGameTestContext context, final String name) {
		context.runOnClient(client -> OneConfigBridge.openOneConfig());
		context.waitFor(client -> client.gui.screen() != null);
		context.waitTicks(ONECONFIG_SCREEN_TICKS);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
		Path screenshot = context.takeScreenshot(name);
		context.setScreen(() -> null);
		return screenshot;
	}

	/**
	 * Checks that the mod's card in OneConfig's mod list follows the toggle: its name bar is OneConfig's blue while the
	 * toggle is on and grey while it is off. Only pixels that are blue with the toggle on and grey with it off count,
	 * so whatever looks the same in both screenshots drops out. This depends on OneConfig's look: if it fails after a
	 * OneConfig update, start with the two screenshots.
	 */
	private static void checkCardFollowsToggle(final Path on, final Path off) {
		BufferedImage onImage = readImage(on);
		BufferedImage offImage = readImage(off);
		check(onImage.getWidth() == offImage.getWidth() && onImage.getHeight() == offImage.getHeight(),
				"the two screenshots of OneConfig's mod list should have the same size");
		int count = 0;
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = -1;
		int maxY = -1;
		for (int y = 0; y < onImage.getHeight(); y++) {
			for (int x = 0; x < onImage.getWidth(); x++) {
				if (isOneConfigBlue(onImage.getRGB(x, y)) && isOneConfigGrey(offImage.getRGB(x, y))) {
					count++;
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
			}
		}
		double percent = 100.0 * count / (onImage.getWidth() * onImage.getHeight());
		GameTestSupport.LOGGER.info("The card's name bar changed from blue to grey in {} pixels ({}%), x {}..{}, y {}..{}",
				count, String.format(Locale.ROOT, "%.2f", percent), minX, maxX, minY, maxY);
		check(percent >= MIN_NAME_BAR_PERCENT, "the mod's card in OneConfig's mod list should follow the toggle: only "
				+ String.format(Locale.ROOT, "%.2f", percent) + "% of the screenshot changed from blue to grey");
	}

	/** The blue of a toggle that is on, at OneConfig's default theme: about rgb(50, 81, 255). */
	private static boolean isOneConfigBlue(final int rgb) {
		int red = (rgb >> 16) & 0xFF;
		int blue = rgb & 0xFF;
		return blue > 200 && blue - red > 150;
	}

	/** The grey of a toggle that is off, at OneConfig's default theme: about rgb(51, 59, 71). */
	private static boolean isOneConfigGrey(final int rgb) {
		int red = (rgb >> 16) & 0xFF;
		int blue = rgb & 0xFF;
		return Math.abs(blue - red) < 40 && blue < 120;
	}

	private static BufferedImage readImage(final Path path) {
		try {
			BufferedImage image = ImageIO.read(path.toFile());
			check(image != null, "could not read " + path);
			return image;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
