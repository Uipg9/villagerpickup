<p align="center"><img src="src/main/resources/assets/villagerpickup/icon.png" width="128" alt="icon"></p>

# Villager Pickup

Pick up villagers like items and put them down somewhere else. No more boats, rails or minecarts to
move your librarian into the trading hall.

Fabric mod for Minecraft 26.3 (Java 25, Mojang names). Requires Fabric API only. Singleplayer and server.
The mod must be installed on the server; clients need it too so the item textures and tooltip show.

## How to use

- **Left-click** a villager (adult or baby) to pick it up. It does not get hurt. The villager item goes
  into your inventory, or drops at your feet if the inventory is full. It costs nothing.
- **Right-click** a block with the item to put the villager back in front of that face. In survival the
  item is used up; in creative you keep it.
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

- Left-click always picks up a plain villager, whatever you hold, so you cannot hit villagers while this
  mod is installed.
- Picking up a villager frees its workstation, bed and meeting point, so it looks for new ones where you
  put it down. A villager that has traded keeps its profession.

## Development

Build and test: `.\gradlew.bat build`. Full check (build, unit tests, in-game client gametest):
`.\scripts\verify.ps1`. Pickup rules live in `PickupRules`, tooltip text in `TooltipFormat` (pure Java,
unit-tested).

License: CC0-1.0.
