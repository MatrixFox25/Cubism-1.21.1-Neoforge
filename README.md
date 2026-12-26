# Cubism Backport (unofficial)

A backport of [Cubism](https://github.com/CoolpickB/Cubism) by Coolpick to Minecraft 1.21.1 on NeoForge.
Cubism makes the overworld a finite cube planet in space.

This project is not made or supported by Coolpick. Report problems with it here, not upstream.

## Status

**Work in progress, an early test build.** A server with `level-type=cubism\:cube` generates the six faces of a Tiny
cube. Blocks, redstone, fluids and light work across the edges, entities and players cross them, and the client draws
the next faces. The sky and planet view, the world border, the Customize screens and the cube commands are missing, and
much is untested. See [docs/phase7-9-progress.md](docs/phase7-9-progress.md), [PORTING-PLAN.md](PORTING-PLAN.md) for
the phases and [PORTING.md](PORTING.md) for the state of each file.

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
