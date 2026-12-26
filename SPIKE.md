# Throwaway branch: Phase 4 rendering spike

Do not merge. The findings are in `docs/phase4-rendering.md` on `neoforge-1.21.1`.

```bash
./gradlew :neoforge:runSpike
```

The client makes a void world, builds two faces of a tiny cube, flies the camera past the edge, saves screenshots to
`neoforge/run/screenshots`, logs frame times (lines with `SPIKE`), and quits. To test with Sodium, put its jar in
`neoforge/run/mods` first. A Gradle dependency on the Modrinth jar does not load Sodium.
