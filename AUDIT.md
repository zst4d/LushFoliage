# LushFoliage Rewrite Audit

Target branch: `fabric-26.3`
Audit baseline: current source tree at audit time
Goal: rewrite the 1.12.2 LushFoliage/RLFoliage implementation for modern Fabric and Minecraft 26.3, using Mixins instead of ASM/coremod patches and supporting Sodium as an optional renderer integration.

## Audit status

This document records the initial architecture and source inventory audit. It is not a claim that every legacy method has already been line-by-line reviewed. The detailed feature parity checklist should be updated as each feature is inspected and implemented.

## Current repository state

The branch is still structurally the legacy Forge 1.12.2 project:
- ForgeGradle, Forge 1.12.2 and Java 8 configuration remain in `build.gradle` / `gradle.properties`.
- Build plugins include ForgeGradle, Sponge Mixin and FancyGradle; FancyGradle enables legacy resource/coremod/ASM/mergetool patches.
- Bootstrap uses Forge `@Mod`, FML lifecycle and Forge event registration.
- Legacy resource pack injection is used for generated textures.
- Existing code references old Forge, OptiFine, Forestry, Nothirium, Celeritas and VintageFix integration points.
- Legacy render code depends on `IBlockState`, `IBlockAccess`, `BufferBuilder`, `BlockRenderLayer` and old chunk rebuild internals.

The current source is therefore a behavioral/visual reference, not a direct port base.

## Systems identified

### Build, bootstrap and config
- Replace ForgeGradle with Fabric Loom and target the exact MC 26.3 mappings/toolchain.
- Replace Forge entrypoints, lifecycle events, config events and registries with Fabric/modern equivalents.
- Replace `ForgeConfigHandler` with a modern config schema. Preserve feature settings and validation, not the old config implementation.
- Preserve user-defined block/class/texture matching where feasible, but migrate from legacy class-name assumptions to modern block IDs, tags, model/texture selectors or explicit match rules.
- Remove Forge access transformers, `mcmod.info`, FML manifest/coremod attributes and reobfuscation tasks.

### Legacy patch / Mixin inventory
The source contains mixins/accessors for:
- Old chunk rebuild/block render interception (`RenderChunkMixin`, vanilla/non-OptiFine variants).
- Model loading and texture utilities.
- Ambient occlusion data and pooled block positions.
- World/client update behavior.
- OptiFine, Forestry, Nothirium, Celeritas and VintageFix-specific paths.

For each legacy patch, record its purpose and classify it as:
1. Fabric API or supported renderer hook replacement;
2. narrow Mixin injection/accessor;
3. optional compatibility integration;
4. obsolete workaround to delete.

Do not mechanically translate old ASM or broad redirects. Prefer narrow injections and stable call sites; avoid `@Overwrite` unless no smaller intervention is viable.

### Rendering and model pipeline
Legacy central path: `RenderingHandler` dispatches feature renderers during block rendering. `BlockContext` provides state/neighborhood access. `ModelRenderer`, `Model`, `Quad`, `Vertex`, `AoData`, shader classes and `RenderVertex` implement custom geometry, UVs, AO and shading.

Rewrite as separate layers:
- Feature/placement logic: determines whether and what to render.
- Geometry description/generation: deterministic, reusable mesh data.
- Renderer adapter: modern Fabric/vanilla path.
- Optional Sodium adapter: only renderer-specific integration that is necessary and supported.

Static foliage should be emitted into the appropriate chunk mesh/build phase where the modern APIs permit it, rather than redrawn per frame. Dynamic wind/particles belong in a separate dynamic effect path. Validate chunk rebuild cost, vertex count, allocations, and frame-time percentiles.

### Features found in source
- Grass: short/long grass, connected grass, snow overlay, grass top overlays.
- Leaves: leaf geometry, dense mode, internal-face hiding, snow overlays, wind shading and leaf texture mapping.
- Cactus: custom stem/arm/cross geometry and texture variants.
- Coral/crust: biome/water/population-conditioned geometry.
- Algae: underwater vegetation with biome/population rules and wind option.
- Lilypad: roots and optional flower.
- Mycelium: surface growth and snow behavior.
- Netherrack and packed ice: randomized surface growth/population.
- Reeds: height/placement variants and wind option.
- Particles: falling leaves, rising soul/trail, wind tracking.

For every feature, preserve observable behavior/config semantics where desirable, but re-evaluate old renderer assumptions and expensive state queries.

### Registries and feature matching
Legacy registries map block states/model textures to feature metadata for grass, leaves, cactus and leaf particles. The new version should:
- Use modern block/model/texture identifiers and tags.
- Resolve expensive model/texture metadata during reload, not during every block or frame.
- Make lookup immutable or safely snapshot-based during world rendering.
- Keep user mappings explicit and robust to resource-pack reloads.

### Generated resources and assets
Legacy `GeneratorPack` injects a custom Forge resource pack. Generators include leaf texture/mask processing, connected grass, short grass, reeds and parameterized generated resource names. Rewrite using modern resource reload/texture registration mechanisms; avoid ad hoc resource pack injection and repeated image processing during chunk rebuilds.

The existing textures, masks, language files, leaf texture mappings and animated soul texture are valuable parity assets. Audit each asset for licensing/provenance and modern resource path/metadata requirements before moving it.

### Particle and wind systems
Falling leaves use leaf/block color, texture mapping, lifetime, motion, collision/fade behavior and wind. Rising soul uses animated head textures and a trail. Wind is a client-side smoothed target vector influenced by rain/storm strength.

Rewrite with modern particle registration/rendering and tick lifecycle. Use bounded storage for trails, deterministic or seeded motion where possible, and ensure world unload/resource reload clears references. Do not retain the old custom OpenGL state path.

## Sodium and GPU capability policy

Sodium is an optional renderer integration target; it does not itself expose additional OpenGL extensions. The OpenGL context/driver determines supported version, extensions and function entry points.

- Keep core LushFoliage functional without Sodium.
- Prefer supported Fabric rendering/model APIs that work with both vanilla and Sodium.
- Keep Sodium-specific code in a separate integration module/source set or narrowly isolated adapter.
- Query actual context capabilities before enabling optional GPU paths; include a fallback.
- Do not assume vanilla chunk renderer internals or patch Sodium internals without a documented compatibility reason.
- Treat shader/GL extension use as a renderer-owned capability, not something feature code calls ad hoc.
- Test Sodium present/absent, resource reload, chunk rebuild/unload, world transition and supported GPU capability profiles.

## High-risk rewrite areas
1. Chunk mesh integration and correct feature visibility/face culling.
2. AO/lighting parity with modern vertex formats and renderer lighting.
3. Stable random placement across chunk rebuilds and reloads.
4. Connected grass and leaf internal-face checks without repeated neighborhood work.
5. Generated textures/resource reload correctness and cache invalidation.
6. Optional Sodium integration without hard dependency or mixin conflicts.
7. Dynamic wind/particles without per-frame allocations or unbounded trails.
8. Config migration and preserving user-defined matching rules.

## Suggested implementation sequence
1. Replace build metadata/bootstrap and get a clean Fabric 26.3 dev launch.
2. Establish feature registry/config/resource reload foundations.
3. Implement one representative static feature (grass) in vanilla and Sodium environments.
4. Validate geometry, lighting, chunk rebuild behavior and performance.
5. Add leaves and connected grass; then the remaining static features.
6. Add particles/wind as a separate dynamic system.
7. Reintroduce optional compatibility only after core parity and tests.

## Validation requirements
- Build and launch on target MC 26.3.
- Run with vanilla renderer and Sodium, both with and without optional integration present.
- Compare screenshots/feature behavior against the legacy mod.
- Measure chunk rebuild duration, allocations, vertex counts, CPU usage, p50/p95/p99/max frame time and frame-time spikes; FPS alone is insufficient.
- Test resource-pack reload, config changes, world unload/rejoin, chunk unload/rebuild and missing/unsupported texture cases.
- Keep each feature migration small enough to isolate regressions.
