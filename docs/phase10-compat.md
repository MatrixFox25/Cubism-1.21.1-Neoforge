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
- A real GPU, a large cube, edges other than up to east, two players, and shader packs.
- Ground of the camera face that still loads does not hide the next face behind it, as it does without Sodium.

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
- Frame rate, a real GPU, larger cubes, two players, distant terrain sent by a server, and shader packs. Iris is not ported.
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
