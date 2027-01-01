# Cubism backport to NeoForge 1.21.1

Upstream: https://github.com/CoolpickB/Cubism, MIT, Copyright (c) 2026 Coolpick.
Base commit: `e76eeb9` (main, version 0.5.2, targets Minecraft 26.3).

## What this job is

Upstream already supports NeoForge, but only on Minecraft 26.3 to 26.4.1 with Java 25. So this is a
**backport** across many Minecraft versions, not a loader port.

| Measure (at `e76eeb9`) | Value |
|---|---|
| Java | 387 files, 40,690 lines |
| Mixin files in `common` | 263 (138 main, 125 client), plus a few in `neoforge` |
| Compat code under `compat/` | about 7,500 lines |
| Files that name newer rendering, save or time APIs (rough text search) | 45 |

The cube model (storage wedges, seams, gravity) should carry over. Most of the work is in mixins,
whose targets have moved or do not exist in 1.21.1, and in the renderer, which Mojang rebuilt.

## Target

| Item | Value |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1.x (21.1.268 was the newest on 2026-12-26) |
| Java | 21 |
| Build | ModDevGradle, `common` + `neoforge` modules, Fabric removed |
| Mappings | Mojang names with Parchment |

Keep the upstream package and directory layout, so later upstream fixes are easier to copy over.

## Scope

**In for 1.0:** cube overworld and Nether, all sizes, walking over edges, gravity, block and
redstone behavior across seams, seam and planet rendering, space, Customize screen, presets,
commands, structures, core, loot sources, Steadfast and Heavy Boots, dedicated server.

**Compat after the core works.** These have a NeoForge 1.21.1 build on Modrinth: Sodium 0.8.15,
Iris 1.8.14-beta.1, Distant Horizons 3.5.0, Lithium 0.15.4, Chunky 1.4.23, Entity Culling 1.12.3,
Xaero's Minimap 26.6.0, Xaero's World Map 1.47.0, Sound Physics Remastered 1.5.5, Simple Voice Chat
2.6.28, Lithostitched 1.8.1, C2ME (alpha).

**Out:** Voxy and Flashback (no NeoForge 1.21.1 build found on Modrinth), the End (upstream does
not support it). Decide later on LambdaBetterGrass, ServerReplay and Voxy WorldGen (availability not
checked).

## Rules for every phase

- A phase is done only when its checks pass. Commit and tag it (`phase-N`).
- `./gradlew build` stays green. Code that is not ported yet is excluded from the source sets and
  the mixin configs, never left broken.
- From Phase 3 on, start both a client and a dedicated server at the end of each phase.
- Ported mixins use `defaultRequire: 1`, so a missed target fails loudly. Compat mixins stay optional.
- Keep `PORTING.md`: every upstream class and mixin, marked `ported`, `rewritten`, `dropped` or `todo`.

## Phase 0: Fork and baseline

Steps
1. Fork on GitHub. Create branch `neoforge-1.21.1` from `e76eeb9`.
2. Build and play the upstream 26.3 NeoForge jar. Record short videos and screenshots: each kind of
   edge and corner, day and night, the space view, the Nether, the Customize screen.
3. Keep `LICENSE` and its copyright line. Add your own line for your changes.
4. Choose a distinct display name and mark it as an unofficial backport.
5. Replace upstream `AGENTS.md` and `CONTRIBUTING.md`. They forbid adding tests and dependencies,
   which this plan needs, and coding agents would obey them.

Verify
- The upstream jar builds and runs on 26.3.
- The reference captures exist. They are the definition of "correct" for later phases.

## Phase 1: Inventory

Steps
1. Fill `PORTING.md` with every class, mixin, data file and shader.
2. For each mixin, record the target class and method, and its 1.21.1 equivalent or "none".
3. Tag each row: **A** compiles with renames, **B** needs a new target, **C** needs a redesign,
   **D** drop.

Verify
- The row count matches the file count from `git ls-files`.
- Each C row has a one-line design note.
- You review the C list before any porting. It is the real size of the project.

## Phase 2: Build skeleton

Steps
1. Set `gradle.properties` to 1.21.1, NeoForge 21.1.x, Java 21, matching NeoForm version.
2. Remove the `fabric` module and Fabric Loom. Exclude all `compat` packages for now.
3. Lower the Mixin and MixinExtras versions to what NeoForge 21.1 ships.
4. Start with an empty mod: entry point, `neoforge.mods.toml`, `Platform` service, access transformer.
5. Add CI that runs the build.

Verify
- `./gradlew build` produces a jar.
- `runClient` and `runServer` reach the menu and "Done" with the mod listed.

## Phase 3: Cube math

Steps
1. Port `dev.cubism.cube`: `CubePlanetMath`, `SeamLayout`, `SeamPaths`, `CubeGravity`.
2. In the 26.3 tree, write a throwaway exporter that dumps inputs and outputs of the transforms
   (position, direction, block rotation, gravity) for several cube sizes.
3. Add JUnit tests in the backport that replay those values.

Verify
- All exported values match, within a fixed tolerance for floating point.
- Storage to cube to storage returns the start point, including on seams and corners.

## Phase 4: Rendering spike (go or no-go)

Do this early. It is the largest unknown.

Steps
1. In a throwaway branch, hand-build terrain in two neighboring wedges.
2. Draw the neighbor face turned 90 degrees with the vanilla 1.21.1 renderer
   (`LevelRenderer`, `SectionRenderDispatcher`): sections, culling, translucency, light.
3. Walk and look across the edge. Then repeat once with Sodium installed.
4. Write down the hook points that worked.

Verify
- The neighbor face draws in the right place with no holes while the camera moves and turns.
- Frame time is measured with and without the turned face.
- **Gate:** if this fails on vanilla, decide on "Sodium required" before going on.

Result: **go** on the vanilla renderer, Sodium not required. Frame times on real hardware are still open. See
[docs/phase4-rendering.md](docs/phase4-rendering.md).

## Phase 5: Dimensions, data and world generation

**Status: done on a dedicated server.** Same seed does not give the same blocks (vanilla does not either), and the
edges still step in places. See [docs/phase5-worldgen.md](docs/phase5-worldgen.md).

Steps
1. Port dimension types to the 1.21.1 format (no environment attributes), noise settings, the world
   preset, features, tags and the NeoForge biome modifier.
2. Port `worldgen`, `worldgen.structure`, `core` and their mixins (about 50 mixin files).
3. Redo the density functions and chunk generator hooks against 1.21.1 signatures.
4. Store world settings so they survive a restart.

Verify
- A dedicated server makes a Tiny cube, restarts, and loads it with the same settings.
- Pre-generate all six faces. No errors or writes outside a wedge in the log.
- Terrain is continuous across all 12 edges (check by flying, plus a script that compares heights on
  both sides of each seam).
- `/locate` finds the expected structures. Same seed twice gives the same blocks.
- Do not compare terrain with 26.3. Vanilla worldgen differs between versions.

## Phase 6: Seams on the server

**Status: done on a dedicated server.** The GameTests cover one edge of a Tiny cube. See
[docs/phase6-seams.md](docs/phase6-seams.md).

Steps
1. Port `seam`: block reads, light, updates, containers, redstone, fluids.
2. Port entity tracking and chunk sending, including ticket types in the 1.21.1 form.
3. Rewrite entity save and network code for the 1.21.1 `CompoundTag` and packet APIs.
4. Turn the Phase 3 cases into NeoForge GameTests.

Verify
- GameTests pass for: redstone dust, repeater, comparator, observer, hopper, powered rail, piston
  and sculk sensor across an edge.
- Sky light on the bottom face at noon equals the top face.

## Phase 7: Crossing, gravity and camera

Status: partly done, see [docs/phase7-9-progress.md](docs/phase7-9-progress.md).

Steps
1. Port `gravity`, entity and mob mixins, player movement, flight, camera roll and particles.
2. Port the two network directions so the server and client agree on crossings.
3. Port minecarts for the old physics only. 1.21.1 has no experimental minecart physics.

Verify
- Walk, sprint, jump, swim, climb, ride and glide over an edge in both directions.
- Items, arrows, XP, falling blocks, mobs and minecarts cross and land correctly.
- Two clients on a dedicated server, with 150 ms of added delay, see no rubber-banding or
  "moved wrongly" log lines at an edge.

## Phase 8: Full client rendering

Status: partly done, see [docs/phase7-9-progress.md](docs/phase7-9-progress.md).

Steps
1. Build on the spike: seam rendering, block entities, entities, hitboxes, border.
2. Rewrite sky, clouds, weather, fog, lightmaps and the planet view for 1.21.1
   (`DimensionSpecialEffects`, `LightTexture`, `FogRenderer`).
3. Rewrite the custom shaders (`air`, `planet`) and the vanilla overrides (`clouds`, lightmap) as
   1.21.1 shader programs.

Verify
- Compare with the Phase 0 captures from the same positions.
- No visible jump of the view when crossing.
- Target: on a Tiny cube, frame rate away from edges within 10% of vanilla. Record the edge cost.

## Phase 9: GUI, commands and content

Status: partly done, see [docs/phase7-9-progress.md](docs/phase7-9-progress.md).

Steps
1. Rewrite the Customize screens, preview and loading view with `GuiGraphics`.
2. Port commands with cube coordinates, F3, compass, eyes of ender, clock and time.
3. Register Steadfast, the potions and Heavy Boots the 1.21.1 way: brewing through the NeoForge
   event, armor material registry, `models/item` files instead of `items/` and `equipment/`.
4. Replace data-driven villager trades with `VillagerTradesEvent` and `WandererTradesEvent`.
5. Drop items that do not exist in 1.21.1, such as nautilus armor. Audit every loot table and recipe.

Verify
- Every screen works at GUI scales 1 to 4, and a preset code round-trips.
- Each recipe, trade and loot source can be obtained in survival.
- The log shows no data pack parse errors or missing textures and translations.

## Phase 10: Compatibility, one mod per commit

Order: Sodium, Lithium, Chunky, Iris (with the Complementary shader patch), Distant Horizons, then
the rest.

Verify, for each mod
- Game starts with and without it. All its mixins apply.
- The edge walk and capture checks pass. The mod's own feature works across a seam.
- Then one run with all supported mods together.

## Phase 11: Hardening and release

Steps
1. Long dedicated-server run with two or more players, plus a profiler pass.
2. Test sizes from Pocket Edition to Basically Infinite.
3. Update README, known limits and compat table. Publish a beta jar.

Verify
- A 2-hour session with no crash, stuck chunks or steady memory growth.
- A clean install from the released jar works on a fresh NeoForge 1.21.1 profile.

## End result

One jar, for client and server, on NeoForge 1.21.1 with Java 21:

- A **Cubism** world type where the overworld is a six-faced cube planet and the Nether is a smaller cube.
- You walk over edges, gravity turns, blocks and redstone work across seams, and you can float into
  space and see the planet.
- The Customize options and survival content of upstream 0.5.2, minus things 1.21.1 does not have.
- Support for the mods that passed Phase 10, with the limits written down.
- A public fork with the MIT notice, tests for the cube math and seams, and `PORTING.md`.

Not included: Fabric, the End, Voxy, Flashback, or opening worlds made with upstream 26.x.

## Main risks

| Risk | Response |
|---|---|
| Turned-face rendering does not fit the 1.21.1 renderer | Phase 4 gate. Fallback: require Sodium |
| A mixin applies but behaves wrongly | GameTests and the captures, not only a green build |
| Upstream changes quickly (nine releases, 0.1.0 to 0.5.2, in about four weeks) | Freeze on `e76eeb9`. Copy chosen fixes after 1.0 |
| Vanilla differences found late | Phase 1 inventory, updated as you go |

## Not yet verified

The counts, license, build settings and mod versions above were checked. The claims about which
APIs differ in 1.21.1 come from knowledge of Minecraft's version history. Nothing has been compiled.
Phase 1 confirms them.
