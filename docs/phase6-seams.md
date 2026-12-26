# Phase 6: seams on the server

On a dedicated server, blocks, light, redstone, fluids and containers now work across the edges of a cube, and a player
gets the chunks of the faces next to the one it stands on. A client still shows only the face it stands on (Phase 8),
and no entity crosses an edge (Phase 7).

## What was ported

- `seam`: reads of blocks past a wedge, neighbor and shape updates, block and sky light, comparators, hoppers, chests,
  pistons, rails, redstone wire, fluids, mushroom and plant spread, explosions, game events.
- Chunk tracking: the view of a player includes the chunks across an edge. Seam chunks are held by the ticket types
  `cubism_seam` and `cubism_seam_simulation`.
- Network: the seam layout and moving piston blocks. Both are registered for the client too, without rendering.
- `LegLanding`, left over from Phase 5: a structure support past the edge of the ground goes on into the next face.

## Differences from the original

| Original (26.3) | Backport (1.21.1) |
| --- | --- |
| `RedstoneWireEvaluatorMixin` | No evaluator class. `RedstoneWireMixin` hooks `RedStoneWireBlock`. |
| `ServerExplosionMixin` | `ExplosionMixin` on `Explosion`. |
| A separate mixin for mushrooms did not exist | `MushroomSpreadMixin`. |
| A seam ticket can load a chunk without ticking it | A region ticket of 1.21.1 also ticks the blocks of the chunk. |

`SeamRails` is new: it holds the rail shape logic that 26.3 has on its own classes.

## Known limits

- The loot of a mob that an explosion kills across a seam drops at the place where the explosion saw it, not where the
  mob stood.
- A multiplayer client over a real network was not tried. A single player client opened a generated cube world.
- The saved legs of structures were not tested across a server restart.
- How much the extra chunk ticking costs was not measured.
- Time of day is the same on every face. The per face time (`CubeTime`) belongs to the sky work.
- Commands (`SpreadArea`), item aim and everything about crossing are not ported.

## Tests

```bash
./gradlew :neoforge:runGameTestServer
```

The test server normally makes a flat world. `GameTestServerMixin` swaps in the cube preset when the system property
`cubism.gametest.cube` is set, which the `gameTestServer` run does. It does nothing otherwise.

`SeamTests` builds its contraptions in the air at the edge between the up and east faces of a Tiny cube:

- redstone dust in both directions, repeater, comparator on a chest, observer, hopper into a chest, powered rail, piston
  and sculk sensor
- water flowing over the edge, and block light
- sky light of 15 at the surface of all six faces
- the chunk view of a player next to an edge
- a structure leg that ends up on the next face

Only that one edge is tested in the game. The other edges share the same transforms, which the unit tests compare with
the original.
