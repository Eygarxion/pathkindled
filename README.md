<p align="center"><img src="docs/logo.png" width="256" alt="Pathkindled logo"></p>

# Pathkindled

A class-based RPG mod for Minecraft 1.21.1 on NeoForge. Pick a race and a class, learn skills, find better gear and grow strong enough to face an emperor who refuses to die.

The story, the bosses and the places are in the second mod, [The Undying Crown](https://github.com/Eygarxion/undying-crown). The two belong together and need each other.

[Changelog](CHANGELOG.md)

## In-game Screenshots

<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/races.jpg" alt="Choosing a race"><br>Choosing a race</td>
    <td width="50%"><img src="docs/screenshots/classes.jpg" alt="Choosing a class"><br>Choosing a class</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/screenshots/skill-tree.jpg" alt="The skill tree of the Mage"><br>The skill tree of the Mage</td>
    <td width="50%"><img src="docs/screenshots/ultimate-weapon.jpg" alt="An ultimate weapon and its own small tree"><br>An ultimate weapon and its own small tree</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/screenshots/meteor.jpg" alt="Mage: Meteor"><br>Mage: Meteor</td>
    <td width="50%"><img src="docs/screenshots/earthshaker.jpg" alt="Warrior: Earthshaker"><br>Warrior: Earthshaker</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/screenshots/guardian-angel.jpg" alt="Healer: Guardian Angel"><br>Healer: Guardian Angel</td>
    <td width="50%"><img src="docs/screenshots/army-of-the-dead.jpg" alt="Summoner: Army of the Dead"><br>Summoner: Army of the Dead</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/screenshots/cataclysm.jpg" alt="Barbarian: Cataclysm"><br>Barbarian: Cataclysm</td>
    <td width="50%"><img src="docs/screenshots/arrow-rain.jpg" alt="Archer: Arrow Rain"><br>Archer: Arrow Rain</td>
  </tr>
</table>

## Features

- 12 races: Human, Mountain Dwarf, Forest Elf, Orc, High Elf, Dark Elf, Goblin, Gnome, Half-Giant, Troll, Demon and Fairy. They differ in looks, size, food and traits, and seven of them have a power with a key of its own.
- 7 classes: Warrior, Barbarian, Archer, Mage, Assassin, Healer and Summoner. Each has three branches, nine abilities and a skill tree with 72 nodes.
- 60 levels. Everyone who took part in a kill gets experience, healers included.
- 19 kinds of weapons in six materials, from daggers and katanas to spell books and heavy crossbows. Every kind has its own ability.
- 20 ultimate weapons that level up with what they kill, have a small tree of their own and belong to whoever made them.
- 21 armor sets with set bonuses, rings and necklaces for every class, and 13 relics that only the bosses leave.
- Helpers for the Summoner: a spirit wolf, a bear, a skeleton archer and a whole army of the dead.
- Animations for every ability and weapon, also in first person.
- Its own health and mana bars, short hints for new players and settings for how much of the effects is drawn. Works with shader packs.
- English and Turkish.

## Requirements

| | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.200 or newer (built against 21.1.268) |
| [The Undying Crown](https://github.com/Eygarxion/undying-crown) | 1.0.0 or newer |
| [Better Combat](https://www.curseforge.com/minecraft/mc-mods/better-combat-by-daedelus) | 2.4 or newer, with playerAnimator and Cloth Config |
| [Pufferfish's Skills](https://www.curseforge.com/minecraft/mc-mods/puffish-skills) | 0.19 or newer |
| [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios) | 9.3 or newer |
| Java | 21 |

All of them are needed on the server and on the clients. [FTB Teams](https://www.curseforge.com/minecraft/mc-mods/ftb-teams-forge) is optional: the members of a party share experience and victories.

## Installation

The CurseForge app downloads the other mods by itself. By hand:

1. Install NeoForge 21.1.x for Minecraft 1.21.1.
2. Put this mod, The Undying Crown and the mods from the table into the `mods` folder.
3. Create a world. The game asks for a race and a class before anything else.

## Keys

| Key | |
|---|---|
| J | Skill tree, character page and ultimate weapon |
| G, H, X | First, second and ultimate ability of the class |
| V | Power of the race |
| Right click | Ability of the weapon (left click with bows and crossbows) |
| N | Quests and the order of the bosses, from The Undying Crown |

All keys can be changed in the controls menu.

## Settings

In game: *Mods* → *Pathkindled* → *Config*. Looks and hints are in `config/pathkindled-client.toml`. Experience, health and mana per level are in `config/pathkindled-server.toml`; a copy of it in the `serverconfig` folder of a world counts for that world alone.

The new looks of the vanilla weapons are a resource pack inside the mod. It can be switched off in the list of resource packs.

## Commands

Operators (permission level 2):

- `/pathkindled experience <players> <amount>`
- `/pathkindled debug info | setclass <class> | setrace <race> | setlevel <level> | addxp <amount> | setresource <amount> | clearclass | clearrace`

## Building

```
./gradlew build
```

ModDevGradle downloads Minecraft and NeoForge, the other mods come from CurseMaven. The jar is written to `build/libs/`. Java 21 is required.

## Reporting bugs

Open an issue here and attach `logs/latest.log`, please.

## Credits

Made with support from Claude (Anthropic), animations included. Some of the pictures were made with ChatGPT (OpenAI).

## License

All rights reserved, see [LICENSE](LICENSE).
