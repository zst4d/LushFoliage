# LushFoliage Feature Parity Audit — Grass and Leaves

Branch: `fabric-26.3`
Scope: source-level behavioral audit of legacy grass and leaf rendering.
Status: inspected the main render handlers, registries, and relevant texture generators. This is a parity/implementation specification, not a claim that modern Fabric rendering has been implemented or tested.

## Ground rules

- Treat legacy behavior as the reference for visible features and configuration semantics, not as a renderer architecture to port.
- Preserve the user's ability to disable features and tune placement/appearance.
- Keep static feature geometry in chunk mesh generation where the target renderer/API supports it.
- Do not copy legacy `BufferBuilder`, thread-local renderer, Forge render-layer adjustment, OptiFine shader wrappers, or old texture atlas registration code.
- The old implementation's randomization and exact shading may depend on 1.12.2 renderer details. Match visual intent first, then document intentional differences.

## Grass

### Connected grass — observed behavior

Legacy source: `RenderGrass`, `GrassRegistry`, `ConnectedGrassGenerator`, `ForgeConfigHandler.ConnectedGrass`.

- Enabled by default; only considered during the primary block render pass.
- Matches registered grass blocks through class/model-texture mapping, rather than only vanilla grass block IDs.
- Checks the block below against configured dirt/grass class matchers before applying the connected top/side overlay.
- If the block above is snow, rendering is conditional on the connected-grass snow setting.
- Builds a cube-like overlay from exposed faces; opaque neighbors suppress faces. The bottom face is suppressed.
- Top and side textures are derived from the matched grass top texture. The legacy registry generates short/long side overlay resources during texture stitch.
- Uses block tint unless texture-color analysis produces an override. Snow uses snow texture and redoes diffuse shading rather than grass tint.
- Uses position-derived semi-random UV rotation for stable visual variation.

### Connected grass — settings to preserve

| Setting | Legacy default | Notes |
|---|---:|---|
| Enabled | true | Main feature toggle |
| Snow Enabled | true | Allows overlay under snow |
| Longer Sides | true | Exposed setting; verify exact generator/model effect during generator audit |

### Short / decorative grass — observed behavior

Legacy source: `RenderGrass`, `GrassRegistry`, `ShortGrassGenerator`.

- Runs in the cutout pass and requires a registered grass block.
- Requires air above the grass block, unless snow rules apply.
- When snow is above, the feature must be enabled for snow and does not render on crafted snow.
- Population is a threshold against position-based simplex noise. The setting ranges up to 64; at 64 the early-out is bypassed, lower values reduce density.
- Chooses snowed, normal-short, or normal-long texture sets according to snow and the longer-grass option.
- Geometry uses 64 cached model variants, randomized height within configured min/max, and a position-derived horizontal disk offset.
- Tint uses the block color unless a grass texture-derived override was resolved; snowed grass is grey/white-washed.
- Generated texture mode uses the source tall-grass texture shifted down by 3/8 of its frame height; snow generation blends toward white.
- Wind is delegated to the legacy shader/OptiFine wrapper. Modern implementation must not depend on that wrapper.

### Short grass — settings to preserve

| Setting | Legacy default | Notes |
|---|---:|---|
| Enabled | true | Feature toggle |
| Horizontal Offset | 0.2 | Placement spread |
| Size | 1.0 | Verify model scaling path; preserve as a user option |
| Height Min | 0.6 | Geometry height range |
| Height Max | 0.8 | Geometry height range |
| Grass Population | 64 | 64 means full population; lower values filter noise |
| Shader Wind | true | Migrate only if supported by modern renderer path |
| Use Generated | false | Select generated source texture |
| Mycelium Enabled | true | Related setting; mycelium handler needs separate audit |
| Mycelium Population | 64 | Related setting; mycelium handler needs separate audit |
| Snow Enabled | true | Snow condition |
| Saturation Threshold | 0.1 | Determines texture-color override vs block tint |
| Longer Grass | true | Chooses long texture variant |

### Grass implementation notes

1. Resolve model/texture matching and tint metadata at resource reload, not per rendered block.
2. Cache connected-grass face visibility from the mesh-build neighborhood; avoid repeated mutable-position allocation.
3. Use deterministic block-position hashing for variants, with seed inputs stable across chunk rebuilds.
4. Preserve cutout/transparency and snow behavior. Do not reproduce the old global render-layer manipulation without proving the modern API needs it.
5. Generated textures must be created/cached during resource reload and invalidated on reload.
6. Keep connected overlay and decorative grass independently toggleable and independently benchmarkable.

## Leaves

### Leaf geometry and placement — observed behavior

Legacy source: `RenderLeaves`, `LeafRegistry`, `LeafGenerator`.

- Enabled by default and only added during the cutout pass for registered leaf models/textures.
- Base block rendering is preserved in the primary pass.
- The custom geometry is a vertical crossed-plane leaf model; its source rectangle is scaled by the configured leaf size (default 1.4).
- Normal mode emits one cross. Dense mode emits three rotations: identity plus rotations around two axes (not an arbitrary random count).
- A stable per-position random pair selects horizontal/vertical perturbation and UV rotation.
- Horizontal offset default is 0.2; vertical offset default is 0.1.
- Leaf tint comes from the block color.
- If snow is above and snow overlays are enabled, a snowed leaf texture overlay is emitted.
- With hide-internal enabled (default), the handler checks all six adjacent blocks. It suppresses custom leaves only when every neighbor is a full cube or leaves. This is a conservative full-occlusion test, not per-face occlusion.

### Leaves — settings to preserve

| Setting | Legacy default | Notes |
|---|---:|---|
| Enabled | true | Feature toggle |
| Horizontal Offset | 0.2 | Placement perturbation |
| Vertical Offset | 0.1 | Placement perturbation |
| Size | 1.4 | Legacy range 0.75–2.5 |
| Shader Wind | true | Modern optional wind path; do not assume shader support |
| Dense | false | Three crossed-plane orientations when enabled |
| Snow Enabled | true | Snow overlay |
| Hide Internal | true | Skip foliage inside fully surrounded leaf/full-cube blocks |

### Leaf texture generation — observed behavior

- Leaf texture registry matches model textures and resolves a leaf type from the leaf-particle texture mapping; unknown types fall back to `default`.
- Generated leaf texture doubles the source frame width and height, repeating each source frame into a 2×2 tile.
- For color textures, an optional type-specific mask is applied to alpha; if unavailable, the default mask is tried.
- A hand-drawn texture override is checked before the generated texture path and is returned directly when available.
- Generated texture average color is retained for leaf metadata/particle use.
- Texture/mask processing is reload-time work and must never occur during chunk mesh building.

### Leaf implementation notes

1. Decide whether custom leaves are a replacement overlay on top of vanilla leaves or an alternate model path; preserve the legacy base-render behavior until parity tests establish otherwise.
2. Keep leaf model geometry immutable and cache orientation variants; avoid per-leaf allocations.
3. Use block tinting through the target renderer's standard color path.
4. Implement internal-face suppression only if it reduces actual generated geometry; ensure neighbor checks respect chunk boundaries and missing-neighbor rebuilds.
5. Snow overlay should be separately emitted and not force extra per-frame work.
6. Preserve texture type/mask mappings, hand-drawn overrides and reload invalidation; audit asset licensing before copying assets into the modern resource tree.
7. Wind is a renderer-dependent enhancement. Core leaves must render correctly with wind disabled and without Sodium.

## Cross-feature parity tests

- Grass on registered vanilla and custom blocks; custom texture/model mappings; missing texture fallback.
- Connected grass against opaque, transparent, non-opaque, dirt/grass and air neighbors; top snow and snow-block cases.
- Short grass density at 0, intermediate values and 64; verify same world position stays stable after chunk rebuild.
- Short grass normal/long/generated/snow texture variants; tint and saturation threshold behavior.
- Leaves in normal/dense modes, all configured size/offset extremes, tint variants, snow overlay on/off.
- Leaf internal-face hiding for surrounded foliage, one exposed neighbor, transparent neighbor and chunk boundary.
- Resource reload while in-world; confirm generated textures and mapping snapshots refresh without stale sprite references.
- Vanilla renderer and Sodium, with Sodium absent and present; verify identical feature eligibility and no hard dependency.

## Remaining audit work

- Inspect exact connected-grass and short-grass generator/resource parameter behavior.
- Inspect the model renderer's AO/vertex color path and compare it to target 26.3 vertex formats.
- Audit mycelium separately; the legacy short-grass config contains mycelium options but does not establish full mycelium behavior.
- Audit cactus, reeds, coral/algae, lily pads, surface growth, particles and wind after this feature group.
- Confirm licensing/provenance of all copied textures, masks, mappings and language assets.
