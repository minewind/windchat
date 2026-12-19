# Windfire

<img src="src/main/resources/assets/windfire/icon.png" width="96" align="right">

Key drop tracking for Minewind, as a [WindChat](https://github.com/minewind/windchat) addon. Windfire counts every key you open, logs what it gave you, and tells you in its own chat tab when something you're watching for drops.

## Requirements

- Minecraft 26.3
- [WindChat](https://github.com/minewind/windchat) 2.0
- [Fabric Loader](https://fabricmc.net/use/) 0.20 or newer, [Fabric API](https://modrinth.com/mod/fabric-api) and Java 25

Put the Windfire jar in your `mods` folder next to WindChat.

### Upgrading from 1.x

Your drop history and key counts in `config/windfire/` carry over. 2.0 doesn't need Cloth Config or YetAnotherConfigLib anymore. Its settings are now a page in WindChat's settings menu.

## Features

- **Key counts** for the Chaos, Jester, Tempest, Paradox, Dimensional, Inferno and Origin Midas Keys
- **Drop log**: every essence and every piece of gear, with its essences, souls and enchants, saved in `config/windfire/`
- **Windfire tab** in WindChat: drops you're watching for show there, with a ping
- **Watched essences**: for each key, pick the essences and tiers you want to hear about, like `III`, `III,IV,V` or `*` for any tier
- **Gear rules**: get told about gear that matches, like `netherite_chestplate 3 4 any mending` (item, minimum souls, maximum souls, soul type, enchants)
- **Stats**: open counts in the settings page, and drop rates with `/wloot stats`
- Drops are only logged when a key actually leaves your inventory, so nothing is guessed

Windfire finds drops three ways: from the item in the chat line's tooltip, from the key leaving your inventory a moment before, or from the item that shows up in your inventory when the line has no tooltip.

## Settings

Open WindChat's settings (Right Shift or `/wconfig`) and pick **Windfire**:

- **General**: turn tracking, notifications and the sound on or off
- **Keys**: turn each key on or off
- **Essences**: one folding list per key. Type the tiers to watch for each essence, or leave it blank to ignore it
- **Gear**: your gear rules
- **Stats**: how many of each key you've opened

## Commands

| Command | What it does |
| --- | --- |
| `/wloot keys` | How many of each key you've opened |
| `/wloot stats <key>` | Drop rates for a key: chaos, jester, tempest, paradox, dimensional, inferno or origin |
| `/wloot reload` | Read `config/windfire/loot_tracker.json` again after editing it by hand |
| `/wloot recount` | Rebuild the key counts from the drop log |
| `/wloot import` | Bring in drop files from very old versions (`chaos_midas_key_drops.txt` and the like) |

## Building

Put a WindChat jar in `libs/`, then:

```
./gradlew build        # the jar ends up in build/libs
./gradlew runClient    # starts Minecraft with WindChat and Windfire
```

Needs Java 25.

## License

MIT
