<p align="center"><img src="src/main/resources/assets/villagerpickup/icon.png" width="128" alt="icon"></p>

# Villager Pickup

Pick up villagers like items and put them down somewhere else. No more boats, rails or minecarts to
move your librarian into the trading hall.

Fabric mod for Minecraft 26.3 (Java 25, Mojang names). Requires Fabric API only. Singleplayer and server.
The mod must be installed on the server; clients need it too so the item textures and tooltip show.

## How to use

- **Sneak + right-click** a villager (adult or baby) to pick it up. The villager item goes into your
  inventory, or drops at your feet if the inventory is full. It costs nothing. A plain right-click still
  opens trading, and left-click still hits, as in vanilla.
- **Controller ([Controlify](https://modrinth.com/mod/controlify))**: hold or toggle sneak, then press the
  use button while aiming at a villager. The mod reads the sneak state the game already syncs to the
  server, so it does not care which input set it. Controlify is not required.
- **Right-click** a block with the item to put the villager back in front of that face. In survival the
  item is used up; in creative you keep it.
  If there is no room for the villager there (under a block, in a 1-high gap) nothing happens and you
  keep the item.
- Hover the item to see what is inside: custom name, profession and level (e.g. *Librarian - Apprentice*),
  villager type, *Baby* for babies, and every trade (`24x Paper -> 1x Emerald`, out-of-stock trades marked).

Everything is kept: profession, type, level, experience, trades and their uses, gossip/reputation,
custom name, age, health and inventory. The villager gets a new UUID when put down.

Babies get their own item (*Baby Villager*) with its own texture.

## What cannot be picked up

- Wandering traders and zombie villagers.
- A villager that is currently trading with a player.
- Nothing can be picked up in spectator mode.

## Notes

- Sneak + right-click on a villager picks it up even while you hold a villager item; aim at a block to
  put one down.
- Picking up a villager frees its workstation, bed and meeting point, so it looks for new ones where you
  put it down. A villager that has traded keeps its profession.
- Sleeping villagers can be picked up: they wake up and their bed is freed. A leashed villager drops its
  lead where it was picked up.
- Trades are fixed at pickup, even for a villager nobody has traded with yet, so the tooltip shows exactly
  the trades it comes back with.
- Villager items are fire resistant: a dropped one survives lava and fire. Like any dropped item it still
  despawns after 5 minutes.

## Development

Build and test: `.\gradlew.bat build`. Full check (build, unit tests, in-game client gametest):
`.\scripts\verify.ps1`. Pickup rules live in `PickupRules`, tooltip text in `TooltipFormat` (pure Java,
unit-tested).

License: CC0-1.0.
