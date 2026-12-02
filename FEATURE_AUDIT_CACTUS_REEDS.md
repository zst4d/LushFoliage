# LushFoliage Feature Parity Audit — Cactus and Reeds

Branch: `fabric-26.3`
Status: main feature handlers and settings inspected. This records legacy behavior to guide a clean modern implementation.

## Cactus

Legacy source: `RenderCactus`, `CactusRegistry`, `ForgeConfigHandler.Cactus`.

### Observed behavior
- Enabled by default and matched through the cactus model/texture registry.
- Primary pass emits a custom stem: top and bottom surfaces plus crossed vertical side geometry, using matched cactus textures.
- Cutout pass adds a decorative crossed cactus body/flower-like cross and one crossed arm.
- Arm orientation is selected from four cardinal rotations.
- Randomized cross/arm model variants and arm texture selection are derived from block-position random values.
- The arm model uses configured size and horizontal offset; the cross uses configured size variation to perturb geometry.
- The handler emits its custom geometry while preserving the primary/base rendering decision. A modern implementation must carefully avoid double-rendering the vanilla cactus base or losing side texture seams.

### Settings to preserve

| Setting | Default | Meaning |
|---|---:|---|
| Enabled | true | Feature toggle |
| Horizontal Offset | 0.1 | Arm plane displacement |
| Size | 0.8 | Arm scale |
| Size Variation | 0.1 | Cross geometry variation |

### Migration notes
- Keep block/model texture matching data-driven and reload-resolved.
- Use deterministic positional random so chunk rebuilds do not change cactus appearance.
- Validate the base model and custom overlay together; old layer assumptions may not map to modern chunk layers.
- Cache the fixed geometry and vary only stable transform/variant data.

## Reeds

Legacy source: `RenderReeds`, `ReedsGenerator`, `ForgeConfigHandler.Reed`.

### Observed behavior
- Enabled by default; only considered in cutout rendering.
- Matches configured dirt-class blocks, requires a valid configured biome, water immediately above the block, and air two blocks above.
- Uses simplex-noise population threshold; population 64 bypasses filtering.
- Generates two crossed-plane segments: a lower segment around the waterline and an upper segment extending to randomized configured height.
- Randomized model selection and horizontal disk offset provide stable variation.
- Texture variants come from generated reed textures; wind is a legacy shader wrapper option.
- The biome list defaults from the legacy temperature/rain predicate; exact resulting biome IDs depend on the old config refresh/runtime.

### Settings to preserve

| Setting | Default | Meaning |
|---|---:|---|
| Enabled | true | Feature toggle |
| Horizontal Offset | 0.2 | Plane displacement |
| Height Min | 1.7 | Lower bound |
| Height Max | 2.2 | Upper bound |
| Population | 32 | Noise-based density, 64 = full |
| Shader Wind | true | Optional wind effect |
| Biomes | Legacy temp/rain-derived list | Explicit biome allowlist |

### Migration notes
- Evaluate eligibility once during chunk mesh generation; avoid per-frame checks.
- Rebuild affected chunk meshes when biome/config/resource data changes as appropriate.
- Keep waterline and split-texture UV mapping consistent; the two mesh segments intentionally share one generated reed texture.
- Wind must remain optional and must not require Sodium.

## Validation checklist
- Cactus with all four arm orientations, size/offset extremes, custom texture mapping and no overlay toggle.
- Verify cactus geometry does not z-fight or duplicate base faces under vanilla and Sodium.
- Reeds at water edge, wrong biome, no water, blocked upper space, population 0/32/64.
- Confirm reed appearance stable after chunk rebuild and across client reload.
- Check resource reload and missing texture fallback for both features.
