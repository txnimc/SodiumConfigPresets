# Sodium Config Presets

Config Presets adds presets to Sodium's video settings: save the settings you have as "low" or "high" (or anything you like) and switch between them with one click, instead of going through the menu option by option.

A plus button on the "Sodium" heading saves your current settings as a preset. Each preset becomes a button right under the heading: click it and all of its settings are applied. If you changed something that is in none of your presets, you are asked first, so nothing is lost by a stray click. The minus button puts the presets into delete mode, and a right click on a preset renames it.

A preset holds the settings that affect performance, from Sodium and from every mod that adds its options to Sodium's menu, and with Iris also whether shaders are on, which shader pack, and the pack's own settings. Things like GUI scale, brightness and fullscreen stay as they are when you switch. You can pick exactly which settings get saved with the gear button next to the minus.

Presets are plain files in `config/sodium_config_presets/presets`, so a modpack can ship its own. In the gear screen, each preset can be made the default for low-end, mid-range or high-end graphics cards: the first time the game starts on a computer, the preset for its graphics card is switched to, so players get sensible settings without touching the menu. The graphics card is judged from its name alone (built-in and laptop graphics rank lower than desktop cards), and the default is applied once, never over a player's own changes.

| Minecraft | Loaders |
|---|---|
| 26.4.1 | Fabric, NeoForge |
| 26.1.2 | Fabric, NeoForge |
| 1.21.1 | Fabric, NeoForge |
| 1.20.1 | Fabric (Sodium), Forge (Embeddium) |

On 1.20.1 the buttons are on the settings screen of [Sodium Options API](https://github.com/txnimc/SodiumOptionsAPI) 2.2.0 or newer, which brings the newer Sodium settings screen to Sodium 0.5 and Embeddium; Oculus takes the place of Iris on Forge.

## Building

Needs JDK 25 for Gradle (other JDKs are downloaded as needed).

```
./gradlew dist          # all jars into dist/
./gradlew :26.4.1-fabric:runClient
```
