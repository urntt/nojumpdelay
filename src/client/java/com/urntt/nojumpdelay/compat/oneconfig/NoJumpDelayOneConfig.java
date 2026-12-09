package com.urntt.nojumpdelay.compat.oneconfig;

import com.urntt.nojumpdelay.NoJumpDelayClient;
import com.urntt.nojumpdelay.compat.OneConfigBridge;
import com.urntt.nojumpdelay.config.EditableSettings;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import com.urntt.nojumpdelay.config.SceneRules;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;

/**
 * The settings OneConfig manages in OneConfig mode: the main toggle on the mod's card, off by default. There are no
 * defaults, reset rules, or multiplayer rules; OneConfig's profiles take their place, so once the toggle is on, the
 * jump cooldown is removed in singleplayer and on every server.
 */
public final class NoJumpDelayOneConfig extends Config implements EditableSettings {
	/** The mod icon, as named in {@code fabric.mod.json}, as a resource path for OneConfig's mod card. */
	private static final String ICON_PATH = "/assets/" + NoJumpDelayClient.MOD_ID + "/icon.png";

	/**
	 * The toggle on the mod's OneConfig card, which is the main toggle. Its name is
	 * {@link OneConfigBridge#ENABLED_PROPERTY}. Never assign it from outside OneConfig: see {@link #setEnabled}.
	 */
	@MasterToggle
	public boolean enabled = NoJumpDelayValues.ONECONFIG_DEFAULTS.enabled();

	public NoJumpDelayOneConfig() {
		super(OneConfigBridge.CONFIG_FILE_NAME, ICON_PATH, NoJumpDelayClient.MOD_ID, Category.UTILITY);
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	/**
	 * Changes the toggle through its property in OneConfig's config tree, which also updates the field. Assigning the
	 * field instead would leave the mod's card in OneConfig showing the old state until the game restarts. Setting the
	 * property does not write OneConfig's file until OneConfig saves for another reason, so save right away, as every
	 * setter of the mod's own configuration does.
	 */
	@Override
	public void setEnabled(final boolean enabled) {
		this.getTree().getProp(OneConfigBridge.ENABLED_PROPERTY).setAs(enabled);
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public @Nullable SceneRules sceneRules() {
		return NoJumpDelayValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
