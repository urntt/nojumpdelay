# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+26.3`.

## [Unreleased]

## [1.2.1+26.4] - 2026-12-09

### Changed

- Update to Minecraft 26.4.
- **Open in OneConfig** on the configuration screen now opens OneConfig's mod list, where the mod's card holds its toggle, instead of the mod's empty page in OneConfig.

### Fixed

- In OneConfig mode, the mod's card in OneConfig now follows changes made with the toggle key. It used to show the old state until the game restarted.

## [1.2.0+26.3] - 2026-12-02

### Added

- Add a configuration mode as the first button of the configuration screen. **Disabled** keeps the jump cooldown and makes the toggle key change nothing, **Custom** uses the mod's own settings, and **OneConfig** uses the setting in OneConfig.
- Add optional [OneConfig](https://modrinth.com/mod/oneconfig) support. OneConfig manages the mod's toggle on its card, which is off by default. It has no defaults, reset rules, or multiplayer settings: once the mod is turned on there, it applies in singleplayer and on every server, and OneConfig profiles take the place of server lists. In OneConfig mode, the toggle key changes OneConfig's setting.

### Changed

- The mod is now off by default, and so are the singleplayer and server defaults. Settings from earlier versions are kept.
- Until a configuration mode is chosen, OneConfig mode applies when OneConfig is installed, and custom mode otherwise.
- The configuration screen shows the defaults, reset, and multiplayer settings two per row and only lets you change the settings in custom mode. In the other modes it shows the values that apply.
- The multiplayer mode's tooltip now warns that servers with anti-cheat may set you back, kick you, or ban you.
- New mod icon: a runner that takes off again as soon as it lands.

## [1.1.0+26.3] - 2026-10-02

### Added

- Add a configuration screen built from vanilla widgets, with separate defaults for singleplayer worlds and allowed servers, and options to reset to the default on world exit or game exit.
- Add multiplayer modes (disabled, whitelist, blacklist) and a server list screen for editing the addresses they use.
- Add an "Open nojumpdelay Settings" key binding, unbound by default, so the configuration screen is available without Mod Menu.

### Changed

- The mod is now disabled on multiplayer servers by default. To use it on a server, choose the whitelist or blacklist mode on the configuration screen. The toggle key no longer turns the mod on where the multiplayer mode rules it out.

## [1.0.0+26.3] - 2026-10-01

### Added

- Remove the local player's jump cooldown, so holding the jump key jumps again as soon as the player lands.
- Add a key binding, unbound by default, that toggles the feature and shows the new state on the action bar.
- Save whether the feature is enabled to `config/nojumpdelay.json`. The feature is enabled by default.
- Add a configuration screen for Mod Menu, which is optional.
- Add English and Simplified Chinese translations.
