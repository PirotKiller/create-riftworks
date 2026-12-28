# Create: Riftworks

Build a rift portal, power it with rotation, and travel to four mechanical worlds. Each one has its own terrain, creatures, structures, and a boss guarding a dungeon.

**This is an early alpha.** Back up your world before adding it, and expect balance changes.

## Open a rift

1. Build a closed vertical frame of **Rift Frames** with a **Rift Drive** in the bottom edge and air above the drive.
2. Run a shaft into the front or back of the drive.
3. Right-click the drive with a **rift cylinder**. The cylinder decides where the portal leads.
4. Spin the drive at **64 RPM or more**. It uses 16 SU per RPM, so 1,024 SU at 64 RPM.
5. Step in. A return portal is waiting on the other side.

If the drive loses power or gets overstressed, the portal closes.

## Four realms

| Realm | Cylinder core | What it's like | Boss |
| --- | --- | --- | --- |
| **The Clockwork Realm** | Cogwheel | Brass plains under a permanent sunset | The Governor |
| **The Steam Depths** | Magma block | Sealed caverns with boiling lakes | The Overpressure |
| **The Skyworks** | Phantom membrane | Floating islands in bright daylight | The Dreadnought |
| **The Rust Wastes** | Oxidized copper | Red dunes over rusting scrap | The Scrap Colossus |

Twelve creatures live in the realms, three in each. Some climb walls, some steal your items, and some shove you off islands.

## Four bosses

- **The Governor** speeds up below half health and winds gear spiders out of its own body.
- **The Overpressure** builds pressure until it blows. Turn the valves in its hall to bleed the pressure off.
- **The Dreadnought** is an airship. Destroy its four engines to bring it down within reach.
- **The Scrap Colossus** bolts scrap heaps onto itself as armour. Break the heaps first to starve it.

Each boss waits in its own dungeon, with a sealed vault that opens when it dies.

## Boss weapons and the Riftbreaker

Every boss drops a weapon with its own power, plus a trophy. Put all four trophies together in Create's Mechanical Crafters to forge the **Riftbreaker**, which combines the bosses' powers in one weapon.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.200 or later
- Create 6.0.10 or later
- GeckoLib 4.9.3 or later

## Finding the dungeons

With cheats on, run the matching command inside each realm:

- `/locate structure create_riftworks:governor_sanctum`
- `/locate structure create_riftworks:boiler_hall`
- `/locate structure create_riftworks:sky_dock`
- `/locate structure create_riftworks:scrapyard_pit`

## For modpack makers

The required speed, stress use and largest portal size can be changed in `config/create_riftworks-common.toml`. Add your own portal frame blocks with the `create_riftworks:rift_frames` block tag.

Create: Riftworks is an unofficial add-on and is not made by the Create team.
