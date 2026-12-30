# Mounts Fenix

[![English](https://img.shields.io/badge/English-1f6feb?style=for-the-badge)](README.md)
[![Mudar para português](https://img.shields.io/badge/Portugu%C3%AAs-30363d?style=for-the-badge)](README.pt-BR.md)

A Paper 1.21.4 plugin that makes mounts float, adds five mythic saddles, two horse armors and four rare armor bonuses, shows the stats of each animal and lets players train them until they answer to a trumpet.

Nothing here makes a mount faster. A mount that is too fast forces the server to load terrain all the time.

The ideas come from the [Horses can Float](https://modrinth.com/datapack/horses-can-float), [Mythic Mounts](https://modrinth.com/datapack/mythic_mounts) and [Horses Genetic](https://modrinth.com/datapack/horses-genetic) data packs. This plugin was written from scratch and contains none of their code, texts or textures.

## Swimming

Horses, donkeys, mules, camels and zombie horses float while a player rides them, with or without a saddle. Riders are no longer thrown off when they fall into deep water, and sneaking still gets them off. Swimming is as slow as in the normal game.

The skeleton horse stays as it is in the normal game: it sinks and walks on the bottom with its rider.

## Mythic saddles

They are rare and come in structure chests, on top of the normal loot. The bonus lasts only while the saddle is on the animal.

| Saddle | Bonus | Where |
|---|---|---|
| Vigor | 5 more hearts | Dungeons, strongholds, woodland mansions, trial vaults |
| Feather (Pena) | Jumps 30% higher and takes half the fall damage | Pillager outposts, End cities, jungle and desert temples |
| Ember (Brasa) | Immune to fire and floats on lava, but the rider still burns | Nether fortresses, bastions, ruined portals |
| Ice (Gelo) | Water freezes under the mount, and the ice melts after 4 seconds | Shipwrecks, large ocean ruins, buried treasure |
| Snow (Neve) | Walks on powder snow | Igloos, snowy village houses, ice boxes in ancient cities |

- Chests from data packs with their own loot tables have a 1% chance of holding any of the five.
- A floating mount with the Ice saddle leaps out of the water and lands on the ice. After a long fall the ice waits, so that the mount falls into water. This saddle does nothing on skeleton horses.
- With the Ember saddle, any mount floats on lava while ridden, even the skeleton horse, and climbs out at the edge. It moves as slowly as the game makes everything move in lava. The rider touches the lava, so drink a potion of fire resistance first.
- On camels, the Feather saddle only reduces fall damage: a stronger dash would also be a longer one.
- The saddles look like enchanted common saddles. They need no textures.

## Horse armors

Both are made at the smithing table. The name and enchantments of the piece stay.

| Armor | Template | Piece | Ingot |
|---|---|---|---|
| Netherite | Netherite Upgrade | Diamond horse armor | Netherite ingot |
| Enderite | Enderite Upgrade | Netherite horse armor | Enderite ingot |

| | Armor | Toughness | Knockback resistance |
|---|---|---|---|
| Diamond (for comparison) | 11 | 2 | 0% |
| Netherite | 13 | 3 | 10% |
| Enderite | 15 | 4 | 15% |

- Dropped in lava, neither of them burns.
- The Enderite armor also saves the horse from the void, together with whoever is riding it, once every 20 minutes. They return to the last safe ground where the horse was ridden with the armor, in the same dimension.
- The Enderite one needs [Gear Fenix](https://github.com/VictorBSerafim/enderite-fenix), the plugin that adds Enderite.
- As with the game's own armors, only horses can wear them.
- The server offers a small texture pack to each player who joins. **For those who decline it, the armor is invisible on the horse**, and its icon is the diamond one. The protection is the same.

### Rare bonuses

Four rare templates come in structure chests, on top of the normal loot. At the smithing table, each one puts its bonus on any horse armor, from leather to Enderite.

| Template | Material | What it does | Chests (chance) |
|---|---|---|---|
| Thorns | Prismarine shard | Half of the damage of a close hit goes back to the attacker | Jungle temple (6%), big underwater ruin (3%), trial chamber reward (2%) |
| Wall | Obsidian | Half of the damage from projectiles and explosions | Pillager outpost (5%), Nether fortress (4%), stronghold corridor (3%) |
| Guardian | Golden apple | The horse takes 30% of the damage of hits and explosions on its rider, and stops before it would have less than 4 hearts left | Woodland mansion (6%), buried treasure (4%), desert pyramid (3%) |
| Last Chance | Totem of Undying | Saves the horse from death once every 30 minutes, with 30% of its health, regeneration and fire resistance for 10 seconds | Bastion treasure (6%), ancient city (3%), End city (3%) |

- With the texture pack, each template has its own drawing. Players who decline it see an armor trim template of the game.
- An armor holds one bonus. Another template replaces it.
- The bonus stays when the armor becomes netherite or Enderite.
- The Last Chance does not work in the void. Its wait belongs to the horse, so swapping armors does not skip it.
- Chests from data packs with their own loot tables have a 0.5% chance of holding any of the four.

## Stats

Right-click a mount with plain paper to see its health, speed, jump height, training and saddle in the chat. The paper is not used up.

## Training

Tamed horses, donkeys, mules and camels go up to level 50 and keep what they learn. These bonuses grow with each level, up to:

- 30% more health and a 15% higher jump, which add up with the saddles. Camels do not get the jump.
- Natural healing 3 times faster.
- 20% less damage from monsters. Falls, fire and players hurt as much as before.

At level 50, the mount also stops rearing when it gets hurt, so it no longer freezes in the middle of a fight, and it can be linked to a trumpet.

| Activity | Points |
|---|---|
| Riding 100 blocks, with a saddle and holding a movement key | 10 |
| A well charged jump, every 3 seconds at most | 2 |
| Training feed (Ração de Treino) | 100 |

Level 50 takes 11,800 points. Two units of feed are crafted from a hay bale, a golden carrot, an apple and sugar, in any position. Foals inherit the natural stats of their parents, not the training.

## Trumpet

The trumpet (Trombeta) calls a mount from any distance, even when nobody is near it. Craft it from a goat horn, 4 gold ingots and an ender pearl, in any position. It keeps the sound of the horn.

1. Right-click your level 50 mount with the trumpet to link them. Each trumpet calls one mount, and you can link it again to another.
2. Play the trumpet. The mount appears on solid ground near you with everything it carries, including passengers. You can call again after 30 seconds.

- It never crosses dimensions: you and the mount have to be in the same one.
- Only the player who linked the trumpet can use it. Camels have no owner in the game, so theirs is whoever links the first trumpet.
- The mount does not come if another player is riding it or if there is no safe place for it. The trumpet tells you why, without the 30-second wait.
- If the mount dies, the trumpet tells you and becomes free for another one.

## Good to know

- Inside a [vane](https://github.com/oddlama/vane) region, only players with the build permission can freeze water. vane is optional.
- Chances, chests, bonuses, armor values, training, recipes and textures are in `plugins/MountsFenix/config.yml`. Restart the server after changing it.
- `/montarias <vigor|pena|brasa|gelo|neve|armadura-netherite|armadura-enderite|molde-espinhos|molde-muralha|molde-guardia|molde-ultima-chance|racao|trombeta> [player]` gives an item. It needs the `mountsfenix.admin` permission, which operators have.
- In-game texts are in Brazilian Portuguese.
- If you remove the plugin, bonuses already on an animal stay on it. Take the mythic saddles off first.

## Installation

1. Back up your world.
2. Put [`mounts-fenix-1.1.0.jar`](dist/mounts-fenix-1.1.0.jar) in the server's `plugins` folder.
3. Restart the server.

## Building

You need JDK 21, the folder of a Paper 1.21.4 (build 232) server that has been started once, and a folder with `vane-core` and `vane-regions` 1.17.3.

```sh
./build.sh /path/to/jdk-21/bin /path/to/server /path/to/vane-jars
```

After changing `resource-pack/`, run `./textures.sh /path/to/jdk-21/bin` before building. It makes the texture zip in `dist` and writes its sha1 in the config.

## Test status

Version 1.0.0 was tested on a Paper 1.21.4 server with simulated players and mounts that move with the game's own physics. It was also played with a real Minecraft client on a local test server, where the floating, the horse armors with their textures and the rescue from the void worked well. The four rare bonuses of 1.1.0 and their templates were also tried there with a real client.

- Covered: floating on water and lava and climbing ashore with every type of mount, the skeleton horse on the bottom, each saddle put on and taken off, death, server restart, unloaded chunks, chest loot, training, stats, vane regions, the horse armors (smithing, protection, lava and falls into the void, ridden or not), the rare bonuses (smithing, loot and each effect) and the trumpet (unloaded chunks, long distances, other dimensions, restarts and a server that crashes right after a call).
- With a very high ping (500 ms), a floating horse still bobs a little, and the ice may show up slightly late in front of the fastest horses.
- Cost with 10 mounted players on a desktop PC, for each 50 ms tick: 0.06 to 0.11 ms on land, 0.10 ms floating and 0.50 ms with all ten running over water with the Ice saddle. With nobody mounted, no task runs.

## License

[MIT](LICENSE), except for the textures: the armors are the game's diamond horse armor with other colors, and the templates have the shape and shading of the game's armor trim templates. The originals belong to Mojang.
