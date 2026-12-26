<div align="center">

<img src="docs/title.png" width="520" alt="HiSplash" />

**Customizable title screen splashes for Minecraft Fabric & Quilt**

[English](README.md) | [Русский](README.ru.md)

![Loaders](https://img.shields.io/badge/loaders-Fabric%20|%20Quilt-dbd0b4?style=flat-square)
![Minecraft](https://img.shields.io/badge/minecraft-1.20.1%20|%201.21.x%20|%2026.x-5b8731?style=flat-square)
![Client](https://img.shields.io/badge/side-client-4f9ec4?style=flat-square)
![License](https://img.shields.io/badge/license-All%20Rights%20Reserved-b06c1e?style=flat-square)

</div>

Manage custom `.txt` splash lists in a built-in editor with live preview, drag-and-drop import, one-click file toggles, custom colors, and click-to-change support. Works on the client with no required dependencies beyond Fabric Loader or Quilt Loader.

## Showcase

| Custom Splashes & Formatting | Click to Change |
| :---: | :---: |
| ![Custom Splashes](docs/custom.gif) | ![Click to Change](docs/click_cycle.gif) |

| Splash Color | Pulse Animation |
| :---: | :---: |
| ![Splash Color](docs/colors.gif) | ![Pulse Animation](docs/animation.gif) |

### Settings & Splash Editor

| Settings | Splash Editor |
| :---: | :---: |
| ![HiSplash settings](docs/settings.png) | ![HiSplash editor](docs/editor.png) |

## Features

- Built-in **Splash Editor**: create, edit, and delete `.txt` files right inside Minecraft with a live tilted preview
- Drag and drop `.txt` files straight into the editor window to import them into `config/hisplash/`
- Toggle any splash file **ON** or **OFF** with one click without deleting it from disk
- Format chips (`%player%`, `&a`-`&r`, `#hex`) that insert directly at the cursor position
- Switch between **Mixed**, **Custom**, and **Vanilla** splash sources (falls back to vanilla if no custom lines exist)
- Supports `#` comments, `&` formatting codes (`&0`-`&f`, `&l`, `&o`, `&n`, `&m`, `&r`), and `&#RRGGBB` hex colors
- Click the splash text on the title screen to immediately roll another one
- No-repeat shuffle mode, holiday splashes, `<NAME> IS YOU!`, default color picker, and pulse animation toggle
- In-game settings via optional **Mod Menu** + **YetAnotherConfigLib (YACL)** with animated previews
- English and Russian translations

## Downloads

| Minecraft | Fabric / Quilt JAR | Java |
| --- | --- | :---: |
| `26.4`, `26.4.1` | `hisplash-1.0.0+mc26.4.jar` | 25 |
| `26.3` | `hisplash-1.0.0+mc26.3.jar` | 25 |
| `26.2` | `hisplash-1.0.0+mc26.2.jar` | 25 |
| `26.1` to `26.1.2` | `hisplash-1.0.0+mc26.1.jar` | 25 |
| `1.21.11` | `hisplash-1.0.0+mc1.21.11.jar` | 21 |
| `1.21.4` | `hisplash-1.0.0+mc1.21.4.jar` | 21 |
| `1.21.1` | `hisplash-1.0.0+mc1.21.1.jar` | 21 |
| `1.20.1` | `hisplash-1.0.0+mc1.20.1.jar` | 17 |

- Get the matching JAR from **Releases**. No required dependencies beyond Fabric Loader or Quilt Loader.
- **Quilt**: loads the same JARs directly (`0.30.2+` for `1.20.1` to `26.3`; `0.31.0-beta.9+` for `26.4` and `26.4.1`).

## Settings

Open **Mod Menu -> HiSplash -> Configure** or edit `config/hisplash.json`:

| Option | Default | Description |
| --- | :---: | --- |
| `sourceMode` | `MIXED` | `MIXED`, `CUSTOM`, or `VANILLA` |
| `showHolidaySplashes` | `true` | Holiday messages on Christmas, New Year, and Halloween |
| `showPlayerNameSplash` | `true` | Rare `<NAME> IS YOU!` splash |
| `shuffleBag` | `true` | Show every splash once before repeating |
| `clickToCycle` | `true` | Click the splash text to swap to another one |
| `splashColor` | `#FFFF00` | Default splash text color |
| `pulseAnimation` | `true` | Classic bouncing pulse animation |
| `disabledFiles` | `[]` | File names kept in `config/hisplash/` while turned off |

Drop UTF-8 `.txt` files into `config/hisplash/` or directly onto the **Splash Editor** window (one splash per line; lines starting with `#` are ignored). Keyboard shortcuts in the editor: `Ctrl+Tab` / `Ctrl+PageUp`/`PageDown` switch files, `Ctrl+N` creates a file, `Ctrl+S` saves. Existing `splashFile` and `customSplashes` entries in older configs continue to work seamlessly.

## License

All Rights Reserved (Source-Available), see [LICENSE](LICENSE). Copyright (c) 2026 Ambar-Bochka Team.
