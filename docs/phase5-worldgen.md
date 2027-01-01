# Phase 5: dimensions, data and world generation

**State: done on a dedicated server, with two plan checks not met as written:** the same seed does not give the same
blocks (vanilla 1.21.1 does not either), and the terrain still steps in places along the edges.

A client shows only the face it stands on until Phases 6 and 8, so this is not playable yet.

## Making a cube

In `server.properties`, set `level-type=cubism\:cube`. The options of upstream go in `generator-settings` as JSON, and
apply when the world is made. They are saved in `level.dat`.

```properties
level-type=cubism\:cube
generator-settings={"diameter_chunks":24,"spawn_face":"east","core_depth":180,"land":100,"climate":"poles","face_biomes":{"north":["minecraft:desert"]},"pregen":"spawn_face"}
```

`temperature`, `humidity`, `edge_rounding`, `deepslate_depth` and `flat` work the same way. A flat cube takes
`{"surface":"minecraft:grass_block","top":"minecraft:dirt","lower":"minecraft:stone"}`. `pregen` is `off`,
`spawn_face` or `whole_cube` (default), for cubes up to 128 chunks. As upstream, it does not follow the size here: set it to
`off` for a large cube, or the server takes long to start.

In a client, pick the Cubism world type. The screen that edits these options comes with Phase 9.

## What works

- World preset, dimension types, noise settings, tags and the biome modifier, in 1.21.1 form.
- Terrain, biomes, caves, ores and vegetation on all six faces of the overworld and the Nether.
- Structures, folded over edges, and `/locate`. The core cavern, budding bedrock and the lava sea.
- Face biomes, pole climate, temperature, humidity, land, flat cubes, deeper cores and pre-generation.
- Nothing is stored outside a face wedge, and fluids do not flow out of it.

## How it hooks into 1.21.1

The density functions are rewritten once, when the level's `RandomState` is made (`CubeDensityFunctions`). Upstream
needs a hook on each sampler for this. Each node that reads a position turns it into a cube position itself. The 2D caches
of vanilla go by x and z, so `SurfaceCache` takes their place and goes by the point of the cube surface. The sea near edges wraps the aquifer of each noise chunk. A flat cube replaces the final
density with the depth under the surface and then sets every block by that depth.

## Checks

`./gradlew :neoforge:runVerifyWorld`, seed 8675309, a Tiny cube (4056 chunks) unless noted.

| Plan check | Result |
|---|---|
| A server makes a Tiny cube, restarts, and loads it with the same settings | Pass, also with options set |
| All six faces generate, no errors or writes outside a wedge | 0 blocks outside a wedge on the 6 overworld and 6 Nether faces |
| Terrain is continuous across all 12 edges | Mostly, see below |
| `/locate` finds the expected structures | Pass for most. See below |
| Same seed twice gives the same blocks | **Fail, as in vanilla** |

Both faces read identical values from all 15 noise router functions at 2000 random points near the edges.

### Restarts and determinism

After a restart with `level-type=minecraft:normal`, the cube kept its settings. 27 of 4056 chunks differed, all next
to spawn, where chunks tick while the server shuts down. Between two fresh cube worlds of one seed, about 1100 chunks
differ. Between two vanilla worlds, measured the same way, 1550 differ.

### Seams

The verifier walks every edge and compares the top of the ground in the two columns of cells that touch across the
diagonal. Mean step in blocks: 0.29 to 1.58 across an edge, 0.21 to 0.64 between neighbors along a face. The worst edge
is north-east, with a 95th percentile of 10. The steps are places where one face has ground and the other water or air.
Likely causes, not separated yet: carvers and aquifers are laid out per face region, and interpolation cells are upright
on each face. On a flat cube every edge has a step of 0.

No one has compared this with upstream on 26.3. Screenshots of three edges from both faces, taken before structures were
ported, showed the same coastlines, mirrored.

### Structures

A Tiny cube is too small for many structures: `/locate` found stronghold, mineshaft, shipwreck, cold ocean ruin and
ruined portal there. A locate-only run on a 128-chunk cube also found villages (all but snowy), outpost, monument, trial
chambers, ancient city, igloo, jungle temple, warm ocean ruin, fortress, bastion and Nether portal. It did **not** find a
snowy village, desert pyramid, swamp hut or mansion. Whether the seed has none that fit or something rejects them is not
known. Some searches took up to 40 s.

### Speed

125 s to generate the Tiny cube on 4 cores; vanilla took 131 s for the same seed and chunk positions, one run of each.
Before `SurfaceCache` it took 390 to 410 s.

The cache does not change the terrain. Two cubes, 7 chunks wide and 24 chunks wide with other climate, land and rounding
settings, were compared with the build before it: all 15 router functions at 36000 points, the ground of 1000 columns and
the blocks of 35 chunks before their features, in the overworld and the Nether. All were equal.

As upstream, a new world of up to 32 chunks generates whole before the first player joins. On a Tiny cube the whole cube,
20184 chunk columns, takes 327 s on a server with 4 cores. Before `SurfaceCache` it took 596 s, and the spawn face alone,
8236 columns, 310 s.

The pre-generation now also does the last step of a chunk, the updates of its fluids and plants, and waits until all
chunks are saved, as upstream. Before, that step ran when a player first came near. On a cube of 16 chunks with the spawn
face pre-generated, 6700 columns, the saved world had 208998 blocks that waited for it, and now none in the columns that
were asked for. It did not get slower: 281 s, and 293 s before, with both servers on the same 4 cores at once. The server
no longer saves chunks that are still being made.

The map for the view from space reads the ground of up to 55296 columns once per world. It ran on every core from the
moment the first player joined, and on a cube of 7 chunks it was not done after 8 minutes on 4 cores. It now takes one
thread, starts with the pre-generation when there is one, and has cells of at least 4 blocks. On a new cube of 7 chunks,
pre-generated whole, with Sodium, Lithium and Distant Horizons on the same 4 cores:

| | Before | Now |
|---|---|---|
| Pre-generation, 9600 columns | 314 s | 201 s |
| Map done after the player joins | over 480 s, on about 3 cores | 49 s, on one core |

A world that closes before its map is done starts the map over. The frame rate was not measured, for lack of a GPU.

### Structures past an edge

A structure that reaches past an edge now asks the next face for the height of the ground there. The first builds got the
bottom of the world (-64) for most of those columns. Chunks generated by those builds keep their structures. A game test
compares the heights on both sides of an edge of each face. No structure of a new world was looked at.

### Water that did not settle at an edge

Two causes, both in the update that a new chunk gives its marked water when it first ticks:

- Water was marked before the space outside the wedge was cleared. Vanilla sets the block of each mark again, and the cleared
  air went across the seam into the sea of the next face. In 61 chunks at wet edges, 4036 water sources were lost.
  `LevelChunkMixin` skips the marks outside the wedge.
- The sea that replaces blocks of the aquifer near an edge had no marks of its own, and hung over caves. `SeamFluidPicker` now
  marks it, and all fluid at the diagonal.

After both, a fluid tick of all 72158 fluid blocks in 66 chunks at other edges, where the next face loaded later, changed
none of them. Two game tests cover this. Chunks that were already visited keep their holes. Lava and the Nether were not
looked at.

## Not ported

- Hoodoo and iceberg tapering at the wedge walls (`MaterialSystemMixin`). Cosmetic.
- `LegLanding`, which settles structure supports on the ground across a seam. Ported in Phase 6.
- Structure maps, biome maps and the loading screen. Phase 9.
- Tectonic support. Ported in Phase 10, see [phase10-compat.md](phase10-compat.md).

## Not checked

- The Cubism world type picked in a client's create-world screen, after these changes.
- A full generation run of any size but Tiny.

## Looking at the edges

The verification run leaves its world in creative mode with cheats on. Copy `neoforge/run-verify/world` into
`neoforge/run/saves`, open it, and go to spectator. On the UP face of a Tiny cube the edges are at x = 192, x = -192,
z = 192 and z = -192:

```
/gamemode spectator
/tp @s 150 120 0 -90 35
```

A client shows only the face it is on, so the ground ends in a wall at the edge.
