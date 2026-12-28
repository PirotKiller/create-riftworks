# Create: Riftworks

A Create add-on for Minecraft 1.21.1 on NeoForge. Power a Rift Drive with a rotating shaft and insert a cylinder to choose one of four destinations.

| Realm | Cylinder core | Terrain |
| --- | --- | --- |
| The Clockwork Realm | Create cogwheel | Brass plains over industrial iron in permanent sunset |
| The Steam Depths | Magma block | Roofed basalt caverns with water lakes and patches of magma |
| The Skyworks | Phantom membrane | Floating islands in bright daylight |
| The Rust Wastes | Oxidized copper | Red sand dunes over red sandstone and terracotta |

Each realm has its own terrain, trees and plants, five creatures, small structures, and a boss in its own dungeon.

## Build a portal

1. Craft four Rift Frames at a time. Place a brass casing in the center, brass sheets in the corners and brass ingots in the remaining slots.
2. Craft the Rift Drive with a brass casing in the center, a precision mechanism above it, a shaft below it and a Rift Frame on each side.
3. Build a closed vertical frame. Put the drive in the bottom edge with air directly above it. The example uses 13 frames and one drive. The interior can be any connected shape with up to 441 cells by default. Every exposed edge in the plane must touch a frame block.
4. Point the drive's shaft holes toward the front and back. A shaft running north–south powers an east–west frame, and vice versa. Place the shaft first to let the drive align with it. Leave a solid landing with two blocks of clear air beside the bottom of the opening.

```text
FFFF
F..F     F  Rift Frame
F..F     D  Rift Drive
F..F     .  Air
FDFF
```

5. Craft a cylinder by placing four brass sheets directly above, below, left and right of its core. Right-click the drive with the cylinder. Another cylinder swaps the destination immediately. Sneak-right-click with an empty hand to retrieve it.
6. Supply **64 RPM** or more in either direction. At 16 SU per RPM the drive consumes **1,024 SU at 64 RPM**. Allow enough stress capacity for the rest of the network too. Engineer's Goggles show the destination, portal state and required speed.

A power loss, overstress, missing cylinder or broken frame closes the portal. Breaking the drive drops the inserted cylinder. Frame checks run every half second and when speed or tuning changes.

## Travel

Stand in the portal for four seconds in survival. Invulnerable players cross in one tick. Other eligible entities have no warm-up.

From outside the realms, travel keeps the same X/Z coordinates and saves a return point for each traveler. A nearby realm portal is reused when possible. Otherwise Riftworks places a 6 × 5 brass casing platform and clears five blocks of headroom for a 4 × 5 return frame. Keep that area free of builds. The Steam Depths search for an air pocket above the lakes. Over a Skyworks void the platform starts at Y 96.

Realm-side return portals stay lit without a drive. Enter one to return to your saved position, even if the source drive has stopped. Missing or unsafe return points fall back to the surface at Overworld spawn. If neither side of the source opening has a safe landing, clear space and add a floor before traveling.

## Configuration and compatibility

Edit `config/create_riftworks-common.toml`. Keep common settings consistent across clients and servers.

| Key | Default | Meaning |
| --- | ---: | --- |
| `riftDrive.requiredSpeed` | 64 | Minimum absolute RPM, from 1 to 256 |
| `riftDrive.stressImpact` | 16.0 | Stress units consumed per RPM |
| `portal.maxSize` | 21 | Square this value to get the interior area limit |

Install Create 6.0.10 or later with its normal dependencies. Riftworks requires no other Create add-on and uses Create's standard shaft and stress APIs. Compatibility with moving contraptions and add-ons such as Create Aeronautics has not been tested.

To allow other frame materials, add their block IDs to `data/create_riftworks/tags/block/rift_frames.json` in a data pack. Keep `replace` false to retain the standard frame and drive.

## Build from source

Use JDK 21. The Gradle wrapper targets NeoForge 21.1.255. The original PNGs and animation metadata are included. Run the first command only to regenerate them.

```powershell
java tools/TextureGen.java
.\gradlew.bat build
```

The mod jar is written to `build/libs/create_riftworks-0.3.0.jar`.

To check world generation without opening the game, run:

```powershell
.\gradlew.bat runWorldTest -Psites=8 -Pseed=42
```

It generates every structure in its real dimension, draws each one to `build/worldtest`, and writes a `report.txt` that lists loose blocks hanging in the air and dungeons a player can't walk into. This code is not part of the mod jar.

## Trees, plants and ruins

| Realm | Grows there | Smaller structures |
| --- | --- | --- |
| Clockwork Realm | Brasswood trees, spring grass, cogblooms | Automaton Workshop, Clock Tower, Broken Driveline, Fallen Gear, Steam Vent |
| Steam Depths | Giant steamcap fungi, kettle shrooms, steam reeds | Pump House, Geyser Terrace |
| Skyworks | Windwillows, aether grass, cloudbells, ponds and waterfalls | Windmill, Wind Shrine |
| Rust Wastes | Rustwoods, wire brambles, rust thistles, rare oases | Smokestacks, Crane Wreck |

Leaves and steamcaps drop saplings that grow on their realm's ground. Logs craft into vanilla planks. The code is in the `nature` package; tree shapes and densities are in `worldgen/configured_feature` and `worldgen/placed_feature`. Structures in the `create_riftworks:cleared` tag are kept free of trees, plants and ponds.

Boss dungeons of the same kind are at least 544 blocks apart in the Steam Depths and 576 in the other realms.

## The people of the realms

| Mob | Realm | What it does |
| --- | --- | --- |
| Tinker | Clockwork Realm | Friendly. Trades gears and brass; mends up to 250 durability of a held item for one brass ingot. Lives at Clock Towers, sometimes wanders |
| Clockwork Guard | Clockwork Realm | Two at each Clock Tower. Fights hostile creatures, and players who hurt a Tinker or a guard |
| Stoker | Steam Depths | Hostile. Throws hot coals; faster, and two at a time, near fire, magma or steam vents |
| Diver | Steam Depths | Hostile. Walks the lake beds and drags swimmers down. A hit of 4 or more makes it let go |
| Sky Trader | Skyworks | Friendly. Sells cloth, propellers and a map to the nearest Sky Dock. Lives at Windmills, sometimes wanders |
| Wind Monk | Skyworks | Two at each Wind Shrine. Blows away players who come within 11 blocks, and ignores the rest |
| Scavenger | Rust Wastes | Swaps junk (item tag `create_riftworks:junk`) for something from its pile. Those living at a Crane Wreck attack anyone who opens or breaks its chest |
| Welder | Rust Wastes | Hostile. Repairs damaged Scrap Golems within 16 blocks before it fights |

Traders restock 10 minutes after a sale. `gradlew.bat runMobTest` checks all of this behaviour on a headless server in about 15 seconds.

## Clockwork Realm creatures and structures

All structures, in every realm, pick the flattest solid ground near their spot and reshape the land around them, so they are banked into slopes instead of floating over them.

- **Creatures:** Gear Spiders, Rogue Automatons and Spring Hounds spawn across the realm at any light level.
- **Steam Vents** (common): copper exhaust stacks venting steam.
- **Fallen Gears** (common): giant cogwheels half-sunk in the ground, sometimes with a cache chest at the foot.
- **Automaton Workshops** (uncommon): ruined workshops with a Rogue Automaton spawner and a loot chest.
- **The Governor's Sanctum** (rare, the boss dungeon): a walled arena where the Governor waits dormant on its dais until a player comes within 12 blocks. The 2-wide gate is too narrow for it to leave. Its treasure vault behind the north wall is sealed with Governor Seals, which shatter when it dies. Find one with `/locate structure create_riftworks:governor_sanctum`.
- **Mainspring Key:** crafted from Precision Gears (dropped by automatons), it summons the Governor again anywhere in the realm.

## Steam Depths creatures and the Overpressure

- **Creatures:** Boiler Golems (vent scalding steam when hit up close), Scald Eels (in the boiling lakes), and Valve Imps (steal an item and run; kill them to get it back). They drop **Pressure Crystals**, fuel that burns 4× longer than coal in furnaces and blaze burners.
- **The Boiler Hall** (rare, the boss dungeon): a domed hall carved into the rock above the lakes, reached by 2-wide tunnels. Find one with `/locate structure create_riftworks:boiler_hall`.
- **The Overpressure:** waits dormant in the hall. Its **pressure** (second boss bar) climbs all fight. At 100% it winds up for 2 seconds and blows, hitting everything within 8 blocks. Turn one of the hall's four **Pressure Valves** to bleed off pressure (each resets after 20 s); doing it during the wind-up defuses the blast. It also fires steam jets, and below half health it strains harder and calls in Valve Imps. Its death breaks the **Overpressure Seals** on the vault behind the north wall.

## Skyworks creatures and the Dreadnought

- **Creatures:** Kite Rays (wing-buffets that knock you off islands), Propeller Drone swarms, and Sky Salvagers (grappling hooks that yank you toward them). They drop **Aether Cloth**, which crafts into Create windmill sails.
- **The Sky Dock** (rare, the boss dungeon): a round deck on iron pylons 14 blocks above an island, reached by a ladder. Find one with `/locate structure create_riftworks:sky_dock`.
- **The Dreadnought:** a derelict airship that hovers dormant above the dock. Awake, it circles high above you firing three-shell broadsides, drops bombs when you're underneath, and launches drone swarms. Its shells can be hit back. **Four engines** hang off its hull; while any runs, the hull takes only a quarter of the damage. Destroy all four and it is crippled: it sinks low enough to fight up close. Its death breaks the **Dreadnought Seals** on the deckhouse vault.

## Rust Wastes creatures and the Scrap Colossus

- **Creatures:** Rust Mites (bites corrode your armour), Scrap Golems (sometimes pull themselves back together once at half health), and Magnet Crows (yank your held tool away and fling it nearby). They drop **Scrap Salvage**; Create's crushing wheels break it into iron, copper, zinc and brass nuggets.
- **The Scrapyard Pit** (rare, the boss dungeon): a round pit sunk into the dunes with rusted walls, a crane gantry, heaps of scrap, and a 2-wide ramp out. Find one with `/locate structure create_riftworks:scrapyard_pit`.
- **The Scrap Colossus:** waits dormant in the pit. Every 12 seconds it rips up the nearest **Scrap Heap** and bolts it on as plating (extra hearts, up to 40); break the heaps first to starve it. It smashes, hurls scrap chunks you can hit back, and calls Rust Mites; below half health it magnetizes, dragging everyone nearby toward it. Its death breaks the **Colossus Seals** on the bunker vault. Modpacks can add blocks to the `create_riftworks:colossus_scrap` tag to give it more to rebuild from.
