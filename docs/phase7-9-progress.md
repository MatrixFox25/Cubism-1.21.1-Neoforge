# Phases 7 to 9: what is done

State on 2026-12-26. None of these three phases is complete.

## Phase 7: crossing

Done on the server: gravity, the Steadfast lock, crossing for players, mobs, items and minecarts, and item use across an
edge. Game tests cover an item, a mob, an arrow and a minecart.

Done on the client: a new, small crossing for the local player (`ClientCrossing`). It makes the same decision as the
server and eases the view roll.

Not done: the per-face world border, client particles, flight handling, and the upstream camera easing (`CubeFlight`).

Not tested: sprinting, jumping, swimming, climbing, riding and gliding over an edge; XP, falling blocks, boats and
tridents; two clients with delay.

## Phase 8: rendering

`TurnedFaces` and `ClientChunkCacheMixin` are new code for the 1.21.1 renderer, not a port of `SeamRenderer`. The faces
next to the camera are drawn turned, with their entities and block entities.

Not done: the sky and planet view, clouds, fog and lightmaps for the cube, shaders, and the border.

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
