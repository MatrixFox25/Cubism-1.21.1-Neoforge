# Cubism Backport (unofficial)

A backport of [Cubism](https://github.com/CoolpickB/Cubism) by Coolpick to Minecraft 1.21.1 on NeoForge.
Cubism makes the overworld a finite cube planet in space.

This project is not made or supported by Coolpick. Report problems with it here, not upstream.

## Status

**Work in progress, a test build.** The six faces generate, blocks, redstone, fluids and light work across the edges,
and entities and players cross them with their gravity. The client draws the next faces, the sky with its own time of
day on each face, and the planet from space. The Customize screens, the mod settings, cube coordinates in commands and
F3, and the extra item sources are ported. Sodium 0.8.12 or later, Iris 1.8.14-beta.1 or later, Lithium and Distant
Horizons 3.5.0 or later work. So do Chunky, terrain mods, such as Terralith, Tectonic and Biomes O' Plenty, structure
mods, such as those of YUNG, and performance mods, such as Entity Culling, More Culling, ImmediatelyFast, FerriteCore,
ModernFix, ServerCore, Alternate Current and C2ME. Of the shader packs, only Complementary Unbound r5.10.1 follows the
shape of the cube. The ships of Sable, and with them Create Aeronautics, fly over the edges. The shafts, pipes, belts,
tracks and trains of Create go over them too, and so do the wires of Create: Power Grid, Crafts & Additions, New Age,
The Factory Must Grow, Electro Energetics and Pantographs & Wires, the beams of Create Optical, the chains of Vertical
Chain Conveyors and More Conveyor and Bits 'n' Bobs, the tubes of Hypertubes, the cable cars of Ropeways, the coasters
of Coasters Simulated, and the ropes of Aeronautics with the cables of Aero Cables. Xaero's Minimap and World Map,
Sound Physics Remastered and Simple Voice Chat work across the edges. The Lost Cities builds its cities on every face.
Immersive Portals loads the faces across the edges, but its portals are untested.
ScalableLux and Moonrise do not work, and the game refuses to start with them. See [docs/phase10-compat.md](docs/phase10-compat.md) for the mods that were tried.
Support for other mods, such as Voxy, is missing, and much is untested. See [docs/phase7-9-progress.md](docs/phase7-9-progress.md),
[PORTING-PLAN.md](PORTING-PLAN.md) for the phases and [PORTING.md](PORTING.md) for the state of each file.

## Build

Requires Java 21.

```bash
./gradlew build
```

The jar is in `neoforge/build/libs`.

```bash
./gradlew :neoforge:runGameTestServer
```

This starts a test server with a cube world and runs the game tests, see [docs/phase6-seams.md](docs/phase6-seams.md).
Check that the log says that all required tests passed.

## Test

`./gradlew build` runs the unit tests. They compare the cube math with `common/src/test/resources/golden.txt.gz`, the
output of the original mod on Minecraft 26.3. `tools/golden.sh` writes that file again.

```bash
./gradlew :neoforge:runVerifyWorld
```

This generates a whole cube on a dedicated server in `neoforge/run-verify`, checks the wedges and the seams and prints
lines that start with `VERIFY`. It takes about 10 minutes on 4 cores. See [docs/phase5-worldgen.md](docs/phase5-worldgen.md).

## License

MIT, as upstream. See [LICENSE](LICENSE).
