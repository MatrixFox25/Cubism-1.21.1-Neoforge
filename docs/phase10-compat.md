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
- A client with Lithium and Sodium together.

```bash
./gradlew :neoforge:runGameTestServer -Plithium
```

### Not checked

- The speed, other versions, and whether `mixin.block.fluid.flow` breaks water: the game tests did not show it.
