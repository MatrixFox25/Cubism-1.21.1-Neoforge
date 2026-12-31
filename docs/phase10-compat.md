# Phase 10: other mods

## Sodium

Sodium 0.8.12 to 0.8.15 for 1.21.1 works. The game refuses to start with an older one: 0.6 has other internals.

As upstream, each face of the cube has a Sodium section manager of its own (`SeamFaces`). The one of the camera face is
Sodium's, and the others draw from where the camera would be in their face, turned onto the side of the cube. `TurnedFaces`
then draws only the entities and block entities of the other faces. What differs from upstream:

- The light of the faces comes from the stacked lightmap of `FaceLightmaps`. The vertices of Sodium have no free bits for
  the weights at an edge, so `TerrainShaderPatch` works them out in the shader.
- Sodium draws no ground further below the camera than the view distance, and a planet from space was empty. The distance
  now grows as the fog clears with the height.
- `pack.mcmeta` tells Sodium that `light.glsl` is no problem, or it warned about the mod on the title screen.

### Checked

All runs used a Tiny cube and software rendering. The screenshots were compared with runs without Sodium by eye.

- 0.8.15: the scenes of `-Pedges`, the whole client test, and a tour with a night edge, the Nether, the End and back.
- 0.8.12: the scenes of `-Pedges`, with the jar built for 0.8.15. 0.8.13 and 0.8.14 were only compiled against.
- 0.6.13: the game stops with the message that names the version it needs.

```bash
./gradlew :neoforge:runClientTest -Pedges -Psodium
```

### Not checked

- Frame rate and memory. Each face that loads starts build threads of its own, as upstream.
- A real GPU, a large cube, edges other than up to east, and two players. For shader packs, see Iris.
- Ground of the camera face that still loads does not hide the next face behind it, as it does without Sodium.

## Iris

Iris 1.8.14-beta.1 works. The game refuses to start with an older one, which needs Sodium 0.6. Iris itself does not start
without Sodium.

As upstream, Cubism edits one shader pack while Iris loads it: **Complementary Unbound r5.10.1** (`CubeShaderPatch`). Its sky,
sun, time of day, light, shadows, fog, clouds and aurora then follow the cube. Other packs load without the edits. They get
the sun of the cube, but take the world for flat. What differs from upstream:

- The programs of the pack get the frame of a folded face as loose uniforms (`IrisFaceUniforms`), as 1.21.1 has no uniform
  buffers. `IrisSodiumShaderMixin` does this for the terrain of Sodium and `IrisLodProgramMixin` for Distant Horizons.
- Two edits found nothing in r5.10.1, and are fixed: the shadow of the clouds, and the colored light at a crossing.
- One edit is new: the pack draws no distant water with only sky behind it, so the sea of Distant Horizons was gone near an
  edge.
- The planet draws into the sky buffer of the pack with the shader of Cubism (`IrisLink`), under the clouds of the pack.
- With a pack, the sky of vanilla draws, turned to the sun of the cube. The stacked lightmap is off, as no pack knows it.
- The parts for Voxy are left out. There is no Voxy for 1.21.1 on NeoForge.

### Checked

All runs used a Tiny cube, Sodium 0.8.15 and software rendering. The screenshots were judged by eye beside runs without Iris.

- The scenes of `-Pedges` with the pack: ground, water, glass and entities over an edge, the walk and the ride over it.
- The same scenes with Iris and no pack: they match the run without Iris.
- Rain, evening, night, the Nether, the End and the way back, and the planet from space by day and by night.
- The three cloud styles of the pack: Unbound, Reimagined and the clouds of vanilla.
- Distant Horizons 3.5.0 with the pack: the same scenes, and distant ground and water at full detail near an edge, at day and
  in the evening, and from space. On the software renderer the detail took about four minutes to come. Until then, the ground
  is flat tiles, as without Iris.
- Every edit of the pack finds its place in r5.10.1, but for those that are only for Euphoria Patches.
- 1.8.12: the game stops with the message that names the version it needs.

```bash
./gradlew :neoforge:runClientTest -Pedges -Psodium -Piris -Pshaders
./gradlew :neoforge:runClientTest -Pedges -Psodium -Piris -Pshaders -Pdistanthorizons
```

`-Pshaders` downloads the pack from Modrinth. Without it, Iris runs with no pack.

### Known limits

- The last rows of blocks before an edge, which belong to the next face, are brighter than the ground beside them. From the
  code, their tops count as walls on that face, and the pack gives walls more light. The edits of upstream do the same.
- The clouds of vanilla overlap by a cell or two at the edges, as the program of the pack does not cut them there.
- With a pack that is not edited, every face has the time of day of the camera face.
- From its code, entities on the other faces cast no shadow.
- In orbit there is no glow of air around the planet.
- In two of three runs of `-Pedges`, the hand was black for the first seconds in the world. The cause is not known.
- The log has warnings about `BIOME_PALE_GARDEN` and other names. The pack asks for things that are newer than 1.21.1.

### Not checked

- Frame rate, a real GPU, larger cubes, edges other than up to east, and two players.
- The aurora and the colored light of the pack. No screenshot shows them.
- Upstream on 26.3 with the same pack, side by side.
- Most options of the pack, Complementary Reimagined, Euphoria Patches, and every other pack.

## Lithium

Lithium 0.15.4 works. `neoforge.mods.toml` turns off the seven options that upstream turns off, because they take over the
collisions, hoppers and redstone that Cubism changes at the edges. The port also turns off `mixin.block.fluid.flow`: from
the code, that water looks for the way down in the storage past an edge, not on the next face. Lithium lists the options in
its log. Everything else of Lithium stays on.

### Checked

- All 32 game tests. Without the options, the tests of the border, of redstone and of hoppers failed.
- A client with Lithium, Sodium and Distant Horizons together, see below.

```bash
./gradlew :neoforge:runGameTestServer -Plithium
```

### Not checked

- The speed, other versions, and whether `mixin.block.fluid.flow` breaks water: the game tests did not show it.

## Performance mods

Most performance mods need nothing from Cubism. These did:

- **Entity Culling** 1.12.3: it traces from the camera through storage, where another face lies far away. An entity or a block
  entity of another face is now never culled. Entity Culling also gives an entity that vanilla does not draw only a part of
  its tick, and the mobs that `TurnedFaces` draws walked over the next face without turning their bodies.
- **More Culling** 1.0.11: it compares the camera with the stored place of signs, item frames and beacon beams. These culls are
  off while the other faces draw, and stay on for the face of the camera.
- **BadOptimizations** 3.0.3: `neoforge.mods.toml` turns off its caches of the sky color and of the lightmap. Each face has its
  own time of day, and these caches keep one color and one light.
- **Alternate Current** 1.9.0: its redstone dust ended at an edge. It now goes over the edge.
- **ServerCore** 1.5.19: its activation range, which is off by default, measured in storage, so mobs across an edge stood still.
  It now measures over the edge.
- **C2ME** 0.4.0-alpha.0.124: the game stopped while a world loaded, because Cubism put its terrain into functions that C2ME had
  compiled already.

The game refuses to start with **ScalableLux** and **Moonrise**. ScalableLux brings the light engine Starlight, which reads a
square of chunks in storage. Its light ended at an edge, and the world would have kept that light. Moonrise holds the same
engine and replaces the code of explosions that Cubism changes, so the game stopped while it started.

### Checked

All runs used a Tiny cube, and the clients software rendering. The game tests passed with each of these mods alone:

- With the changes above: Alternate Current and C2ME, with a new test for dust on glass at an edge.
- Before the changes above, without a failure: Lithium (see above), FerriteCore 7.0.3, ModernFix 5.29.2, ServerCore,
  Krypton FNP 0.2.28.1, Noisium Forked 2.7.0, zfastnoise 1.0.13, Clumps 19.0.0.1, AI Improvements 0.5.3, Saturn 0.1.5,
  Ksyxis 1.4.6, Structure Layout Optimizer 1.0.14, Does It Tick 2.0.2, Immersive Optimization 0.3.1, Packet Fixer 3.3.1,
  Let Me Despawn 1.26.11.1, FastEvent 1.1.2 and More Culling.

They also passed with Lithium, FerriteCore, ModernFix, ServerCore, Alternate Current, Krypton FNP, C2ME and Clumps together.

The scenes of `-Pedges` ran with each of these mods, and the screenshots were compared by eye with a run without mods:

- Entity Culling, More Culling, BadOptimizations, ImmediatelyFast 1.6.16, Dynamic FPS 3.11.4, Particle Core 0.3.3,
  Cull Leaves 4.1.1, Gnetum 3.3.8, AsyncParticles 21.1.5.1-alpha.3 and OBE 2.0.0-beta.10
- With Sodium 0.8.15: Sodium Extra 0.9.7, Better Block Entities 1.3.5, Flerovium 1.2.1 and Sodium Leaf Culling 2.0.2
- Together: Sodium, Sodium Extra, Lithium, Entity Culling, More Culling, BadOptimizations, ImmediatelyFast, Dynamic FPS,
  Particle Core, FerriteCore, ModernFix, ServerCore, Alternate Current and Clumps

Three changes were also compared with runs that left them out, by code that is not in the mod:

- Entity Culling: a cow on the east face turned its body with the change, and did not without it.
- More Culling: signs on the south face kept their text with the change, and one in each view lost it without.
- ServerCore with its activation range on: a pig across an edge stayed active with the change, and not without it.

```bash
./gradlew :neoforge:runGameTestServer -Palternatecurrent -Pservercore
./gradlew :neoforge:runClientTest -Pedges -Pentityculling
./gradlew :neoforge:runClientTest -Pedges -Pbadoptimizations
```

### Known limits

- Entity Culling and Better Block Entities save nothing on the other faces: `TurnedFaces` draws what lies there without them.
  From its code, a block entity that Better Block Entities puts into the terrain draws twice there.
- From its code, Immersive Optimization takes the distance to block entities, and in single player what the camera sees, in
  storage. Things across an edge may tick less often.

### Not checked

- The speed. No run measured whether these mods make a cube faster.
- Item frames, maps and beacon beams with More Culling. Only signs were looked at.
- Other versions, a real GPU, two players, a client on a server with these mods, and options other than the defaults, except
  for the activation range of ServerCore.
- What the mods do in a cube world outside the scenes and the tests, such as the particles of Particle Core and AsyncParticles.

## Distant Horizons

Distant Horizons 3.5.0 works. The game refuses to start with an older one: the ground search that Cubism changes is new in
3.5.

As upstream, the terrain of each face draws once with the camera turned into that face (`DhFaces`), the detail and the load
order go by the distance on the cube, and the terrain outside the faces is not made. What differs from upstream:

- On 1.21.1 Distant Horizons draws with OpenGL. `GlShaderMixin` patches its shaders as they load, and `GlTerrainShaderMixin`
  sets the values of each face. The mixins of upstream for the renderer of 26.3 have no use here.
- The light of the faces comes from the stacked lightmap of `FaceLightmaps`, with the same shader code as for Sodium.
- The quick first pass uses the ground of the cube (`RoughHeightFinderMixin`). Distant Horizons would build a generator of
  its own for it that knows no cube.
- The spyglass gives no extra detail on the cube: its cone lies in storage.
- Ground of Minecraft with no distant terrain behind it yet stays. Distant Horizons fades it into the sky, and from high up
  the ground was gone until its distant terrain came.

The six faces lie in a row in storage, and Distant Horizons keeps a square around the player. All six show only when the
square holds the row. Its default radius of 256 chunks is enough for cubes of up to 48 chunks. A cube of 80 needs 342, one
of 128 needs 486 and one of 256 needs 870. With less, the faces furthest along the row are missing.

### Checked

All runs used a Tiny cube, 3.5.0 and software rendering. The screenshots were judged by eye.

- The six faces from the ground, over an edge, at dusk and from space, from above and from below, once with only the quick
  first pass and once with chunks. The same with Sodium and Lithium.
- The scenes of `-Pedges`, compared with a run without the mod, and one place each in the Nether and the End.
- A dedicated server starts with it and finds its structures. No client joined that server.
- 3.4.1: the game stops with the message that names the version it needs.

```bash
./gradlew :neoforge:runClientTest -Pedges -Pdistanthorizons
```

### Not checked

- The game tests: Distant Horizons does not start on the server of the game tests.
- Frame rate, a real GPU, larger cubes, two players, and distant terrain sent by a server. For shader packs, see Iris.
- In the End, dark pillars stand far out in the void. From its code, the quick first pass of Distant Horizons repeats the
  obsidian pillars there as if they were trees. Nothing of Cubism runs in the End, but no run without Cubism confirmed it.

## Chunky

Chunky 1.4.23 works. On a cube, `/chunky selection` and the default selection are the rectangle of storage that holds the
six faces, so `/chunky start` makes the whole cube (`CubeBorder`). The Nether has a rectangle of its own:

```
/chunky start
/chunky world minecraft:the_nether
/chunky start
```

Between the faces lie chunks with nothing in them. Chunky makes those too, but they are quick.

### Checked

- A dedicated server with a Tiny cube: the overworld (20,591 chunks) and the Nether (4,239 chunks) ran to 100%.

### Not checked

- Larger cubes, other shapes and patterns of Chunky, and the screens of Chunky's map add-ons.

## Terrain mods

A cube has noise settings of its own, `cubism:seam` and `cubism:seam_nether`. They used to hold a copy of the terrain of
vanilla, so a terrain mod did nothing on a cube. Now they take everything but the height from the settings of vanilla that
the mods and data packs change (`CubeTerrain`). When a data pack replaces the whole overworld or Nether, the cube stays and
takes the biomes and the terrain of the pack. Without a terrain mod, the terrain stays as it was.

Terrain on a cube reads its noise by the place on the cube, not in storage, or it would end at the edges. Cubism knows the
functions of vanilla. For the functions of other mods, a compat mixin implements `PlacedFunction`:

- **Lithostitched** 1.8.1: its noises, cells, shifts and axes, the biomes that it injects, and its structure pools.
- **Tectonic** 3.0.28: its noise.
- **TerraBlender** 4.1.0.8: the regions, which are flat, become cells of a 3D pattern that the cube cuts (`CubeRegions`).

A mod with a function of its own that reads the position, and that is not in this list, has a break in its terrain at the
edges.

The Nether can be up to 256 high, as with Amplified Nether. A Nether that does not start at Y 0 or that is higher keeps the
terrain of vanilla, and the log says so.

### Checked

All on a dedicated server with a Tiny cube and one seed. For each set, up to 2,000 points on the edges were computed from
both faces, and every terrain function gave the same value on both.

- Tectonic with Terralith
- Biomes O' Plenty with Regions Unexplored
- Oh The Biomes We've Gone with Continents and Amplified Nether
- Terralith with Continents, Geophilic, Incendium and Nullscape
- Nothing but Lithostitched, and no mod at all: the same surface and terrain functions as before this change, compared at
  each column

Whole worlds, the overworld and the Nether, were made with two sets, without an error:

- Terralith, Tectonic, Towns and Towers, Moog's Voyager Structures and four of YUNG's mods. A client joined this world, and
  the floating islands of Terralith went on over an edge.
- Biomes O' Plenty, Amplified Nether and When Dungeons Arise. The ground meets at the edges as in vanilla.

A world with Terralith and YUNG's strongholds and fortresses was still a cube after a restart.

### Not checked

- The option "smoother scaling" of Tectonic, which has a mixin of its own, and every other option of these mods.
- Other sizes of the cube, except for the starts of structures below, the frame rate, and the time to make a world.
- A data pack that replaces a whole dimension, in a world of its own. A game test covers how the cube takes it.
- The End. It is not a cube, so Nullscape and other mods for the End need nothing from Cubism.
- The biome sizes on the Customize screen: they know only the biomes that the screen lists.
- Generators that replace the chunk generator of vanilla. They make no cube.

## Structure mods

Structures of data packs use the types of vanilla and need nothing. Many mods have a jigsaw structure type of their own.
`StructureKinds` knows one by its fields: it holds the template pool that it starts from. Such a structure now stands on the
ground, folds over an edge and keeps its rooms whole, like a village. The placers of YUNG's API and Moog's Structure Lib take
the same rule as the one of vanilla by a compat mixin.

Some mods replace strongholds or Nether fortresses, and turn those of vanilla off. They spread them over an endless world,
and a small cube had none, so there was no way to the End. A cube now puts them where it guarantees those of vanilla. This
holds for every structure that an eye of ender leads to, and for every Nether structure in which blazes spawn. A stronghold
on a cube also generates in biomes that the mod leaves out.

### Checked

The starts of every structure set were made on cubes of 24 to 64 chunks, without an error, with these mods:

- YUNG's Better Dungeons, Mineshafts, Nether Fortresses and Strongholds
- Moog's Voyager Structures and When Dungeons Arise
- ChoiceTheorem's Overhauled Village and Dungeons and Taverns
- Towns and Towers, Explorify, Structory and Structory: Towers

YUNG's Better Strongholds had a stronghold with its portal room for each of 40 seeds on a Tiny cube, and `/locate` found it,
also with Terralith and after a restart. `/locate` found YUNG's fortress in the Nether.

```bash
./gradlew :neoforge:runGameTestServer -Plithostitched
```

### Known limits

- YUNG's Better Nether Fortresses writes its legs past Cubism. A leg that stands past the edge of the ground ends in the air
  at the edge of its face, and does not go on to the next face as those of vanilla do.

### Not checked

- The buildings by eye. The runs count pieces and cut pieces, not how a building looks at an edge.
- Large structures that are not made from template pools. They must fit on one face, so they are rare on a small cube.

## Maps

Xaero's Minimap 26.6.0 and Xaero's World Map 1.47.0 work, alone and together. They read the world as it is stored: the six
faces lie in a row along X, each seen from above. As upstream:

- The marker of a waypoint on another face shows in the world where that place shows, with the distance to there.
- A teleport to a waypoint gives the command the cube coordinates that it reads.
- In space, which is stored 10 million blocks away, the maps put the player beside the row of faces.

What differs from upstream:

- "Teleport here" of the world map also gives cube coordinates (`MapTeleporterMixin`). It went to the wrong place.
- A teleport to another dimension uses the cube of that dimension. The cube of the Nether is smaller.

### Checked

All on a Tiny cube with software rendering, with both maps together and with each alone. "Without" is a run without
the mixins of this section. The place looked at was past the edge between the up and the east face.

| | With | Without |
|---|---|---|
| Marker of a waypoint on the east face, seen from the up face | at the block | 277 blocks beside it |
| Teleport to that waypoint, and to that place on the world map | at the block | in space |
| Teleport to a place on the east face of the Nether on the world map | at the block | 313 blocks above it |
| Place of a player in space on the maps | beside the faces | 10 million blocks away |

```bash
./gradlew :neoforge:runClientTest -Pedges -Pxaerominimap -Pxaeroworldmap
```

### Known limits

- From their code, the maps show no neighbor across an edge. The minimap is empty past the edge of a face, its radar shows no mob of the next
  face, and a waypoint there points along the row of faces.
- The maps show and keep the stored coordinates, not the cube coordinates of the F3 screen. A waypoint typed in with
  coordinates from F3 is right only on the up face.
- One of the five runs with the minimap stopped while it joined the world. The minimap asks for the folder of a single player world while the server
  does the same, and vanilla does not allow that at the same time. No code of Cubism was part of it.

### Not checked

- Teleports to a waypoint in another dimension, a death point, shared waypoints, cave maps, and other edges and sizes.
- A client on a server, and the options of the maps other than the defaults.

## Sound mods

Sound Physics Remastered 1.5.5 and Simple Voice Chat 2.6.28 work, as upstream. Cubism already plays the sounds of the next face
from where that face shows.

- **Sound Physics Remastered**: its rays now go on over an edge, so walls and ground there muffle and echo. This holds for the
  copy of the level that it reads and for its option "unsafe level access".
- **Simple Voice Chat**: the server measures the range of a voice over the edge, and the client plays the voice from where the
  speaker shows. The server needs Cubism for the first and the client for the second.

### Checked

- Game test: a player past an edge hears a voice 24 blocks away, and not one with a range of 15 blocks. It fails without the
  change. The other game tests pass with the mod.
- Client, up face, with sounds from the east face: the rays of Sound Physics meet the ground of the east face, and air without
  the change. A sound that it traces again starts where the place shows. A voice packet with a place on the east face plays
  from where that shows.
- The scenes of `-Pedges` with Sound Physics alone, and with it, Simple Voice Chat and both maps together.

```bash
./gradlew :neoforge:runGameTestServer -Pvoicechat
ALSOFT_DRIVERS=null ./gradlew :neoforge:runClientTest -Pedges -Psoundphysics -Pvoicechat
```

`ALSOFT_DRIVERS=null` is for a computer without a sound card, where the sound engine does not start.

### Known limits

- From its code, a recording of Simple Voice Chat takes the stored place of a voice that has a fixed place, such as one of an
  add-on. It takes the right place for the voices of players.

### Not checked

- By ear: there was no sound card and no microphone. The checks read positions and blocks, not sound.
- Two real players who talk. The client check hands a packet to the part that plays it, and it was a packet with a place, not
  one of a player.
- Groups, whispering, add-ons of Simple Voice Chat, and options of both mods other than the defaults and those above.
