# LushFoliage Registry, Configuration and Resource-Reload Audit

Branch: `fabric-26.3`
Status: legacy registry/configuration implementation inspected. This is a migration specification, not an implementation claim.

## Legacy matching model

### Block matching

`BlockMatcherRegistry.BlockMatcher` accepts class-name whitelist and blacklist suppliers.

- Class names are parsed with `Class.forName`; invalid names are logged and ignored.
- A blacklist class wins over every whitelist match.
- Whitelist matching uses `configuredClass.isAssignableFrom(actualBlockClass)`, so subclasses match.
- The registry precomputes matches for registered blocks during refresh and falls back to live class matching for blocks absent from that cache.
- Matchers are held in a global static list and refreshed together.

### Model and texture matching

`ModelRenderRegistryBase` combines two kinds of matching:

1. Block class matcher determines which block types are eligible.
2. Configured model locations and texture-variable names select the block model to interpret.

For eligible block states, model data is examined during model loading. The registry walks distinct model locations, tests whether a model derives from a configured model location, resolves named texture variables, and rejects entries with missing texture names. A model key registers generated sprites before atlas stitching and resolves atlas sprites after stitching.

Current implementation details that must not be copied blindly:
- Class-name reflection and Forge registry enumeration.
- A mutable global list of all matchers.
- Separate mutable maps for model keys and resolved values with implicit lifecycle.
- Forge texture-stitch events and direct atlas sprite handles.
- Processing model variants through legacy `ModelBlock`/`IModel` assumptions.

## Feature registries

### Grass registry

- Matches configured grass block classes and model/texture layouts.
- Resolves top and bottom textures.
- Generates short and long connected-grass side overlays from the top texture.
- Derives an optional color override from the average top-texture color: sufficiently saturated textures use a brightened texture-derived color; otherwise the feature uses the block's tint.
- Supplies resolved grass data to grass and connected-grass renderers.

### Leaf registry

- Matches configured leaf classes and model layouts.
- Generates a round-leaf texture from the source texture and a leaf type.
- Leaf type is resolved from user-configurable texture-name mappings; unmatched textures use the default type.
- Stores the generated leaf sprite, type and average color; particle texture sets are looked up by type.

### Cactus registry

- Resolves top, bottom and side textures.
- Side texture selection is direction/rotation aware and can select among multiple side variants using position-derived randomness.
- New implementation should preserve deterministic variant choice without retaining legacy shader/model context objects.

### Leaf-particle registry

- Loads texture-to-type mappings from a resource file.
- Mapping supports optional namespace plus a path substring; matching is case-insensitive and strips a leading `blocks/` from the compared path.
- Registers per-type particle texture sets, plus a default set.
- Missing per-type sets fall back to default.
- Mapping order currently matters because the first matching entry is selected.

## Configuration migration

Legacy configuration is grouped by feature and includes:
- Enable toggles and geometry controls (offset, size, height ranges, chance/population).
- Biome allowlists for features such as coral and algae.
- Class whitelists/blacklists for supported modded blocks.
- Model location and texture-variable matching rules.
- Particle settings, wind/shader toggles and global patch toggles.

Preserve user-visible behavior, but redesign the representation:
- Prefer namespaced block identifiers and tags for common matching.
- Keep explicit optional compatibility rules for modded blocks that cannot be covered by tags.
- Support user-defined block/model/texture rules without requiring Java class names.
- Define validation and clamping centrally; reject malformed identifiers with a useful config diagnostic.
- Separate persistent config values from derived runtime caches.
- Document which settings require resource reload, chunk rebuild, or only a particle/config refresh.

## Modern registry architecture

Recommended ownership:

1. **Config snapshot** — validated immutable user settings, published atomically after config load/change.
2. **Resource-reload snapshot** — resolved model/texture metadata and generated resource descriptors, rebuilt during resource reload.
3. **Block/feature lookup** — immutable lookup keyed by block/state/model identifiers; no global mutable matcher list.
4. **Chunk-build context** — references the stable snapshot for the duration of one mesh build; no per-block registry reconstruction.
5. **Dynamic-effect services** — separate client-world-scoped particle/wind state, not embedded in static mesh registries.

Do not hold live atlas sprite objects across reloads unless the target renderer API explicitly guarantees their lifecycle. Resolve identifiers and derived data during reload, then publish a new snapshot; old chunk meshes are invalidated/rebuilt through the supported resource/model reload path.

## Reload and invalidation contract

- Config edit: validate and publish a new config snapshot.
- Model/resource reload: rebuild model matches, texture mappings, generated textures and feature metadata.
- Chunk rebuild: consume current immutable snapshot; feature placement and random variants remain stable for a fixed world position and config.
- World unload: clear world-scoped particle/wind references; do not clear global resource metadata unnecessarily.
- Sodium integration: consume the same feature metadata and geometry contract as vanilla. Keep any renderer-specific mesh adapter isolated and optional.

## Risks and required tests

- Blacklist precedence and subclass matching parity.
- Duplicate/overlapping model and texture rules; deterministic first-match ordering.
- Missing/invalid texture references and generated-texture failure fallback.
- Resource reload while a world is open; no stale sprite or model references.
- Config change invalidation: correct chunk rebuilds without forcing a full world reload.
- Modded block registration before/after matcher initialization.
- Stable feature variants across chunk rebuilds and renderer selection.
- Vanilla and Sodium parity for geometry, culling, tint, AO and reload lifecycle.
- Measure reload time, chunk-build time, allocations, and frame-time p50/p95/p99/max.

## Migration decision

Treat the legacy registries as a behavioral reference, not as a framework to port. Rebuild matching around modern identifiers/tags plus explicit user rules; resolve all resource-dependent data at reload boundaries; make chunk-build reads immutable and allocation-light. This avoids the old reflection-heavy, globally mutable, event-driven cache lifecycle while preserving compatibility behavior where it matters.
