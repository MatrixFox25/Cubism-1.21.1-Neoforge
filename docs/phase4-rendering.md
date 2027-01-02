# Phase 4: drawing a turned face

**Result: go.** The vanilla 1.21.1 renderer can draw a neighbor face turned onto the side of the cube. Sodium is not
required. The code is on the throwaway branch `spike/phase4-render`.

![The EAST face turned down the side of the cube, seen from the UP face](phase4-turned-face.jpg)

Two faces of a 7-chunk cube with hand-built terrain. White is the UP face, orange is the EAST face. The blue lines lie
at constant cube Z and run unbroken over the edge.

## What was checked

- All 448 neighbor sections compiled and drew.
- Screenshots from 11 camera positions, above, beside and at the edge: no holes, the faces meet, and features on the
  neighbor face point out of the side of the cube.
- Solid blocks, leaves, glass and water.
- The same run with Sodium 0.8.15: the same picture. Sodium draws the near face, and the turned face still goes through
  the vanilla section compiler.

## Hook points that worked

| Need | Hook |
|---|---|
| Keep neighbor chunks on the client | Mixin on `ClientChunkCache.replaceWithPacketData` and `getChunk`, with a map beside the view range |
| Send them | `ClientboundLevelChunkWithLightPacket` for each chunk; light arrived with it |
| Build meshes | `new SectionRenderDispatcher.RenderSection(-1, x, y, z)` and `compileSync`. Index -1 stays out of the occlusion graph |
| Draw | NeoForge `RenderLevelStageEvent`, one stage for each block layer. No mixin in `LevelRenderer` |
| Turn | Model view matrix times the rotation of `SeamLayout.motion`; `CHUNK_OFFSET` turned back into section axes |

## Frame times

Measured in this container with a **software renderer** (llvmpipe, 1280x720), from a position where the turned face
about doubles the terrain on screen. Median of 240 frames, three rounds each. **They say nothing about a real GPU.**

| | Without the turned face | With it | CPU time in the spike's draw call |
|---|--:|--:|--:|
| Vanilla | about 8 ms | about 16 ms | about 5 ms |
| Sodium | about 8 ms | about 15 ms | about 5 ms |

To do: run `./gradlew :neoforge:runSpike` on a computer with a GPU and record the same lines here.

## Not solved by the spike (work for Phases 6 and 8)

- **Fog.** 1.21.1 measures terrain fog as a cylinder in the axes of the section, so on a turned face the cylinder lies
  on its side. This needs a shader change.
- **Translucency.** Neighbor water and glass are sorted once, at compile time.
- **Updates.** Meshes are built once, on the render thread. Block and light changes do not rebuild them.
- **Culling.** Only the view frustum. There is no occlusion culling, and no view area that follows the player.
- **Light at the edge.** Each face keeps its own vanilla shade, with no blend across the edge.
- **Seam blocks.** Blocks at the diagonal do not read across it (`RenderSectionRegion` work).
- **Not tried:** entities, block entities, particles, shader packs, animated textures under Sodium, a large cube, more
  than one neighbor face, a viewer on another face.

## A planet drawn by another mod

`CubeSky.setSpaceView` takes a `SpaceView` of an add-on that lets players leave to a dimension of its own. High over the cube,
it can then draw the planet and its air in place of Cubism, so that both sides of the way out look the same. It says for each
frame how much of its view shows, by the height of the camera. At 0 nothing changes, and there is no view without such a mod.
The stars and the sun stay those of Cubism. With a shader pack the view is not used.

## Sunlight over the air

Up to the top of the stratosphere the light goes by the local time below, so a tower and a player on it look alike. From there
it goes to full sunlight over 256 blocks: no night and no weather. Without that, a player high over the night side was dark with
nothing between them and the sun. `CubeTime.sunlight` gives the share. The stacked lightmap has 17 more maps for it, as each
entity, block entity and particle has its own height. The shadow of the planet is left out. A ship of Sable takes the light of
the camera, as before. With a shader pack only the one lightmap is used, and it goes by the height of the camera.

## Open space of another mod

`OpenSpace.setLevels` takes a rule of an add-on that says which levels are open space. There is no cube in them, but a player
floats in them as in the space region past the exosphere:

- The view keeps the free frame of `CubeFlight`. Nothing turns it but the mouse. A player who changes between the space region
  and open space keeps the frame and the screen up, so the view does not roll on the way. Someone who comes there in another way,
  as by a command, starts with the view that the screen last had.
- Flight, and the swim of a player who does not fly, go by that frame. So does the swim past the exosphere of a cube now. It went
  away from the center of the cube before, which was not up on the screen after a way around the planet.
- The body of the player turns with the view, about its middle.

The level itself has to be without gravity. Cubism changes only the local player there, nothing for other entities and nothing
on the server. Without such a mod nothing changes but the swim past the exosphere.

Checked with an add-on and Immersive Portals Revamped 2.10.8: ten crossings in flight over the up, east and down faces and over an
edge. The camera turned by less than 0.1 degrees and jumped by less than 0.0001 blocks. Not checked: how the body of another
player looks there. Its client sends no frame of the view.
