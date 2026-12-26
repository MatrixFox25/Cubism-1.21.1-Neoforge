# Cubism Backport (unofficial)

A backport of [Cubism](https://github.com/CoolpickB/Cubism) by Coolpick to Minecraft 1.21.1 on NeoForge.
Cubism makes the overworld a finite cube planet in space.

This project is not made or supported by Coolpick. Report problems with it here, not upstream.

## Status

**Work in progress. The cube math is ported and tested, and a test showed that the 1.21.1 renderer can draw a turned face. The mod loads and does not change the game yet.** See [PORTING-PLAN.md](PORTING-PLAN.md) for the
phases and [PORTING.md](PORTING.md) for the state of each file.

## Build

Requires Java 21.

```bash
./gradlew build
```

The jar is in `neoforge/build/libs`.

```bash
./gradlew :neoforge:runGameTestServer
```

This starts a test server and runs the game tests. Check that the log says that all required tests passed.

## Test

`./gradlew build` runs the unit tests. They compare the cube math with `common/src/test/resources/golden.txt.gz`, the
output of the original mod on Minecraft 26.3. `tools/golden.sh` writes that file again.

## License

MIT, as upstream. See [LICENSE](LICENSE).
