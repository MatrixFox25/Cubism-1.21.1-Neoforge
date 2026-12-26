# Cubism 1.21.1 porting inventory

Upstream `e76eeb9` (Minecraft 26.3) checked against NeoForge 21.1.268 (Minecraft 1.21.1).

## How the tags were made

- Every mixin target was looked up in both game jars, after normalizing renamed and moved classes.
- The upstream sources were compiled against 1.21.1. Error counts are a lower bound.
- Design notes for C rows are hand-written and are proposals, not tested.
- **A does not mean it works.** It compiles and its targets were found. Handler arguments, ordinals, slices, local captures and behavior were not checked.

| Tag | Meaning |
|---|---|
| A | No problem found |
| B | Needs edits or a new target |
| C | Needs a redesign or rewrite |
| D | Dropped |
| compat | Optional mod support, port in Phase 10 (its mod classes were not checked) |
| later | Optional mod support, not yet decided |

Status is `todo`, `partial`, `ported` or `dropped`. Tags record the state before porting. Files added by the backport
(such as the game tests) have no row.

## Totals

| Area | A | B | C | D | compat | later |
|---|--:|--:|--:|--:|--:|--:|
| build and docs | 6 | 12 | 0 | 0 | 0 | 0 |
| client: (root) | 6 | 3 | 1 | 0 | 0 | 0 |
| client: compat | 0 | 0 | 0 | 0 | 2 | 0 |
| client: compat/distanthorizons | 0 | 0 | 0 | 0 | 1 | 0 |
| client: compat/distanthorizons/mixin | 0 | 0 | 0 | 0 | 10 | 0 |
| client: compat/entityculling | 0 | 0 | 0 | 0 | 1 | 0 |
| client: compat/entityculling/mixin | 0 | 0 | 0 | 0 | 1 | 0 |
| client: compat/flashback | 0 | 0 | 0 | 1 | 0 | 0 |
| client: compat/flashback/mixin | 0 | 0 | 0 | 3 | 0 | 0 |
| client: compat/iris | 0 | 0 | 0 | 0 | 5 | 0 |
| client: compat/iris/mixin | 0 | 0 | 0 | 0 | 11 | 0 |
| client: compat/lambdabettergrass/mixin | 0 | 0 | 0 | 0 | 0 | 1 |
| client: compat/sodium | 0 | 0 | 0 | 0 | 6 | 0 |
| client: compat/sodium/mixin | 0 | 0 | 0 | 0 | 10 | 0 |
| client: compat/sound_physics_remastered | 0 | 0 | 0 | 0 | 1 | 0 |
| client: compat/sound_physics_remastered/mixin | 0 | 0 | 0 | 0 | 3 | 0 |
| client: compat/voicechat/mixin | 0 | 0 | 0 | 0 | 0 | 1 |
| client: compat/voxy | 0 | 0 | 0 | 1 | 0 | 0 |
| client: compat/voxy/mixin | 0 | 0 | 0 | 13 | 0 | 0 |
| client: compat/xaerominimap | 0 | 0 | 0 | 0 | 1 | 0 |
| client: compat/xaerominimap/mixin | 0 | 0 | 0 | 0 | 4 | 0 |
| client: compat/xaeroworldmap/mixin | 0 | 0 | 0 | 0 | 0 | 1 |
| client: debug | 0 | 3 | 0 | 0 | 0 | 0 |
| client: gui | 1 | 5 | 5 | 0 | 0 | 0 |
| client: mixin/border | 0 | 0 | 2 | 0 | 0 | 0 |
| client: mixin/debug | 0 | 0 | 1 | 0 | 0 | 0 |
| client: mixin/gui | 4 | 1 | 2 | 0 | 0 | 0 |
| client: mixin/navigation | 1 | 1 | 3 | 0 | 0 | 0 |
| client: mixin/player | 2 | 2 | 6 | 0 | 0 | 0 |
| client: mixin/render | 1 | 0 | 23 | 0 | 0 | 0 |
| client: mixin/sky | 1 | 0 | 10 | 0 | 0 | 0 |
| client: mixin/sound | 0 | 1 | 1 | 0 | 0 | 0 |
| client: mixin/world | 0 | 4 | 1 | 0 | 0 | 0 |
| client: platform | 1 | 0 | 0 | 0 | 0 | 0 |
| client: render | 0 | 0 | 7 | 0 | 0 | 0 |
| fabric | 0 | 0 | 0 | 13 | 0 | 0 |
| main: (root) | 0 | 0 | 1 | 0 | 0 | 0 |
| main: border | 1 | 0 | 0 | 0 | 0 | 0 |
| main: compat | 0 | 0 | 0 | 0 | 1 | 0 |
| main: compat/chunky | 0 | 0 | 0 | 0 | 1 | 0 |
| main: compat/chunky/mixin | 0 | 0 | 0 | 0 | 1 | 0 |
| main: compat/distanthorizons | 0 | 0 | 0 | 0 | 1 | 0 |
| main: compat/distanthorizons/mixin | 0 | 0 | 0 | 0 | 4 | 0 |
| main: compat/lithostitched/mixin | 0 | 0 | 0 | 0 | 1 | 0 |
| main: compat/server_replay/mixin | 0 | 0 | 0 | 0 | 0 | 1 |
| main: compat/voicechat/mixin | 0 | 0 | 0 | 0 | 0 | 1 |
| main: compat/voxyworldgenv3 | 0 | 0 | 0 | 0 | 0 | 2 |
| main: compat/voxyworldgenv3/mixin | 0 | 0 | 0 | 0 | 0 | 3 |
| main: core | 0 | 3 | 0 | 0 | 0 | 0 |
| main: cube | 3 | 1 | 0 | 0 | 0 | 0 |
| main: debug | 0 | 2 | 0 | 0 | 0 | 0 |
| main: gravity | 1 | 1 | 0 | 0 | 0 | 0 |
| main: loot | 0 | 1 | 0 | 0 | 0 | 0 |
| main: mixin/block | 4 | 9 | 6 | 0 | 0 | 0 |
| main: mixin/border | 1 | 1 | 2 | 0 | 0 | 0 |
| main: mixin/debug | 0 | 1 | 0 | 0 | 0 | 0 |
| main: mixin/entity | 4 | 4 | 6 | 1 | 0 | 0 |
| main: mixin/item | 3 | 3 | 0 | 0 | 0 | 0 |
| main: mixin/loot | 0 | 2 | 0 | 1 | 0 | 0 |
| main: mixin/mob | 11 | 3 | 0 | 0 | 0 | 0 |
| main: mixin/navigation | 5 | 7 | 2 | 0 | 0 | 0 |
| main: mixin/nether | 1 | 1 | 0 | 0 | 0 | 0 |
| main: mixin/network | 1 | 0 | 0 | 0 | 0 | 0 |
| main: mixin/structure | 5 | 6 | 1 | 0 | 0 | 0 |
| main: mixin/time | 0 | 3 | 1 | 2 | 0 | 0 |
| main: mixin/tracking | 3 | 2 | 0 | 0 | 0 | 0 |
| main: mixin/worldgen | 9 | 6 | 10 | 0 | 0 | 0 |
| main: network | 0 | 1 | 0 | 0 | 0 | 0 |
| main: platform | 1 | 0 | 0 | 0 | 0 | 0 |
| main: seam | 3 | 5 | 2 | 0 | 0 | 0 |
| main: time | 1 | 0 | 1 | 0 | 0 | 0 |
| main: worldgen | 3 | 4 | 4 | 0 | 0 | 0 |
| main: worldgen/structure | 5 | 4 | 3 | 0 | 0 | 0 |
| neoforge: (root) | 0 | 2 | 0 | 0 | 0 | 0 |
| neoforge: client | 1 | 1 | 0 | 0 | 0 | 0 |
| neoforge: compat/chunky/mixin | 0 | 0 | 0 | 0 | 1 | 0 |
| neoforge: mixin | 1 | 1 | 1 | 0 | 2 | 0 |
| resources | 0 | 38 | 96 | 6 | 10 | 6 |
| **Total** | **90** | **144** | **198** | **41** | **78** | **16** |

## Files

### build and docs

| File | Tag | Status | Note |
|---|---|---|---|
| `.github/ISSUE_TEMPLATE/bug.yml` | B | todo | Review. |
| `.github/ISSUE_TEMPLATE/config.yml` | B | todo | Review. |
| `.github/workflows/build.yml` | B | todo | Review. |
| `build.gradle` | B | todo | Review. |
| `common/build.gradle` | B | todo | Review. |
| `gradle.properties` | B | todo | Review. |
| `gradle/wrapper/gradle-wrapper.jar` | B | todo | Review. |
| `gradle/wrapper/gradle-wrapper.properties` | B | todo | Review. |
| `gradlew` | B | todo | Review. |
| `gradlew.bat` | B | todo | Review. |
| `neoforge/build.gradle` | B | todo | Review. |
| `settings.gradle` | B | todo | Review. |
| `.gitignore` | A | todo |  |
| `AGENTS.md` | A | todo |  |
| `CONTRIBUTING.md` | A | todo |  |
| `DESIGN.md` | A | todo |  |
| `LICENSE` | A | todo |  |
| `README.md` | A | todo |  |

### client: (root)

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/CrossingCarts.java` | C | todo | Track carts for old physics only; drop the new-behavior path. (23 compile errors) |
| `common/src/client/java/dev/cubism/client/CubeFlight.java` | B | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/CubismClient.java` | B | todo | (1 compile errors) |
| `common/src/client/java/dev/cubism/client/SeamClient.java` | B | todo | (1 compile errors) |
| `common/src/client/java/dev/cubism/client/ClientConfig.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/SeamChunkCacheAccess.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/SeamChunkStorageAccess.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/SeamParticle.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/SectionLightAccess.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/TurnableAvatarState.java` | A | todo |  |

### client: compat

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/BarrelRoll.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/XaeroSpace.java` | compat | todo |  |

### client: compat/distanthorizons

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/DhFaces.java` | compat | todo | (31 compile errors) |

### client: compat/distanthorizons/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/BlazeTerrainRendererMixin.java` | compat | todo | (10 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/BlazeVanillaFadeRendererMixin.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/CaveCullingMixin.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/CloudRenderHandlerMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/DhShaderManagerMixin.java` | compat | todo | (target gone: ShaderManager; 2 compile errors; missing: loadShader, readAllAsString) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/FrustumBoundsMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/IrisDhCameraMixin.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/LodQuadTreeMixin.java` | compat | todo | (15 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/LodRendererMixin.java` | compat | todo | (14 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/distanthorizons/mixin/RenderPassWrapperMixin.java` | compat | todo | (11 compile errors) |

### client: compat/entityculling

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/entityculling/EntityCullingLink.java` | compat | todo | (6 compile errors) |

### client: compat/entityculling/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/entityculling/mixin/CullTaskMixin.java` | compat | todo | (6 compile errors) |

### client: compat/flashback

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/flashback/ReplayCube.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |

### client: compat/flashback/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/flashback/mixin/ChunkMapInvoker.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/flashback/mixin/RecorderMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/flashback/mixin/ReplayServerMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |

### client: compat/iris

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/iris/CubeShaderPatch.java` | compat | todo | (33 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/FrameCrossing.java` | compat | todo | (1 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/IrisFaceUniforms.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/iris/IrisLink.java` | compat | todo | (13 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/IrisSkyColor.java` | compat | todo | (14 compile errors) |

### client: compat/iris/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisCelestialUniformsMixin.java` | compat | todo | (6 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisCrossingMatrixMixin.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisCrossingPositionMixin.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisDhRegionMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisExtendedShaderMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisIncludeGraphMixin.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisShaderBindingsMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisShaderPackMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisShadowMatricesMixin.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisShadowRenderer1117Mixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/iris/mixin/IrisShadowRendererMixin.java` | compat | todo | (2 compile errors) |

### client: compat/lambdabettergrass/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/lambdabettergrass/mixin/LBGBakedModelMixin.java` | later | todo |  |

### client: compat/sodium

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/sodium/FaceLightBlend.java` | compat | todo | (9 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/FoldedFrustum.java` | compat | todo | (8 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/SeamFaces.java` | compat | todo | (101 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/ShadeSlice.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/sodium/SodiumLink.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/TerrainShaderPatch.java` | compat | todo |  |

### client: compat/sodium/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/ChunkBuilderMeshingTaskMixin.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/ChunkTrackerMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/DefaultChunkRendererMixin.java` | compat | todo | (11 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/LevelSliceMixin.java` | compat | todo | (6 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/RenderSectionManagerMixin.java` | compat | todo | (7 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/ShaderChunkRendererMixin.java` | compat | todo | (12 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/ShaderManagerMixin.java` | compat | todo | (target gone: ShaderManager; 2 compile errors; missing: loadShader, readAllAsString) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/SodiumWorldRendererMixin.java` | compat | todo | (52 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/ViewportAccessor.java` | compat | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sodium/mixin/VisibleChunkCollectorMixin.java` | compat | todo | (4 compile errors) |

### client: compat/sound_physics_remastered

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/sound_physics_remastered/SoundSeams.java` | compat | todo |  |

### client: compat/sound_physics_remastered/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/sound_physics_remastered/mixin/ClonedClientLevelMixin.java` | compat | todo | (12 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sound_physics_remastered/mixin/SoundPhysicsMixin.java` | compat | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/sound_physics_remastered/mixin/UnsafeClientLevelMixin.java` | compat | todo | (2 compile errors) |

### client: compat/voicechat/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/voicechat/mixin/AudioChannelMixin.java` | later | todo |  |

### client: compat/voxy

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/voxy/VoxyFaces.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |

### client: compat/voxy/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyBiomeGapMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyBoundStoreMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyIngestMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyLightMapHelperMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyPipelineMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyPreviousMatrixMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyReadyColumnsMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyRenderDistanceTrackerAccessor.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyRenderSystemMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxySectionManagerMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxySectionRendererMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyShaderLoaderMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyViewportSelectorMixin.java` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |

### client: compat/xaerominimap

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/xaerominimap/XaeroWaypoints.java` | compat | todo | (5 compile errors) |

### client: compat/xaerominimap/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/xaerominimap/mixin/EntityUtilsMixin.java` | compat | todo |  |
| `common/src/client/java/dev/cubism/client/compat/xaerominimap/mixin/WaypointTeleportMixin.java` | compat | todo | (7 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/xaerominimap/mixin/WaypointWorldRenderReaderMixin.java` | compat | todo | (10 compile errors) |
| `common/src/client/java/dev/cubism/client/compat/xaerominimap/mixin/WaypointWorldRendererMixin.java` | compat | todo | (7 compile errors) |

### client: compat/xaeroworldmap/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/compat/xaeroworldmap/mixin/EntityUtilMixin.java` | later | todo |  |

### client: debug

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/debug/DebugLight.java` | B | todo | (7 compile errors) |
| `common/src/client/java/dev/cubism/client/debug/DebugTrace.java` | B | todo | (2 compile errors) |
| `common/src/client/java/dev/cubism/client/debug/LoadTraceClient.java` | B | todo | (7 compile errors) |

### client: gui

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/gui/BlockPickerScreen.java` | C | todo | Rewrite drawing with GuiGraphics render methods. (16 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/CubePreviewWidget.java` | C | todo | Rewrite 3D preview draw with PoseStack and BufferBuilder. (64 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/CustomizeCubismScreen.java` | C | todo | Rewrite drawing and widget callbacks for 1.21.1 Screen. (30 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/FilterList.java` | C | todo | Rebuild on 1.21.1 ObjectSelectionList. (24 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/PresetScreen.java` | C | todo | Rewrite drawing with GuiGraphics. (14 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/BandButton.java` | B | todo | (8 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/BiomeColors.java` | B | todo | (4 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/CubeLoadingView.java` | B | todo | (7 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/CubeSettingsScreen.java` | B | todo | (3 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/IconToggle.java` | B | todo | (7 compile errors) |
| `common/src/client/java/dev/cubism/client/gui/PresetStore.java` | A | todo |  |

### client: mixin/border

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/border/ClientLevelMixin.java` | C | todo | Return the face border from the 1.21.1 border accessor. (missing: getWorldBorder) |
| `common/src/client/java/dev/cubism/client/mixin/border/WorldBorderRendererMixin.java` | C | todo | No WorldBorderRenderer class; hook LevelRenderer.renderWorldBorder. (target gone: WorldBorderRenderer; 27 compile errors; missing: lastMinX, lastMinZ, texture, indices …) |

### client: mixin/debug

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/debug/LevelLoadTrackerMixin.java` | C | todo | Debug timing only; drop, or hook LevelLoadingScreen. (target gone: LevelLoadTracker; 5 compile errors; missing: start, finish, startClientLoad, loadingPacketsReceived …) |

### client: mixin/gui

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/gui/EffectsInInventoryMixin.java` | C | todo | Hook EffectRenderingInventoryScreen.getEffectName. (target gone: EffectsInInventory; 2 compile errors; missing: getEffectName) |
| `common/src/client/java/dev/cubism/client/mixin/gui/LevelLoadingScreenMixin.java` | C | todo | Hook LevelLoadingScreen.render and renderChunks. (8 compile errors; missing: reason, loadTracker, update, extractRenderState …; signature changed: <init>) |
| `common/src/client/java/dev/cubism/client/mixin/gui/PresetEditorMixin.java` | B | todo | (missing: get) |
| `common/src/client/java/dev/cubism/client/mixin/gui/AccessibilityOptionsScreenMixin.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/mixin/gui/CreateWorldScreenMixin.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/mixin/gui/LevelLoadingScreenAccessor.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/mixin/gui/WorldTabMixin.java` | A | todo |  |

### client: mixin/navigation

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/navigation/CompassAngleStateMixin.java` | C | todo | Hook the compass ItemProperties angle function. (target gone: CompassAngleState; 4 compile errors; missing: getAngleFromEntityToPos) |
| `common/src/client/java/dev/cubism/client/mixin/navigation/DebugEntryLookingAtMixin.java` | C | todo | Edit F3 lines in DebugScreenOverlay. (target gone: DebugEntryLookingAtState; missing: extractInfo, getX, getY, getZ) |
| `common/src/client/java/dev/cubism/client/mixin/navigation/DebugEntryPositionMixin.java` | C | todo | Edit F3 lines in DebugScreenOverlay. (target gone: DebugEntryPosition; 8 compile errors; missing: display, addToGroup) |
| `common/src/client/java/dev/cubism/client/mixin/navigation/KeyboardHandlerMixin.java` | B | todo | (signature changed: handleDebugKeys) |
| `common/src/client/java/dev/cubism/client/mixin/navigation/ClientSuggestionProviderMixin.java` | A | todo |  |

### client: mixin/player

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/player/AvatarRendererMixin.java` | C | todo | Hook PlayerRenderer.setupRotations. (target gone: AvatarRenderer; 11 compile errors; missing: extractRenderState, setupRotations) |
| `common/src/client/java/dev/cubism/client/mixin/player/CameraMixin.java` | C | todo | Hook Camera.setup; 1.21.1 has no camera render state. (1 compile errors; missing: tick, attributeProbe, alignWithEntity, setRotation* …) |
| `common/src/client/java/dev/cubism/client/mixin/player/ClientAvatarStateMixin.java` | C | todo | Cape motion fields live on Player; rotate them there. (target gone: ClientAvatarState; 2 compile errors; missing: deltaMovementOnPreviousTick, xCloak, yCloak, zCloak …) |
| `common/src/client/java/dev/cubism/client/mixin/player/ElytraAnimationStateMixin.java` | C | todo | Elytra pose is computed in the model; rotate velocity input there. (target gone: ElytraAnimationState; 2 compile errors; missing: tick, getDeltaMovement) |
| `common/src/client/java/dev/cubism/client/mixin/player/MinecraftMixin.java` | C | todo | Hook GameRenderer picking and Minecraft tick. (missing: pick, raycastHitResult, renderFrame; signature changed: doWorldLoad) |
| `common/src/client/java/dev/cubism/client/mixin/player/RiddenRotationMixin.java` | C | todo | Keep existing mounts; drop HappyGhast and Nautilus. (target gone: HappyGhast, AbstractNautilus; 4 compile errors; missing: getRiddenRotation) |
| `common/src/client/java/dev/cubism/client/mixin/player/LocalPlayerMixin.java` | B | todo | (2 compile errors; missing: pick, getEyePosition, getEntityHitResult) |
| `common/src/client/java/dev/cubism/client/mixin/player/MultiPlayerGameModeMixin.java` | B | todo | (missing: getLocation; signature changed: interact) |
| `common/src/client/java/dev/cubism/client/mixin/player/EntityPickMixin.java` | A | todo |  |
| `common/src/client/java/dev/cubism/client/mixin/player/PlayerFlightMixin.java` | A | todo |  |

### client: mixin/render

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/render/AbstractMinecartRendererMixin.java` | C | todo | Hook MinecartRenderer.render. (target gone: AbstractMinecartRenderer; 4 compile errors; missing: extractRenderState) |
| `common/src/client/java/dev/cubism/client/mixin/render/BlockEntityRenderDispatcherMixin.java` | C | todo | Hook BlockEntityRenderDispatcher.render. (2 compile errors; missing: tryExtractRenderState*) |
| `common/src/client/java/dev/cubism/client/mixin/render/BlockModelLighterMixin.java` | C | todo | Hook ModelBlockRenderer AO and flat paths; check NeoForge light pipeline. (target gone: BlockModelLighter; 5 compile errors; missing: prepareQuadAmbientOcclusion, cardinalLighting, prepareQuadFlat) |
| `common/src/client/java/dev/cubism/client/mixin/render/CompileTaskMixin.java` | C | todo | Re-find inside 1.21.1 RenderSection rebuild task. (3 compile errors; missing: ; signature changed: doTask) |
| `common/src/client/java/dev/cubism/client/mixin/render/EntityHitboxDebugRendererMixin.java` | C | todo | Hook EntityRenderDispatcher.renderHitbox. (target gone: EntityHitboxDebugRenderer; 13 compile errors; missing: minecraft, emitGizmos) |
| `common/src/client/java/dev/cubism/client/mixin/render/EntityRenderDispatcherMixin.java` | C | todo | Hook EntityRenderDispatcher.render and shouldRender. (1 compile errors; missing: extractEntity) |
| `common/src/client/java/dev/cubism/client/mixin/render/EntityRendererMixin.java` | C | todo | Move state extraction logic into the render call. (5 compile errors; missing: extractRenderState) |
| `common/src/client/java/dev/cubism/client/mixin/render/FeatureRenderDispatcherMixin.java` | C | todo | No feature queue; apply transform at each draw in LevelRenderer. (target gone: FeatureRenderDispatcher; 7 compile errors; missing: prepareFrame) |
| `common/src/client/java/dev/cubism/client/mixin/render/GlCommandEncoderMixin.java` | C | todo | No command encoder; find the GlStateManager blit, or drop. (target gone: GlCommandEncoder; 2 compile errors; missing: copyTextureToTexture, blitFrameBuffers) |
| `common/src/client/java/dev/cubism/client/mixin/render/GlobalSettingsUniformMixin.java` | C | todo | No global uniform block; set shader uniforms directly. (target gone: GlobalSettingsUniform; 2 compile errors; missing: update) |
| `common/src/client/java/dev/cubism/client/mixin/render/ItemPickupParticleMixin.java` | C | todo | Hook ItemPickupParticle.render. (3 compile errors; missing: itemRenderState; signature changed: <init>) |
| `common/src/client/java/dev/cubism/client/mixin/render/LevelExtractorAccessor.java` | C | todo | Accessor on LevelRenderer.setSectionDirty. (target gone: LevelExtractor; 2 compile errors; missing: setSectionDirty) |
| `common/src/client/java/dev/cubism/client/mixin/render/LevelExtractorMixin.java` | C | todo | Merge into LevelRendererMixin (setupRender, dirtying, visibility). (target gone: LevelExtractor; 15 compile errors; missing: levelRenderer, level, extract, isDirty …) |
| `common/src/client/java/dev/cubism/client/mixin/render/LevelRendererMixin.java` | C | todo | Redesign around renderLevel and renderSectionLayer (Phase 4 spike). (49 compile errors; missing: levelRenderState, render, prepareChunkRenders, prepareChunkRendersIndirect …) |
| `common/src/client/java/dev/cubism/client/mixin/render/LivingEntityRendererMixin.java` | C | todo | Hook LivingEntityRenderer.render. (4 compile errors; missing: extractRenderState; signature changed: setupRotations) |
| `common/src/client/java/dev/cubism/client/mixin/render/ParticleEngineMixin.java` | C | todo | Re-find in ParticleEngine.render and tick. (3 compile errors) |
| `common/src/client/java/dev/cubism/client/mixin/render/ParticleGroupAccessor.java` | C | todo | Accessor on ParticleEngine particle map. (missing: particles) |
| `common/src/client/java/dev/cubism/client/mixin/render/ParticleMixin.java` | C | todo | Hook Particle light color lookup. (missing: getLightCoords) |
| `common/src/client/java/dev/cubism/client/mixin/render/RenderSectionAccessor.java` | C | todo | Use setCompiled; no section mesh object. (3 compile errors; missing: setSectionMesh, uploadedTime) |
| `common/src/client/java/dev/cubism/client/mixin/render/RenderSectionMixin.java` | C | todo | Hook RenderSection setOrigin and setCompiled. (4 compile errors; missing: sectionNode, releaseSectionMesh, setSectionNode, checkSectionMesh; signature changed: createVertexSorting) |
| `common/src/client/java/dev/cubism/client/mixin/render/RenderSectionRegionMixin.java` | C | todo | Target RenderChunkRegion getBlockState, getFluidState, getLightEngine. (target gone: RenderSectionRegion; 2 compile errors; missing: level, lightEngine, getBlockState, getFluidState) |
| `common/src/client/java/dev/cubism/client/mixin/render/SectionCompilerMixin.java` | C | todo | Re-find in SectionCompiler.compile. (2 compile errors; missing: compile*, getBlockState; signature changed: getOrBeginLayer) |
| `common/src/client/java/dev/cubism/client/mixin/render/TranslucencyPointOfViewMixin.java` | C | todo | Hook translucency resort in LevelRenderer. (target gone: TranslucencyPointOfView; 2 compile errors; missing: of) |
| `common/src/client/java/dev/cubism/client/mixin/render/BufferBuilderMixin.java` | A | todo |  |

### client: mixin/sky

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/sky/AtmosphericFogEnvironmentMixin.java` | C | todo | Hook FogRenderer.setupColor. (target gone: AtmosphericFogEnvironment; 2 compile errors; missing: getBaseColor, dot) |
| `common/src/client/java/dev/cubism/client/mixin/sky/CloudRendererAccessor.java` | C | todo | No CloudRenderer; clouds are in LevelRenderer. (target gone: CloudRenderer; 4 compile errors; missing: texture, packCellData) |
| `common/src/client/java/dev/cubism/client/mixin/sky/CloudRendererMixin.java` | C | todo | Hook LevelRenderer.renderClouds. (target gone: CloudRenderer; 9 compile errors; missing: render, writeTransform, renderOit, draw) |
| `common/src/client/java/dev/cubism/client/mixin/sky/FogRendererMixin.java` | C | todo | Hook FogRenderer.setupColor and setupFog. (3 compile errors; missing: computeFogColor, getMinY; signature changed: setupFog) |
| `common/src/client/java/dev/cubism/client/mixin/sky/GameRendererLightmapMixin.java` | C | todo | Hook LightTexture use in GameRenderer. (4 compile errors; missing: lightmap, levelLightmap) |
| `common/src/client/java/dev/cubism/client/mixin/sky/LightingMixin.java` | C | todo | Set 1.21.1 Lighting light directions. (3 compile errors; missing: updateBuffer, setupFor) |
| `common/src/client/java/dev/cubism/client/mixin/sky/LightmapExtractorMixin.java` | C | todo | Hook LightTexture.updateLightTexture. (target gone: LightmapRenderStateExtractor; 5 compile errors; missing: needsUpdate, minecraft, extract) |
| `common/src/client/java/dev/cubism/client/mixin/sky/LightmapMixin.java` | C | todo | Replace with per-face LightTexture handling. (target gone: Lightmap; 7 compile errors; missing: texture, <init>, createTexture, render) |
| `common/src/client/java/dev/cubism/client/mixin/sky/SkyRendererMixin.java` | C | todo | Hook LevelRenderer.renderSky or DimensionSpecialEffects sky. (target gone: SkyRenderer; 40 compile errors; missing: extractRenderState, renderTarget, renderStars, render …) |
| `common/src/client/java/dev/cubism/client/mixin/sky/WeatherEffectRendererMixin.java` | C | todo | Hook LevelRenderer.renderSnowAndRain. (target gone: WeatherEffectRenderer; 9 compile errors; missing: extractRenderState, prepare, prepareInstances) |
| `common/src/client/java/dev/cubism/client/mixin/sky/LevelRainMixin.java` | A | todo |  |

### client: mixin/sound

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/sound/RidingMinecartSoundInstanceMixin.java` | C | todo | Re-find in 1.21.1 riding sound tick. (missing: shoudlPlaySound, isOnRails, getEntitySpeed, horizontalDistance) |
| `common/src/client/java/dev/cubism/client/mixin/sound/MinecartSoundInstanceMixin.java` | B | todo | (missing: isOnRails) |

### client: mixin/world

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/mixin/world/ClientPacketListenerMixin.java` | C | todo | Rewrite for 1.21.1 teleport and move packets. (29 compile errors; missing: ensureRunningOnSameThread, setValuesFromPositionPacket, setPos, setOldPosAndRot …) |
| `common/src/client/java/dev/cubism/client/mixin/world/ClientChunkCacheMixin.java` | B | todo | (9 compile errors; signature changed: replaceWithPacketData) |
| `common/src/client/java/dev/cubism/client/mixin/world/ClientChunkCacheStorageMixin.java` | B | todo | (4 compile errors; missing: onChunkRemoved) |
| `common/src/client/java/dev/cubism/client/mixin/world/ClientLevelMixin.java` | B | todo | (1 compile errors; missing: commonTick) |
| `common/src/client/java/dev/cubism/client/mixin/world/SoundEngineMixin.java` | B | todo | (1 compile errors; missing: playWithoutEvent, , tickInGameSound; signature changed: play) |

### client: platform

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/platform/ClientPlatform.java` | A | todo |  |

### client: render

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/client/java/dev/cubism/client/render/CubeClouds.java` | C | todo | Rewrite draw with BufferBuilder. (11 compile errors) |
| `common/src/client/java/dev/cubism/client/render/CubeShade.java` | C | todo | Recompute face shading against 1.21.1 shade values. (5 compile errors) |
| `common/src/client/java/dev/cubism/client/render/CubeSky.java` | C | todo | Rewrite on BufferBuilder and VertexBuffer. (96 compile errors) |
| `common/src/client/java/dev/cubism/client/render/CubeWeather.java` | C | todo | Rewrite inside renderSnowAndRain. (9 compile errors) |
| `common/src/client/java/dev/cubism/client/render/FaceLightmaps.java` | C | todo | One LightTexture per face. (43 compile errors) |
| `common/src/client/java/dev/cubism/client/render/PlanetView.java` | C | todo | Rewrite with VertexBuffer and a 1.21.1 ShaderInstance. (38 compile errors) |
| `common/src/client/java/dev/cubism/client/render/SeamRenderer.java` | C | todo | Largest rewrite; design comes from the Phase 4 spike. (121 compile errors) |

### fabric

| File | Tag | Status | Note |
|---|---|---|---|
| `fabric/build.gradle` | D | dropped | Fabric is removed. |
| `fabric/src/client/java/dev/cubism/client/compat/fabric_renderer_indigo/mixin/IndigoAoCalculatorMixin.java` | D | dropped | Fabric is removed. |
| `fabric/src/client/java/dev/cubism/client/compat/fabric_renderer_indigo/mixin/IndigoRendererMixin.java` | D | dropped | Fabric is removed. |
| `fabric/src/client/java/dev/cubism/fabric/client/CubismFabricClient.java` | D | dropped | Fabric is removed. |
| `fabric/src/client/java/dev/cubism/fabric/client/FabricClientPlatform.java` | D | dropped | Fabric is removed. |
| `fabric/src/client/resources/META-INF/services/dev.cubism.client.platform.ClientPlatform` | D | dropped | Fabric is removed. |
| `fabric/src/client/resources/cubism.compat.fabric_renderer_indigo.mixins.json` | D | dropped | Fabric is removed. |
| `fabric/src/main/java/dev/cubism/fabric/CubismFabric.java` | D | dropped | Fabric is removed. |
| `fabric/src/main/java/dev/cubism/fabric/FabricPlatform.java` | D | dropped | Fabric is removed. |
| `fabric/src/main/java/dev/cubism/fabric/compat/chunky/mixin/FabricWorldMixin.java` | D | dropped | Fabric is removed. |
| `fabric/src/main/resources/META-INF/services/dev.cubism.platform.Platform` | D | dropped | Fabric is removed. |
| `fabric/src/main/resources/cubism.compat.chunky.fabric.mixins.json` | D | dropped | Fabric is removed. |
| `fabric/src/main/resources/fabric.mod.json` | D | dropped | Fabric is removed. |

### main: (root)

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/CubismMod.java` | C | todo | Redo registration with DeferredRegister for 1.21.1. (14 compile errors) |

### main: border

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/border/SurfaceBorder.java` | A | todo |  |

### main: compat

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/CompatMixinPlugin.java` | compat | todo |  |

### main: compat/chunky

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/chunky/CubeBorder.java` | compat | todo | (11 compile errors) |

### main: compat/chunky/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/chunky/mixin/SelectionBuilderMixin.java` | compat | todo | (19 compile errors) |

### main: compat/distanthorizons

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/distanthorizons/DhCube.java` | compat | todo |  |

### main: compat/distanthorizons/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/distanthorizons/mixin/LodDataBuilderMixin.java` | compat | todo | (28 compile errors) |
| `common/src/main/java/dev/cubism/compat/distanthorizons/mixin/RoughSurfaceDensitySamplerMixin.java` | compat | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/compat/distanthorizons/mixin/RoughSurfaceGeneratorMixin.java` | compat | todo | (17 compile errors) |
| `common/src/main/java/dev/cubism/compat/distanthorizons/mixin/WorldGenerationQueueMixin.java` | compat | todo | (11 compile errors) |

### main: compat/lithostitched/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/lithostitched/mixin/StructurePoolGeneratorMixin.java` | compat | todo | (2 compile errors) |

### main: compat/server_replay/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/server_replay/mixin/ReplayPlayerRecorderMixin.java` | later | todo |  |

### main: compat/voicechat/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/voicechat/mixin/ServerPlayerManagerMixin.java` | later | todo |  |

### main: compat/voxyworldgenv3

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/voxyworldgenv3/CubeScan.java` | later | todo |  |
| `common/src/main/java/dev/cubism/compat/voxyworldgenv3/CubeWalk.java` | later | todo | (1 compile errors) |

### main: compat/voxyworldgenv3/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/compat/voxyworldgenv3/mixin/EngineManagerMixin.java` | later | todo | (4 compile errors) |
| `common/src/main/java/dev/cubism/compat/voxyworldgenv3/mixin/TargetMixin.java` | later | todo |  |
| `common/src/main/java/dev/cubism/compat/voxyworldgenv3/mixin/TicketEngineMixin.java` | later | todo | (13 compile errors) |

### main: core

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/core/BuddingBedrockBlock.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/core/CoreBlocks.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/core/CoreCavern.java` | B | todo | (4 compile errors) |

### main: cube

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/cube/SeamLayout.java` | B | partial | Math ported. The lookups by settings, generator and level, the land and flat fields, and the use of CubeTime.EDGE_BLEND return in Phases 5 and 9. |
| `common/src/main/java/dev/cubism/cube/CubeGravity.java` | A | ported |  |
| `common/src/main/java/dev/cubism/cube/CubePlanetMath.java` | A | ported |  |
| `common/src/main/java/dev/cubism/cube/SeamPaths.java` | A | ported |  |

### main: debug

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/debug/LoadTrace.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/debug/StructureAudit.java` | B | todo | (3 compile errors) |

### main: gravity

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/gravity/GravityLock.java` | B | todo | (6 compile errors) |
| `common/src/main/java/dev/cubism/gravity/GravityEntityAccess.java` | A | todo |  |

### main: loot

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/loot/ExtraItemSources.java` | B | todo | (7 compile errors) |

### main: mixin/block

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/block/ContainerOpenersMixin.java` | C | todo | Re-find the opener entity query. (missing: getEntitiesWithContainerOpen, getEntities) |
| `common/src/main/java/dev/cubism/mixin/block/InstantNeighborUpdaterMixin.java` | C | todo | Adapt to 1.21.1 neighborChanged arguments. (2 compile errors; missing: neighborChanged, executeUpdate, executeShapeUpdate) |
| `common/src/main/java/dev/cubism/mixin/block/RandomSpreadMixin.java` | C | todo | Target SpreadingSnowyDirtBlock. (target gone: SpreadingSnowyBlock; 2 compile errors; missing: randomTick, offset, performBonemeal; signature changed: performBonemeal) |
| `common/src/main/java/dev/cubism/mixin/block/RedstoneWireEvaluatorMixin.java` | C | todo | No evaluator class; hook RedStoneWireBlock.calculateTargetStrength. (target gone: RedstoneWireEvaluator; 2 compile errors; missing: getIncomingWireSignal, getBlockState) |
| `common/src/main/java/dev/cubism/mixin/block/RedstoneWireMixin.java` | C | todo | Re-hook RedStoneWireBlock methods. (target gone: RedstoneWireBlock; 2 compile errors; missing: getConnectingSide, getBlockState, shouldConnectTo, updateIndirectNeighbourShapes …) |
| `common/src/main/java/dev/cubism/mixin/block/ServerExplosionMixin.java` | C | todo | Rewrite against Explosion. (target gone: ServerExplosion; 2 compile errors; missing: level, center, source, hurtEntities* …) |
| `common/src/main/java/dev/cubism/mixin/block/BlockUpdateHoldMixin.java` | B | todo | (4 compile errors; signature changed: handleNeighborChanged, updateShape) |
| `common/src/main/java/dev/cubism/mixin/block/CollectingNeighborUpdaterMixin.java` | B | todo | (2 compile errors; missing: executeUpdate) |
| `common/src/main/java/dev/cubism/mixin/block/CollectingShapeUpdateMixin.java` | B | todo | (missing: executeShapeUpdate) |
| `common/src/main/java/dev/cubism/mixin/block/ComparatorInputMixin.java` | B | todo | (missing: getAnalogOutputSignal) |
| `common/src/main/java/dev/cubism/mixin/block/FlowingFluidMixin.java` | B | todo | (missing: canMaybePassThrough, getBlockState; signature changed: spread, spreadToSides, getNewLiquid, getSpread …) |
| `common/src/main/java/dev/cubism/mixin/block/LevelMixin.java` | B | todo | (6 compile errors) |
| `common/src/main/java/dev/cubism/mixin/block/LightEngineSeamMixin.java` | B | todo | (missing: decreaseSkipOneDirection, increaseOnlyOneDirection, increaseSkipOneDirection, propagateFromEmptySections) |
| `common/src/main/java/dev/cubism/mixin/block/PistonStructureResolverMixin.java` | B | todo | (1 compile errors; missing: isPushable, getBlockState) |
| `common/src/main/java/dev/cubism/mixin/block/RailStateMixin.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/mixin/block/DiodeInputMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/block/GameEventMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/block/HopperContainerMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/block/PoweredRailMixin.java` | A | todo |  |

### main: mixin/border

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/border/EntityMixin.java` | C | todo | Re-find border collision in Entity.collideBoundingBox. (missing: collectCollidersIgnoringWorldBorder, getCollisionShape, add) |
| `common/src/main/java/dev/cubism/mixin/border/ServerLevelMixin.java` | C | todo | Use the 1.21.1 level border accessor. (missing: getWorldBorder) |
| `common/src/main/java/dev/cubism/mixin/border/WorldBorderMixin.java` | B | todo | (missing: clampVec3ToBound) |
| `common/src/main/java/dev/cubism/mixin/border/CollisionGetterMixin.java` | A | todo |  |

### main: mixin/debug

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/debug/ChunkStatusTasksMixin.java` | B | todo | (missing: buildTerrain) |

### main: mixin/entity

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/entity/AbstractBoatMixin.java` | C | todo | Target Boat. (target gone: AbstractBoat; 11 compile errors; missing: status, floatBoat, isUnderwater) |
| `common/src/main/java/dev/cubism/mixin/entity/EntityFluidInteractionMixin.java` | C | todo | Hook Entity fluid pushing methods. (target gone: EntityFluidInteraction; 2 compile errors; missing: update*, hasFluidAndLoaded) |
| `common/src/main/java/dev/cubism/mixin/entity/ExperienceOrbMixin.java` | C | todo | Re-find the follow-player logic in ExperienceOrb.tick. (missing: followNearbyPlayer) |
| `common/src/main/java/dev/cubism/mixin/entity/LivingEntityMixin.java` | C | todo | Map travelInAir to travel; re-find knockback hooks. (2 compile errors; missing: travelInAir, getBlockState, hasLineOfSight, dealDefaultKnockback …) |
| `common/src/main/java/dev/cubism/mixin/entity/OldMinecartBehaviorMixin.java` | C | todo | Target AbstractMinecart.moveAlongTrack. (target gone: OldMinecartBehavior; 10 compile errors; missing: moveAlongTrack) |
| `common/src/main/java/dev/cubism/mixin/entity/PlayerMixin.java` | C | todo | Re-find reach, knockback and sweep checks. (2 compile errors; missing: isWithinBlockInteractionRange, isWithinEntityInteractionRange, isWithinAttackRange, causeExtraKnockback …) |
| `common/src/main/java/dev/cubism/mixin/entity/AbstractMinecartMixin.java` | B | todo | (2 compile errors; missing: tick) |
| `common/src/main/java/dev/cubism/mixin/entity/BlockCollisionsMixin.java` | B | todo | (1 compile errors; missing: getCollisionShape) |
| `common/src/main/java/dev/cubism/mixin/entity/EntityContactMixin.java` | B | todo | (missing: doCheckFallDamage, getBlockState, applyMovementEmissionAndPlaySound, applyEffectsFromBlocks …) |
| `common/src/main/java/dev/cubism/mixin/entity/EntityMixin.java` | B | todo | (2 compile errors; missing: collectCollidersIgnoringWorldBorder) |
| `common/src/main/java/dev/cubism/mixin/entity/EntityAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/entity/EntityTickHoldMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/entity/FallingBlockMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/entity/ThrownTridentMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/entity/NewMinecartBehaviorMixin.java` | D | dropped | DROP: 1.21.1 has no new minecart physics. (target gone: NewMinecartBehavior; 6 compile errors; missing: calculateSlopeSpeed, moveAlongTrack, comeOffTrack) |

### main: mixin/item

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/item/BlockItemMixin.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/mixin/item/BucketItemMixin.java` | B | todo | (signature changed: use) |
| `common/src/main/java/dev/cubism/mixin/item/UseOnContextMixin.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/mixin/item/BlockPlaceContextMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/item/FireStarterItemMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/item/ItemMixin.java` | A | todo |  |

### main: mixin/loot

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/loot/VillagerMixin.java` | B | todo | (7 compile errors; signature changed: updateTrades) |
| `common/src/main/java/dev/cubism/mixin/loot/WanderingTraderMixin.java` | B | todo | (signature changed: updateTrades) |
| `common/src/main/java/dev/cubism/mixin/loot/AbstractVillagerInvoker.java` | D | dropped | DROP: replaced by NeoForge villager trade events. (2 compile errors; missing: addOffersFromTradeSet) |

### main: mixin/mob

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/mob/GroundPathNavigationMixin.java` | B | todo | (missing: findSurfacePosition) |
| `common/src/main/java/dev/cubism/mixin/mob/NaturalSpawnerMixin.java` | B | todo | (signature changed: spawnMobsForChunkGeneration) |
| `common/src/main/java/dev/cubism/mixin/mob/RangedAttackMixin.java` | B | todo | (missing: performRangedAttack) |
| `common/src/main/java/dev/cubism/mixin/mob/BlazeAttackGoalMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/BreezeShootMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/GhastShootFireballGoalMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/LookControlMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/MobMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/MoveToTargetSinkMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/NearestLivingEntitySensorMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/PathNavigationAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/PathNavigationMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/PathNavigationRegionMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/mob/TargetSearchMixin.java` | A | todo |  |

### main: mixin/navigation

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/navigation/FillCommandMixin.java` | C | todo | Re-find FillCommand helpers; lambda names differ. (1 compile errors; missing: lambda$wrapWithMode$0, fromCorners, lambda$wrapWithMode$1, lambda$wrapWithMode$2 …; signature changed: fillBlocks) |
| `common/src/main/java/dev/cubism/mixin/navigation/ForceLoadCommandMixin.java` | C | todo | Re-find ForceLoadCommand argument lambdas. (10 compile errors; missing: lambda$register$0, getColumnPos, lambda$register$1; signature changed: lambda$register$2) |
| `common/src/main/java/dev/cubism/mixin/navigation/BlockPosArgumentMixin.java` | B | todo | (missing: hasChunkAt, getLoadedBlockPos) |
| `common/src/main/java/dev/cubism/mixin/navigation/ChunkGeneratorDistanceMixin.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/mixin/navigation/CloneCommandsMixin.java` | B | todo | (10 compile errors; signature changed: clone) |
| `common/src/main/java/dev/cubism/mixin/navigation/EyeOfEnderMixin.java` | B | todo | (signature changed: signalTo) |
| `common/src/main/java/dev/cubism/mixin/navigation/FillBiomeCommandMixin.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/mixin/navigation/LocateCommandMixin.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/mixin/navigation/SpreadPlayersCommandMixin.java` | B | todo | (2 compile errors; missing: teleportTo) |
| `common/src/main/java/dev/cubism/mixin/navigation/CloneTargetAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/navigation/CommandSourceStackMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/navigation/MapItemSavedDataMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/navigation/SpreadPlayersPositionMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/navigation/WorldCoordinatesMixin.java` | A | todo |  |

### main: mixin/nether

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/nether/NetherPortalBlockMixin.java` | B | todo | (signature changed: getPortalDestination) |
| `common/src/main/java/dev/cubism/mixin/nether/PortalForcerMixin.java` | A | todo |  |

### main: mixin/network

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/network/PlayerListMixin.java` | A | todo |  |

### main: mixin/structure

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/structure/SpreadingPlacementAccessor.java` | C | todo | Target RandomSpreadStructurePlacement fields. (target gone: AbstractSpreadingStructurePlacement; 2 compile errors; missing: frequency) |
| `common/src/main/java/dev/cubism/mixin/structure/ChunkGeneratorMixin.java` | B | todo | (signature changed: createStructures) |
| `common/src/main/java/dev/cubism/mixin/structure/ChunkGeneratorStructureStateMixin.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/mixin/structure/JigsawStructureMixin.java` | B | todo | (4 compile errors; missing: addPieces) |
| `common/src/main/java/dev/cubism/mixin/structure/RandomSpreadStructurePlacementMixin.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/mixin/structure/StructureMixin.java` | B | todo | (8 compile errors; signature changed: generate) |
| `common/src/main/java/dev/cubism/mixin/structure/StructureStartMixin.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/mixin/structure/ChunkGeneratorInvoker.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/structure/JigsawPlacerMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/structure/JigsawStructureAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/structure/PoolElementStructurePieceAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/structure/StructurePieceMixin.java` | A | todo |  |

### main: mixin/time

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/time/ServerLevelMixin.java` | C | todo | Rework sleep and time on ServerLevel tickTime. (11 compile errors; missing: moveToTimeMarker, distanceToSqr; signature changed: <init>, explode) |
| `common/src/main/java/dev/cubism/mixin/time/PhantomSpawnerMixin.java` | B | todo | (signature changed: tick) |
| `common/src/main/java/dev/cubism/mixin/time/ServerChunkCacheMixin.java` | B | todo | (1 compile errors; missing: tickSpawningChunk) |
| `common/src/main/java/dev/cubism/mixin/time/ServerPlayerMixin.java` | B | todo | (4 compile errors; signature changed: startSleepInBed) |
| `common/src/main/java/dev/cubism/mixin/time/AttributeTrackSamplerAccessor.java` | D | dropped | DROP: no environment attributes; see CubeTime. (target gone: AttributeTrackSampler; 7 compile errors; missing: clock, modifier, argumentSampler) |
| `common/src/main/java/dev/cubism/mixin/time/EnvironmentAttributeSystemMixin.java` | D | dropped | DROP: apply local time through level time getters. (target gone: EnvironmentAttributeSystem; 3 compile errors; missing: addDynamicLayers) |

### main: mixin/tracking

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/tracking/ChunkMapMixin.java` | B | todo | (5 compile errors; missing: anyPlayerCloseEnoughForSpawningInternal, copyOf, position, hasPlayersNearby …) |
| `common/src/main/java/dev/cubism/mixin/tracking/ServerGamePacketListenerImplMixin.java` | B | todo | (4 compile errors; missing: handlePlayerPositionChange) |
| `common/src/main/java/dev/cubism/mixin/tracking/ChunkMapAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/tracking/ChunkMapTrackedEntityMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/tracking/PlayerListMixin.java` | A | todo |  |

### main: mixin/worldgen

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/mixin/worldgen/ChunkGeneratorBiomesMixin.java` | C | todo | Target ChunkGenerator.createBiomes. (2 compile errors; missing: doCreateBiomes, createResolverForChunk) |
| `common/src/main/java/dev/cubism/mixin/worldgen/FeaturePlacerMixin.java` | C | todo | Guard writes in ChunkGenerator.applyBiomeDecoration. (target gone: FeaturePlacer; 3 compile errors; missing: place) |
| `common/src/main/java/dev/cubism/mixin/worldgen/MaterialSystemMixin.java` | C | todo | Target SurfaceSystem. (target gone: MaterialSystem; 4 compile errors; missing: buildSurface, erodedBadlandsExtension, frozenOceanExtension, min) |
| `common/src/main/java/dev/cubism/mixin/worldgen/MonsterRoomFeatureMixin.java` | C | todo | Re-check place signature and call site. (missing: place) |
| `common/src/main/java/dev/cubism/mixin/worldgen/MultiNoiseBiomeSourceMixin.java` | C | todo | Hook getNoiseBiome directly. (missing: lambda$createResolver$0, getNoiseBiome, lambda$createResolverForChunk$0) |
| `common/src/main/java/dev/cubism/mixin/worldgen/NoiseBasedChunkGeneratorMixin.java` | C | todo | Rewrite on doFill, buildSurface and applyCarvers. (26 compile errors; missing: buildTerrain, noiseSettings, clampToHeightAccessor, applyCarvingMask …; signature changed: doFill, buildSurface) |
| `common/src/main/java/dev/cubism/mixin/worldgen/NoiseBasedCountPlacementMixin.java` | C | todo | Re-find placement count fields. (4 compile errors; missing: noiseToCountRatio, noiseFactor, noiseOffset) |
| `common/src/main/java/dev/cubism/mixin/worldgen/NoiseThresholdCountPlacementMixin.java` | C | todo | Re-find placement count fields. (4 compile errors; missing: noiseLevel, belowNoise, aboveNoise) |
| `common/src/main/java/dev/cubism/mixin/worldgen/RandomStateMixin.java` | C | todo | Wrap the noise router with mapAll in RandomState. (6 compile errors; missing: densityFunctionCompiler, getSampler) |
| `common/src/main/java/dev/cubism/mixin/worldgen/StretchedAnchorMixin.java` | C | todo | No RelativeToSeaLevel anchor; adjust VerticalAnchor resolve. (target gone: RelativeToSeaLevel; missing: resolveY) |
| `common/src/main/java/dev/cubism/mixin/worldgen/DedicatedServerPropertiesMixin.java` | B | todo | (signature changed: create) |
| `common/src/main/java/dev/cubism/mixin/worldgen/HeightRangePlacementMixin.java` | B | todo | (missing: modify) |
| `common/src/main/java/dev/cubism/mixin/worldgen/MinecraftServerMixin.java` | B | todo | (5 compile errors; missing: levelLoadListener, selectLevelLoadFocusPos, setInitialSpawn, start; signature changed: createLevels, prepareLevels) |
| `common/src/main/java/dev/cubism/mixin/worldgen/NoiseStateProviderMixin.java` | B | todo | (signature changed: getState) |
| `common/src/main/java/dev/cubism/mixin/worldgen/RegionFileStorageMixin.java` | B | todo | (signature changed: getRegionFile) |
| `common/src/main/java/dev/cubism/mixin/worldgen/SpaceChunksMixin.java` | B | todo | (2 compile errors; signature changed: createStructures) |
| `common/src/main/java/dev/cubism/mixin/worldgen/AboveBottomAnchorMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/BelowTopAnchorMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/ChunkGeneratorAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/RandomStateAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/TrapezoidHeightAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/UniformHeightAccessor.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/WorldGenRegionMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/WorldGenerationContextMixin.java` | A | todo |  |
| `common/src/main/java/dev/cubism/mixin/worldgen/WorldPresetsMixin.java` | A | todo |  |

### main: network

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/network/CubeNetworking.java` | B | todo | (2 compile errors) |

### main: platform

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/platform/Platform.java` | A | ported |  |

### main: seam

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/seam/SeamCrossing.java` | C | todo | Rewrite entity move and save calls; logic should carry over. (53 compile errors) |
| `common/src/main/java/dev/cubism/seam/SeamTrackingView.java` | C | todo | Implement the 1.21.1 ChunkTrackingView interface. (16 compile errors) |
| `common/src/main/java/dev/cubism/seam/SeamInteraction.java` | B | todo | (7 compile errors) |
| `common/src/main/java/dev/cubism/seam/SeamLight.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/seam/SeamStates.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/seam/SeamUpdates.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/seam/TurnedContainer.java` | B | todo | (6 compile errors) |
| `common/src/main/java/dev/cubism/seam/ItemAim.java` | A | todo |  |
| `common/src/main/java/dev/cubism/seam/SeamContact.java` | A | todo |  |
| `common/src/main/java/dev/cubism/seam/SpreadArea.java` | A | todo |  |

### main: time

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/time/CubeTime.java` | C | todo | Redesign: no world clocks; override day time per face. (25 compile errors) |
| `common/src/main/java/dev/cubism/time/CubeTimeLevel.java` | A | todo |  |

### main: worldgen

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/worldgen/CubeDensityFunctions.java` | C | todo | Rewrite on the 1.21.1 DensityFunction interface. (138 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/CubePregen.java` | C | todo | Rewrite with 1.21.1 ticket types. (15 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/FlatDensitySampler.java` | C | todo | Fold into a 1.21.1 DensityFunction. (12 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/SeamDensity.java` | C | todo | Rewrite on the 1.21.1 DensityFunction interface. (75 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/CubeBiomeMap.java` | B | todo | (9 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/CubeClimate.java` | B | todo | (3 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/PlanetMap.java` | B | todo | (3 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/VanillaHeights.java` | B | todo | (2 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/CubeSettings.java` | A | todo |  |
| `common/src/main/java/dev/cubism/worldgen/FlatLayers.java` | A | todo |  |
| `common/src/main/java/dev/cubism/worldgen/SeamRandomState.java` | A | todo |  |

### main: worldgen/structure

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/java/dev/cubism/worldgen/structure/FoldedStarts.java` | C | todo | Adapt to 1.21.1 StructureStart and pieces. (21 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/LegLanding.java` | C | todo | Adapt to 1.21.1 structure piece API. (11 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/NetherComplexes.java` | C | todo | Adapt to 1.21.1 structure generation API. (12 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/CubeStructureMap.java` | B | todo | (10 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/StructureMargins.java` | B | todo | (4 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/StructureVerifier.java` | B | todo | (4 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/WholeRooms.java` | B | todo | (1 compile errors) |
| `common/src/main/java/dev/cubism/worldgen/structure/CubeStructureSearch.java` | A | todo |  |
| `common/src/main/java/dev/cubism/worldgen/structure/FeatureTransaction.java` | A | todo |  |
| `common/src/main/java/dev/cubism/worldgen/structure/SeamFold.java` | A | ported |  |
| `common/src/main/java/dev/cubism/worldgen/structure/StartClip.java` | A | todo |  |
| `common/src/main/java/dev/cubism/worldgen/structure/StrongholdPositions.java` | A | todo |  |

### neoforge: (root)

| File | Tag | Status | Note |
|---|---|---|---|
| `neoforge/src/main/java/dev/cubism/neoforge/CubismNeoForge.java` | B | partial | Skeleton entry point only; upstream event wiring still to port. |
| `neoforge/src/main/java/dev/cubism/neoforge/NeoForgePlatform.java` | B | ported |  |

### neoforge: client

| File | Tag | Status | Note |
|---|---|---|---|
| `neoforge/src/main/java/dev/cubism/neoforge/client/CubismNeoForgeClient.java` | B | todo | (3 compile errors) |
| `neoforge/src/main/java/dev/cubism/neoforge/client/NeoForgeClientPlatform.java` | A | todo |  |

### neoforge: compat/chunky/mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `neoforge/src/main/java/dev/cubism/neoforge/compat/chunky/mixin/NeoForgeWorldMixin.java` | compat | todo | (3 compile errors) |

### neoforge: mixin

| File | Tag | Status | Note |
|---|---|---|---|
| `neoforge/src/main/java/dev/cubism/neoforge/mixin/MinecraftMixin.java` | C | todo | Hook Minecraft.updateLevelInEngines equivalent (setLevel). (missing: updateLevelInEngines) |
| `neoforge/src/main/java/dev/cubism/neoforge/mixin/EntityMixin.java` | B | todo | (missing: restituteMovementAfterCollisions) |
| `neoforge/src/main/java/dev/cubism/neoforge/mixin/ClientPacketListenerMixin.java` | A | todo |  |
| `neoforge/src/main/java/dev/cubism/neoforge/mixin/EnhancedBlockModelLighterMixin.java` | compat | todo | (5 compile errors) |
| `neoforge/src/main/java/dev/cubism/neoforge/mixin/FullFaceCalculatorMixin.java` | compat | todo | (3 compile errors) |

### resources

| File | Tag | Status | Note |
|---|---|---|---|
| `common/src/main/resources/assets/cubism/equipment/heavy_boots.json` | C | todo | Register an ArmorMaterial instead. |
| `common/src/main/resources/assets/cubism/items/budding_bedrock.json` | C | todo | Use models/item instead. |
| `common/src/main/resources/assets/cubism/items/heavy_boots.json` | C | todo | Use models/item instead. |
| `common/src/main/resources/assets/cubism/items/heavy_upgrade_smithing_template.json` | C | todo | Use models/item instead. |
| `common/src/main/resources/assets/cubism/shaders/core/air.fsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/cubism/shaders/core/air.vsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/cubism/shaders/core/air_blit.fsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/cubism/shaders/core/planet.fsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/cubism/shaders/core/planet.vsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/cubism/textures/entity/equipment/humanoid/heavy_boots.png` | C | todo | Register an ArmorMaterial instead. |
| `common/src/main/resources/assets/cubism/textures/entity/equipment/humanoid_baby/heavy_boots.png` | C | todo | Register an ArmorMaterial instead. |
| `common/src/main/resources/assets/minecraft/shaders/core/clouds.fsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/minecraft/shaders/core/clouds.vsh` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/assets/minecraft/shaders/include/sample_lightmap.glsl` | C | todo | Rewrite as a 1.21.1 shader program. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_128.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_192.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_256.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_320.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_384.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_448.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/dimension_type/cube_overworld_512.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/recipe/brewing/lingering_potion_awkward_shulker_shell.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/lingering_potion_steadfast_redstone.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/potion_awkward_shulker_shell.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/potion_long_steadfast_gunpowder.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/potion_steadfast_gunpowder.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/potion_steadfast_redstone.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/splash_potion_awkward_shulker_shell.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/splash_potion_long_steadfast_dragon_breath.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/splash_potion_steadfast_dragon_breath.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/recipe/brewing/splash_potion_steadfast_redstone.json` | C | todo | Register through RegisterBrewingRecipesEvent. |
| `common/src/main/resources/data/cubism/trade_set/armorer/heavy_upgrade_smithing_template.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/armorer/level_2.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/armorer/level_3.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/armorer/level_4.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/armorer/level_5.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/cartographer/level_3.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/cartographer/level_4.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/fisherman/level_2.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/fisherman/level_3.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/fisherman/level_5.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/librarian/level_3.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/librarian/level_4.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/wandering_trader/common.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/wandering_trader/echo_shard.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/wandering_trader/uncommon.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/trade_set/weaponsmith/level_5.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/bolt_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/coast_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/dune_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/flow_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/heavy_upgrade_smithing_template.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/host_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/raiser_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/sentry_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/shaper_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/silence_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/tide_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/vex_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/ward_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/wayfinder_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/armorer/wild_trim.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/cartographer/flow_banner_pattern.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/cartographer/guster_banner_pattern.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/fisherman/heart_of_the_sea.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/fisherman/prismarine_crystals.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/fisherman/prismarine_shard.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/fisherman/sponge.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/librarian/swift_sneak_book.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/librarian/wind_burst_book.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/angler_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/archer_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/arms_up_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/blade_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/brewer_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/burn_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/danger_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/echo_shard.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/explorer_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/friend_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/heart_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/heartbreak_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/howl_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/miner_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/mourner_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/plenty_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/prize_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/sheaf_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/shelter_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/skull_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/sniffer_egg.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/snort_pottery_sherd.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/villager_trade/weaponsmith/wind_charge.json` | C | todo | Replace with VillagerTradesEvent / WandererTradesEvent code. |
| `common/src/main/resources/data/cubism/worldgen/noise_settings/seam.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/main/resources/data/cubism/worldgen/noise_settings/seam_nether.json` | C | todo | Rewrite in the 1.21.1 format. |
| `common/src/client/resources/cubism.client.mixins.json` | B | todo | Review. |
| `common/src/main/resources/META-INF/accesstransformer.cfg` | B | todo | Emptied; restore entries as code needs them. |
| `common/src/main/resources/assets/cubism/blockstates/budding_bedrock.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/icon.png` | B | ported |  |
| `common/src/main/resources/assets/cubism/lang/en_us.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/lang/fr_fr.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/lang/pt_br.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/lang/ru_ru.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/models/block/budding_bedrock.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/models/item/heavy_boots.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/models/item/heavy_upgrade_smithing_template.json` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/textures/block/budding_bedrock.png` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/textures/item/heavy_boots.png` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/textures/item/heavy_upgrade_smithing_template.png` | B | todo | Review. |
| `common/src/main/resources/assets/cubism/textures/mob_effect/steadfast.png` | B | todo | Review. |
| `common/src/main/resources/cubism.mixins.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/recipe/heavy_boots.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/recipe/heavy_upgrade_smithing_template.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/tags/block/acts_on_any_face.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/tags/item/repairs_heavy_boots.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/worldgen/feature/core_cavern.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/worldgen/placed_feature/core_cavern.json` | B | todo | Review. |
| `common/src/main/resources/data/cubism/worldgen/world_preset/cube.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/loot_table/entities/creeper.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/loot_table/gameplay/hero_of_the_village/mason_gift.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/loot_table/gameplay/hero_of_the_village/weaponsmith_gift.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/block/blocks_wind_charge_explosions.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/block/dragon_immune.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/block/features_cannot_replace.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/block/geode_invalid_blocks.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/block/uncarvable.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/block/wither_immune.json` | B | todo | Review. |
| `common/src/main/resources/data/minecraft/tags/worldgen/world_preset/normal.json` | B | todo | Review. |
| `neoforge/src/main/resources/META-INF/neoforge.mods.toml` | B | partial | Rewritten for 1.21.1; mixin configs to add back. |
| `neoforge/src/main/resources/META-INF/services/dev.cubism.client.platform.ClientPlatform` | B | todo | Review. |
| `neoforge/src/main/resources/META-INF/services/dev.cubism.platform.Platform` | B | ported |  |
| `neoforge/src/main/resources/cubism.neoforge.mixins.json` | B | todo | Review. |
| `neoforge/src/main/resources/data/cubism/neoforge/biome_modifier/core_cavern.json` | B | todo | Review. |
| `common/src/client/resources/cubism.client.compat.voicechat.mixins.json` | later | todo |  |
| `common/src/client/resources/cubism.compat.distanthorizons.client.mixins.json` | compat | todo |  |
| `common/src/client/resources/cubism.compat.entityculling.mixins.json` | compat | todo |  |
| `common/src/client/resources/cubism.compat.flashback.mixins.json` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/resources/cubism.compat.iris.mixins.json` | compat | todo |  |
| `common/src/client/resources/cubism.compat.lambdabettergrass.mixins.json` | later | todo |  |
| `common/src/client/resources/cubism.compat.sodium.mixins.json` | compat | todo |  |
| `common/src/client/resources/cubism.compat.sound_physics_remastered.mixins.json` | compat | todo |  |
| `common/src/client/resources/cubism.compat.voxy.mixins.json` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/client/resources/cubism.compat.xaerominimap.mixins.json` | compat | todo |  |
| `common/src/client/resources/cubism.compat.xaeroworldmap.mixins.json` | later | todo |  |
| `common/src/main/resources/cubism.compat.chunky.mixins.json` | compat | todo |  |
| `common/src/main/resources/cubism.compat.distanthorizons.mixins.json` | compat | todo |  |
| `common/src/main/resources/cubism.compat.lithostitched.mixins.json` | compat | todo |  |
| `common/src/main/resources/cubism.compat.server_replay.mixins.json` | later | todo |  |
| `common/src/main/resources/cubism.compat.voicechat.mixins.json` | later | todo |  |
| `common/src/main/resources/cubism.compat.voxyworldgenv3.mixins.json` | later | todo |  |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/copper_nautilus_armor.json` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/diamond_nautilus_armor.json` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/golden_nautilus_armor.json` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `common/src/main/resources/data/cubism/villager_trade/wandering_trader/iron_nautilus_armor.json` | D | dropped | Not available for NeoForge 1.21.1, or item does not exist. |
| `neoforge/src/main/resources/cubism.compat.chunky.neoforge.mixins.json` | compat | todo |  |
