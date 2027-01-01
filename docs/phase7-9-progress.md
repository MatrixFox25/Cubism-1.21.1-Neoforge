# Phases 7 to 9: what is done

State on 2026-12-26. The code of the three phases is written. Much of it is not tested in play, see each part.

## Phase 7: crossing

Done on the server: gravity, the Steadfast lock, crossing for players, mobs, items and minecarts, and item use across an
edge. Game tests cover an item, a mob, an arrow and a minecart.

Done on the client: `ClientPacketListenerMixin` replaces the small `ClientCrossing` of the first builds with the upstream
crossing, and `CubeFlight`, the edge camera, picking, particles, sounds and minecarts over the gap at an edge are ported.

The client test walks and flies over an edge. Not tested: swimming, climbing, riding and gliding over an edge; XP, falling
blocks, boats and tridents; two clients at once.

### Projectiles that showed in the wrong place

A thrown projectile showed up to 8 blocks from where it was after it crossed an edge, and then jumped. The server sent the
velocity turned into the next face at once, but the place there only with the next update, up to 20 ticks later, and the
client flew the projectile off from the old face until then. `SeamCrossing` now sends both together, for items, orbs and
other loose bodies too. In the client test the gap was up to 6.2 blocks for a snowball and 8 for an arrow before, and 0.7 and
1.5 after, which is the tick or two between server and client.

### A dedicated server with delay

One client joined a dedicated server through a proxy that added 75 ms each way, sprinted over the up to east edge and
back twice, the second time jumping, and landed on the ground each time. The server log had no "moved wrongly" line.

**The ground at an edge arrived late.** After a teleport to the edge, the first builds had the ground there
after about 29 to 35 seconds. A vanilla world in the same setup sent it within a few seconds.

- Cube generation itself is not slow: a server alone generated 225 chunks at a rate like a vanilla world.
- A chunk is sent only when its neighbors are generated too. The server asked for all chunks of the next face at once,
  and they held back the square around the player. `SEAM_NEAR_CHUNKS` is now 2 instead of 8, and the ground arrived
  after about 19 to 22 seconds (two runs).
- A chunk near an edge computed terrain for space that was then cleared. The port had left out the step of upstream
  that starts at the floor of the wedge. With it, a server alone generated 225 chunks at an edge in about 9 s instead
  of 14, and the ground arrived after about 15 to 17 seconds (two runs). The terrain, surface and caves of 3380
  overworld chunks match those without the step, block for block.
- With `SurfaceCache` and the later changes, the ground arrived after about 7 seconds (one run), in the same setup: a
  client that renders in software shares 4 cores with the server.

Without a client to share the cores with, a player at an edge of a new Tiny cube waits no longer than one in a new vanilla
world. The times are from the teleport to the last chunk packet, for a view distance of 10:

| | 5 x 5 chunks, or those within 2 chunks of the player at an edge | The whole view |
|---|---|---|
| Cube, five places at an edge | 2.0 to 3.7 s | 9 to 16 s |
| Cube, the middle of a face | 1.6 s | 14 s |
| Vanilla, four places | 2.5 to 4.4 s | 16 to 22 s |

To compare terrain between two builds, compare chunks as they are after the carvers: full chunks differ from run to run
of the same build, because decoration depends on the order of generation.

## World border

The border measures its square over the surface of the cube, stops entities and spawn checks at that line on every
face, and is drawn on the faces around the camera. Game tests cover the distances on two faces, a border wider than the
cube, an entity stopped by the wall, and the free-space check on the next face. The client test took screenshots of a
wall on the up face and of one down the sides.

Not tested: the slopes under the surface between faces and the slide down them, flying into the wall, the damage and
warning in play, a moving border, the Nether, and the drawing with Fabulous graphics.

## Phase 8: rendering

`TurnedFaces` and `ClientChunkCacheMixin` are new code for the 1.21.1 renderer, not a port of `SeamRenderer`. The faces
next to the camera are drawn turned, with their entities and block entities. The opposite face shows where the view
distance reaches it, and from space every face that the planet does not hide.

Blocks along an edge are built against the blocks and the light of the next face (`RenderSectionRegionMixin`), and a
section draws only its own blocks. A change marks the sections across the seam too (`SectionsAcross`). The outline and the
cracks of a block, name tags and shadows show across an edge, and a mount near an edge turns with its rider.

Two limits of the 1.21.1 renderer needed a change that upstream does not have:

- Vanilla draws no section further below the camera than the view distance. `TurnedFaces` draws those of the camera face.
- Vanilla looks for the sections in view again only when the yaw or the pitch changes. The camera also turns with the
  pull near an edge, and whole parts of a face stayed away until the player looked around. `LevelRendererMixin` compares
  the rotation of the camera.

`CubeSky`, `CubeClouds`, `PlanetView`, `FaceLightmaps`, `CubeWeather` and `CubeShade` are ports of the upstream classes to
1.21.1 shaders and buffers. The light of all faces lies in one stacked lightmap, which `shaders/include/light.glsl` reads.
A shader pack does not know it, and a mod with its own terrain renderer needs a patch (Phase 10).

The experimental light pipeline of NeoForge (`experimentalForgeLightPipelineEnabled`) has shades of its own, and the blocks at
an edge had a dark band with it. `QuadLighterMixin` turns them as `CubeShade` does for the vanilla lighting. The scenes of
`-Pedges` with the option on look the same as with it off; without the mixin the band is back. Only full blocks and the
models in those scenes were looked at.

The air shader differs from upstream in where it samples a ray. Upstream spreads 48 steps by the length of the ray. A ray
past an edge went through thick air between two of them, which showed as bands and hard edges in the sky. A step now covers
a fixed small part of the light, up to 112 steps, most of them only for rays through thin air. The shader also follows the
light until less than a tenth of an 8 bit color step is left, because the old limit showed as fine ripples. Rendered
outside the game on ten views, with a radius from 56 to 65536, it is within about 1 of 255 of a march with 3000 steps, where
the steps of upstream were up to 82 off. The cost on a real GPU was not measured.

The colors of the day come from a table of 96 entries. An upload in 1.21.1 turns the linear filter of a texture off, and the
sky then showed each entry as a band. `CubeSky` sets the filter after each upload.

The compile threads build the sections of the other faces, the nearest first. The render thread builds a changed section
within 32 blocks itself, so that both sides of an edge change at once, and builds the others too, about 2 ms a frame, while
the queue of the compile threads is full.

Known limits of the turned faces:

- Every chunk of a cube world that the server sends stays in one client map.
- Only the view frustum culls the sections of other faces, not the ground in front of them.
- Frame rate was not measured. A scripted tour, see below, ran near its limit of 120 frames a second on a planet of radius 56,
  before the air shader got its last steps.

`./gradlew :neoforge:runClientTest -Ptour=<file>` flies the world `tour` in `neoforge/run-clienttest/saves` past a list of
stops and takes a screenshot at each. `TourDriver` describes the format. Such tours showed water, stained glass, the block
outline and the cracks of a breaking block right across the up to east edge. The other edges were not looked at.

## Phase 9: content

Done: Nether portals keep the face, Steadfast potions brew, Heavy Boots and their template work, and a level 2 armorer
offers the template. Game tests cover each.

Also done: the Customize screens with preview, presets, flat layers and loading view; the mod settings; commands, F3,
compass and eyes of ender with cube coordinates; the extra item sources; the local time of each face with sleep and mob
spawns; hoodoos and icebergs that end at an edge.

Ores and other features at an absolute height now follow the stretched layers of the cube (`StretchedAnchorMixin`). The
first builds left this out, so chunks that they generated have those ores at their vanilla heights.

Game tests cover `/fill`, `/clone`, `/fillbiome`, relative positions, the eye of ender, the local time, the trades and the
loot tables. Not tested: `/spreadplayers`, `/locate` and `/forceload add` with cube coordinates, sleeping, and the extra trades
and drops in play.

Not ported: minecarts of the experimental physics, the nautilus and its armor trims do not exist in 1.21.1.

### Debug tools

All but `/cubetrace` are only there in a development run. The client ones also come with `debugCommands=true` in
`config/cubism-client.properties`.

- `/cubetrace <seconds>` writes a timeline to `logs/cubism-load-<time>.log`. It now also has slow frames, the fall of the
  player near an edge, entities drawn in an odd place (`DebugTrace`), and the chunks that the server loads, makes and saves
  each second. The lines of upstream about carts, vehicles and attacks over an edge are left out.
- `/cubelight` prints what the light and the sky at the camera come from (`DebugLight`). 1.21.1 has no environment
  attributes, so it prints the sky light, the fog and the clouds of the level instead.
- `/cubeaudit` counts the structures of this session, and the pieces and blocks that the edges cut (`StructureAudit`). It
  writes the details to `debug/structure-audit.txt`.

### A server that never stopped

Leaving a world while chunks still generated could hang on "Saving worlds": the unload of such a chunk put itself back in
the queue that the server thread emptied. `ChunkMapMixin` now takes each waiting unload once in a pass.

### An arrow that flew the same way forever

An arrow that stopped in a block of the next face, up to a block past the edge, stopped only on the server. The server does
not send that in 1.21.1, and the client found cleared air there, so it flew the arrow on, with its bubbles in water, until
the server put it back once a second. `AbstractArrowMixin` now lets the arrow of the client read the blocks of the next face.
In the client test the arrow was up to 45 blocks from its place, and is now less than one while it still flies and at its place
when it stops. Not tested: tridents.

### An enderman in the sky

An enderman that teleported to the next face showed in the sky for two ticks, 87 blocks from both places in the client test.
Vanilla 1.21.1 eases an entity over any distance, and newer versions, which upstream builds on, do not ease long moves. The
line between the regions of two faces lies in the sky. `ClientPacketListenerMixin` now puts such an entity at its new place
at once. In 16,000 teleports of endermen near an edge of generated terrain, the 122 that ended past the edge fell at most 10
blocks there.

### Old light across an edge

A chunk of the next face could keep the light that it had when it was sent, for example a black patch around a glowstone.
Vanilla sends later light changes only to players that have the chunk at the rim of their view. `ChunkMapMixin` now sends
the changes near an edge to every player that has the chunk. Before this, the block light of the client differed from the
server in two of three runs of the client test; with it, all light was the same in four of four. Not tested: the extra
network traffic with many players.

## How the client was checked

```bash
./gradlew :neoforge:runClientTest
```

`ClientDriver` makes a new cube world, builds a floor that ends at an edge and a wall on the next face, walks over the
edge and back, saves screenshots in `neoforge/run-clienttest/screenshots` and quits. It needs a display (the runs here
used Xvfb with software rendering, later ones a Windows desktop). It does not judge the screenshots: look at them. In the runs here the player
crossed from the up face to the east face and back, and the wall, a chest area and terrain of the east face showed
turned down the side of the cube.

To walk on a running server instead, with a player named `Dev` that is an operator:

```bash
./gradlew :neoforge:runClientTest -Pjoin=127.0.0.1:25565
```

`-Pedges` runs only the scenes of `EdgeDriver`: water, ice and glass over an edge, the outline and the cracks of blocks of
the next face, a name tag, a walk over the edge, a snowball and an arrow thrown over it, an enderman that teleports over it,
a horse at it, and the ground from space. The log gives the largest gap between a thrown projectile on the server and on the
client, and how far the enderman showed from both of its places.

```bash
./gradlew :neoforge:runClientTest -Pedges
```

`runGameTestServer` starts from a new world in `neoforge/run-gametest`. With the world of the last run, the redstone tests
found the contraptions of that run and failed.
