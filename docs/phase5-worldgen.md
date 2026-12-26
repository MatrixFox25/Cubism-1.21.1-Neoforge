# Phase 5: dimensions, data and world generation

**State: the terrain layer is done. Phase 5 as a whole is not.** A dedicated server generates all six faces of a Tiny
cube. Structures, the core cavern and the world options of upstream are still to do.

To try it, set `level-type=cubism\:cube` in `server.properties`, or pick the Cubism world type in a client. A client
shows only the face it stands on until Phases 6 and 8.

## What works

- World preset, dimension type and noise settings in 1.21.1 form, for the overworld and the Nether.
- The cube settings are saved in `level.dat`.
- Terrain, biomes, caves, ores and vegetation on all six faces.
- Nothing is stored outside a face wedge, and fluids do not flow out of it.
- Ore and carver heights follow the layers of the cube. Spawn is on the chosen face.

## How it hooks into 1.21.1

The density functions are rewritten once, when the level's `RandomState` is made (`CubeDensityFunctions`). Upstream
needs a hook on each sampler for this. Each node that reads a position turns it into a cube position itself, and the 2D
caches of vanilla are dropped. The sea near edges wraps the aquifer of each noise chunk.

## Checks

`./gradlew :neoforge:runVerifyWorld`, seed 8675309, 4056 chunks:

| Plan check | Result |
|---|---|
| A server makes a Tiny cube, restarts, and loads it with the same settings | Pass. 0 chunks changed, and `level.dat` won over a changed `server.properties` |
| All six faces generate, no errors or writes outside a wedge | 0 blocks outside a wedge. The log has vanilla's "Failed to fetch mob spawner entity" now and then |
| Terrain is continuous across all 12 edges | Mostly, see below |
| `/locate` finds the expected structures | **Not checked.** Structures are not ported |
| Same seed twice gives the same blocks | **Fail, as in vanilla.** 1136 chunks differ between two cube worlds; 1550 differ between two vanilla worlds measured the same way |

Both faces read **identical** values from all 15 noise router functions at 2000 random points near the edges.

### Seams

The verifier walks every edge and compares the top of the ground in the two columns of cells that touch across the
diagonal. Mean step in blocks:

| | Across an edge | Between neighbors along one face |
|---|--:|--:|
| Best edge | 0.29 | 0.64 |
| Typical | 0.4 to 1.1 | 0.2 to 0.6 |
| Worst edge (north-east) | 1.62, 95th percentile 10 | 0.64 |

The remaining steps are places where one face has ground and the other water or air. Likely causes, not separated yet:
carvers and aquifers are laid out per face region, and interpolation cells are upright on each face. No one has compared
this with upstream on 26.3, and only a few spots on three edges have been looked at.

### Speed

About 370 s for the cube's 4056 chunks on 4 cores. Vanilla took roughly 150 s for the same chunk positions. The dropped
2D caches are the likely cause; upstream adds its own cache of surface points, which is not ported.

## Looking at the edges

The verification run leaves its world in creative mode with cheats on. Copy `neoforge/run-verify/world` into
`neoforge/run/saves`, open it, and go to spectator. On the UP face of a Tiny cube the edges are at x = 192, x = -192,
z = 192 and z = -192:

```
/gamemode spectator
/tp @s 150 120 0 -90 35
```

A client shows only the face it is on, so the ground ends in a wall at the edge. Screenshots of three edges from both of
their faces showed the same coastlines, mirrored.

## Still to do in Phase 5

- **Structures:** folding over edges, margins, stronghold positions, `/locate`. Until then structures are vanilla and can
  be cut off at a wedge wall.
- **Core:** the core cavern, bedrock patches, budding bedrock and the lava sea. The middle of the cube is empty.
- **Options:** other core depths, face biomes, pole climate, temperature, humidity, land, flat cubes, pre-generation.
- **Smaller hooks:** generation floor (speed), surface system, count placements, monster rooms, seam biome resolver.
- A large cube, and any size other than Tiny, has not been generated.
