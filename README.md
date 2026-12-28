<img src="src/main/resources/assets/gather-list/icon.png" width="96" align="right" alt="">

# Gather List

A shopping list for builders: say what you need and watch it count up while you collect.

![Screenshot](docs/screenshot.png)

## What it does

- Type `64 oak planks`, `3s stone` (three stacks) or `2k glass` and click the item.
- The list stays on screen and counts what you carry, including what is inside shulker boxes and bundles.
- Finished lines turn green, and a small sound tells you.
- Add what you hold in your hand with one button.
- Every world and server has its own list.

## Keys

| Key | What it does |
|---|---|
| B | Open the list |
| not set | Show or hide the list on screen |

Every key can be changed in Options > Controls.

## Good to know

- Client side only, works on any server.
- It counts what you carry, not what is in chests.
- Click a line in the list to change its amount.
- English and Turkish.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the jar from [Releases](https://github.com/wKerem-tech/gather-list/releases) in your `mods` folder.

## Build

`./gradlew build` needs Java 25 for Gradle and Java 21 for the mod, and puts the jar in `build/libs`. `./gradlew runClientGameTest` starts the real game and plays through the mod; the same test runs on every push.

## License

[MIT](LICENSE). The code was written with [Claude Code](https://claude.com/claude-code).
