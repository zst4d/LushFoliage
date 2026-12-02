# LushFoliage Modern Rewrite Plan

Branch: `fabric-26.3`
Status: planning baseline derived from the feature, patch, dynamic-effects and registry audits. No modern feature implementation is claimed by this document.

## Rewrite rules

- Treat the legacy 1.12.2 implementation as a behavioral reference and asset source, not code to mechanically port.
- Target the current Fabric/Minecraft APIs for the selected branch; verify actual mappings and renderer API versions before writing adapters.
- Keep vanilla support complete. Sodium is an optional integration and must not be required to load or use LushFoliage.
- Use Mixins only for narrowly scoped gaps that cannot be handled by supported Fabric APIs.
- Do not add custom OpenGL entrypoints just because Sodium is present. Query actual context capabilities and use safe fallbacks.
- Keep static geometry in chunk mesh generation; keep particles and any animated effects in dynamic systems.
- Prefer small, measurable changes with a testable parity goal per feature.

## Architecture boundaries

### Core feature layer

Owns pure decisions and data:
- Feature configuration and validation.
- Block/model/texture matching rules.
- Deterministic position-based variation.
- Placement predicates and neighbor checks.
- Feature geometry descriptions or mesh emission contract.

Must not depend on Sodium internals, raw OpenGL state, old Forge classes, or per-frame callbacks.

### Resource reload layer

Owns:
- Source texture/model resolution.
- Generated texture preparation and registration.
- Texture-to-leaf-particle mappings.
- Immutable feature metadata snapshot publication.
- Reload-safe identifiers and diagnostics.

No image processing or model matching should occur in the hot per-block path.

### Vanilla renderer adapter

Owns the current Fabric renderer integration:
- Feature invocation during the appropriate block/chunk mesh build.
- Correct render layer, tint, AO, light and culling behavior.
- Mesh emission using current vertex formats and lifecycle.
- Chunk rebuild invalidation after config/resource changes.

### Sodium adapter

Optional, isolated module or adapter:
- Uses a supported Sodium integration surface for the target version.
- Shares core placement and feature metadata with vanilla.
- Avoids direct internal injection unless required and version-pinned.
- Has a clear no-Sodium fallback and compatibility test matrix.

### Dynamic effects

Owns:
- Falling leaves and rising soul particle providers/ticking.
- Client-world scoped wind state.
- Bounded trail storage and particle budgets.
- Cleanup on world unload, disconnect and resource reload.

Dynamic effects must not cause static chunk meshes to rebuild every tick.

## Implementation phases and gates

### Phase 0 — repository/build baseline

- Confirm exact Minecraft version, Fabric Loader/API, mappings and Java toolchain for branch.
- Establish a clean minimal Fabric client mod build.
- Remove legacy ForgeGradle/FML/coremod assumptions only after the baseline builds.
- Add CI compile and metadata validation.

Gate: clean checkout builds in CI without relying on a developer-local cache.

### Phase 1 — minimal mod lifecycle and resource reload

- Establish entrypoints, metadata, config loading and resource reload listener.
- Add immutable config/resource snapshot types.
- Add diagnostics for unmatched block/model/texture rules.
- No feature rendering yet.

Gate: launches in a clean client; reloads resources repeatedly without stale references.

### Phase 2 — feature matching and geometry contract

- Implement identifiers/tags plus user matching rules.
- Define deterministic seed and bounded geometry emission API.
- Add unit tests for blacklist/whitelist precedence, model matching and stable variants.
- Keep renderer-specific APIs behind adapter interfaces.

Gate: same input state/position/config produces identical feature decisions.

### Phase 3 — first static features

Recommended order:
1. Short grass and grass overlays.
2. Leaves.
3. Connected grass.
4. Mycelium.
5. Cactus.
6. Reeds.
7. Coral/algae/lilypad/surface growth.

Each feature should land independently with screenshots or parity cases and chunk-build measurements.

Gate: feature can be enabled/disabled independently; no visible duplicate base geometry; no excessive allocations.

### Phase 4 — Sodium compatibility

- Add optional Sodium adapter for the exact target version.
- Verify the same placement and geometry rules in vanilla and Sodium.
- Test reload, chunk rebuild, culling, AO, tint and renderer toggles.
- Add capability checks only for a concrete optional fast path.

Gate: Sodium absent means mod still loads; Sodium present means feature parity and no renderer crashes.

### Phase 5 — dynamic effects

- Implement wind service and falling leaves.
- Implement rising soul with bounded ring-buffer trail.
- Add spawn budgets and config clamping.
- Verify world/resource lifecycle and texture fallback.

Gate: no cross-world state leaks, no unbounded allocations, particle stress test passes.

### Phase 6 — parity, performance and cleanup

- Compare all legacy features/settings against audit docs.
- Remove unused legacy assets/code only after licensing/provenance review.
- Benchmark chunk build CPU, allocations, mesh vertex counts, particle tick CPU, and frame-time p50/p95/p99/max.
- Record vanilla and Sodium results separately.

Gate: documented feature parity gaps, known limitations, and repeatable benchmark procedure.

## Immediate next task

Before coding the renderer, identify the exact supported Fabric renderer hook for the branch's Minecraft version and determine whether the target Sodium version exposes a compatible supported adapter. Then build a tiny vertical slice: one feature, one generated mesh path, reload-safe metadata, and a vanilla/Sodium parity test. Do not begin by porting the legacy central RenderingHandler or ModelRenderer.
