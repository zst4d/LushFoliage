# LushFoliage Feature Parity Audit — Coral, Algae, Lilypad and Surface Growth

Branch: `fabric-26.3`
Status: inspected the legacy feature handlers and settings. This is behavior/specification documentation only; no modern renderer implementation is claimed.

## Coral

Legacy source: `RenderCoral`.

- Enabled by default; only added during cutout rendering.
- Matches configured sand-class blocks and a configured biome allowlist (default river, ocean, beach).
- Requires water immediately above. By default, water must also exist two blocks above; `Shallow Water` disables that second-water requirement.
- Population uses position-based simplex noise; population 64 bypasses the population filter.
- Builds a crossed vertical coral form plus a small horizontal crust plate. Geometry size and crust size are configurable; a small randomized vertical separation is applied to the crust.
- Checks the six neighboring directions but never renders DOWN. Each remaining direction is selected probabilistically by `Chance` (0–64), then only emitted if the neighbor is not opaque.
- Per-position random values choose model variation and texture variation. Texture sets are separate for coral and crust.
- Emits custom geometry while preserving the base block in the primary pass.

Settings:

| Setting | Default |
|---|---:|
| Enabled | true |
| Horizontal Offset | 0.2 |
| Vertical Offset | 0.1 |
| Size | 0.7 |
| Population | 48 |
| Crust Size | 1.4 |
| Chance | 32 / 64 |
| Shallow Water | false |
| Biomes | river, ocean, beach |

Implementation notes:
- Avoid allocating a mutable block position and six-face boolean array per block; use build-local scratch or direct neighbor queries.
- Keep face eligibility and deterministic variation separate from geometry generation.
- Validate the chance semantics carefully: it is evaluated per eligible face, not as a single whole-feature chance.
- Preserve the shallow-water toggle and biome allowlist.

## Algae

Legacy source: `RenderAlgae`.

- Enabled by default; cutout-only feature on configured dirt-class blocks.
- Requires configured biome (default river/ocean), water at both Y+1 and Y+2, and population threshold.
- Population 64 means full density; lower values use position-based simplex noise.
- Geometry is the same crossed grass-top model family, using configured height min/max and horizontal offset.
- Uses position-derived model/texture variants and the legacy wind wrapper.

Settings:

| Setting | Default |
|---|---:|
| Enabled | true |
| Horizontal Offset | 0.1 |
| Size | 1.0 |
| Height Min / Max | 0.5 / 1.0 |
| Population | 48 |
| Shader Wind | true |
| Biomes | river, ocean |

Implementation notes:
- Evaluate water depth and biome once in mesh build; no dynamic render-time check needed.
- Keep wind optional and separate from the static algae mesh.
- Legacy `Size` is present in config; verify its exact effect in the model/generator path before treating it as an active scale factor.

## Lilypad

Legacy source: `RenderLilypad`.

- Enabled by default; matches configured lilypad block classes and adds geometry during cutout rendering.
- Adds crossed-plane roots extending downward from the pad, with position-derived horizontal perturbation and texture variation.
- Adds a small crossed-plane flower with configured probability (0–64 threshold).
- Uses separate root and flower texture sets.
- Wind is applied through the legacy shader wrapper.

Settings:

| Setting | Default |
|---|---:|
| Enabled | true |
| Horizontal Offset | 0.1 |
| Shader Wind | true |
| Flower Chance | 16 / 64 |

Implementation notes:
- Keep the vanilla pad's base model and add roots/flower only once.
- Root geometry extends below the block; verify culling/mesh bounds and adjacent-block visibility in the modern renderer.
- Flower selection must be deterministic at a fixed block position.
- Wind should affect only the dynamic vertices/vertex animation path, not force chunk rebuilds every tick.

## Netherrack surface growth

Legacy source: `RenderNetherrack`.

- Enabled by default; cutout-only, configured netherrack-class match and population noise.
- Requires the block below not to be opaque.
- Adds crossed planes hanging downward from the block, with randomized height, horizontal offset and texture variant.
- Population 64 bypasses noise filtering.
- Uses DOWN-facing shading.

Settings:

| Setting | Default |
|---|---:|
| Enabled | true |
| Horizontal Offset | 0.2 |
| Size | 1.0 (configured; handler path needs confirmation) |
| Height Min / Max | 0.6 / 0.8 |
| Population | 64 |

Implementation notes:
- Respect the non-opaque-below condition; do not emit growth through a solid floor.
- Keep position-stable model variants and downward orientation.
- Confirm whether `Size` is consumed by the legacy model path before preserving it as a live setting.

## Packed-ice surface growth

Legacy source: `RenderPackedIce`.

- Same general downward crossed-plane growth behavior as netherrack.
- Matches configured packed-ice classes, requires non-opaque block below, and uses population noise.
- Defaults are sparser than netherrack.
- Geometry height range and horizontal offset differ; there is no separate size field in the shown packed-ice model path.

Settings:

| Setting | Default |
|---|---:|
| Enabled | true |
| Horizontal Offset | 0.1 |
| Height Min / Max | 1.0 / 1.5 |
| Population | 16 |

## Shared implementation guidance

- These are static features: generate them in the chunk mesh/build phase, not as per-frame block render callbacks.
- Reuse immutable mesh templates and deterministic position hashing; avoid per-block model/image/array allocations.
- Use modern block IDs/tags or user-configurable match rules in place of old class-name matching, while preserving explicit modded-block support.
- Resolve biome and texture metadata during reload where possible; chunk rebuild should use a stable registry snapshot.
- Test boundary behavior, opaque/non-opaque neighbors, water depth, biome exclusions, population 0/intermediate/64, config reload and chunk rebuild stability.
- Verify vanilla and Sodium render paths, including mesh bounds and face culling. Sodium remains optional.
