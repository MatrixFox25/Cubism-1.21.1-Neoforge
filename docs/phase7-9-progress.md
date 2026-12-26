# Phases 7 to 9: what is done

State on 2026-12-26. None of these three phases is complete.

## Phase 7: crossing

Done on the server: gravity, the Steadfast lock, crossing for players, mobs, items and minecarts, and item use across an
edge. Game tests cover an item, a mob, an arrow and a minecart.

Done on the client: a new, small crossing for the local player (`ClientCrossing`). It makes the same decision as the
server and eases the view roll.

Not done: client particles, flight handling, and the upstream camera easing (`CubeFlight`).

Not tested: sprinting, jumping, swimming, climbing, riding and gliding over an edge; XP, falling blocks, boats and
tridents; two clients at once.

### A dedicated server with delay

One client joined a dedicated server through a proxy that added 75 ms each way, sprinted over the up to east edge and
back twice, the second time jumping, and landed on the ground each time. The server log had no "moved wrongly" line.

**Open problem: the ground at an edge arrives late.** After a teleport to the edge, the client had the ground there
after about 29 to 35 seconds. A vanilla world in the same setup sent it within a few seconds.

- Cube generation itself is not slow: a server alone generated 225 chunks at a rate like a vanilla world.
- A chunk is sent only when its neighbors are generated too. The server asked for all chunks of the next face at once,
  and they held back the square around the player. `SEAM_NEAR_CHUNKS` is now 2 instead of 8, and the ground arrived
  after about 19 to 22 seconds (two runs).
- A chunk near an edge computed terrain for space that was then cleared. The port had left out the step of upstream
  that starts at the floor of the wedge. With it, a server alone generated 225 chunks at an edge in about 9 s instead
  of 14, and the ground arrived after about 15 to 17 seconds (two runs). The terrain, surface and caves of 3380
  overworld chunks match those without the step, block for block.
- What is left is mostly the amount of work: a view at an edge holds about twice the chunks of a normal one. The runs
  shared 4 cores with a client that renders in software, so measure on real hardware before more tuning.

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
next to the camera are drawn turned, with their entities and block entities.

Not done: the sky and planet view, clouds, fog and lightmaps for the cube, and shaders.

Known limits of the turned faces:

- Sections are built on the render thread, at most 4 ms a tick, so a large view fills in over some seconds.
- Translucent blocks are sorted once, when the section is built.
- Every chunk of a cube world that the server sends stays in one client map.
- Frame rate was not measured.

## Phase 9: content

Done: Nether portals keep the face, Steadfast potions brew, Heavy Boots and their template work, and a level 2 armorer
offers the template. Game tests cover each.

Not done: the Customize screens, preview and loading view; commands, F3, compass, eyes of ender and clock with cube
coordinates; the extra item sources (trade and loot additions); the cube's own day and time.

## How the client was checked

```bash
./gradlew :neoforge:runClientTest
```

`ClientDriver` makes a new cube world, builds a floor that ends at an edge and a wall on the next face, walks over the
edge and back, saves screenshots in `neoforge/run-clienttest/screenshots` and quits. It needs a display (the runs here
used Xvfb with software rendering). It does not judge the screenshots: look at them. In the runs here the player
crossed from the up face to the east face and back, and the wall, a chest area and terrain of the east face showed
turned down the side of the cube.

To walk on a running server instead, with a player named `Dev` that is an operator:

```bash
./gradlew :neoforge:runClientTest -Pjoin=127.0.0.1:25565
```
