# LushFoliage Legacy Mixin and Patch Audit

Branch: `fabric-26.3`
Status: inspected the central chunk render, model-loader, texture mipmap, world particle-spawn and pooled-position mixins. This is a migration classification, not an implementation.

## 1. Chunk render interception

### `RenderChunkMixin`
- Wraps the vanilla block dispatcher call inside legacy `RenderChunk.rebuildChunk`.
- Delegates to `RenderingHandler.wrapRenderBlock`, passing block state, position, world access, builder supplier and current render layer.
- If the handler returns null, calls the original block render; otherwise returns the handler's custom result.
- This is the central old feature dispatch point and tightly couples feature handlers to 1.12.2 chunk internals.

**Modern replacement:** use the target version's supported block model/mesh extension or renderer API for feature geometry. If an injection is unavoidable, use a narrowly scoped Mixin around a stable mesh-build call and isolate it from feature logic. Sodium compatibility must be validated independently; do not assume a vanilla chunk rebuild injection also works with Sodium.

### `RenderChunkNonOptifineMixin`
- Redirects `Block.canRenderInLayer` to `RenderingHandler.canRenderBlockInLayer`.
- Exists to accommodate legacy custom render layers / feature geometry.

**Modern replacement:** remove unless the modern implementation can demonstrate a specific layer-registration need. Prefer standard cutout/translucent render layers and model data. Do not retain a global layer redirect as a compatibility shortcut.

## 2. Model loading and texture resources

### `ModelLoaderMixin`
- Injects after model registry setup, walks all Forge blocks and state mappers, builds state-to-model mappings, and posts a custom event so feature registries can inspect baked/model resources.
- The old event is Forge-specific and performs a broad model registry walk.

**Modern replacement:** use Fabric resource/model loading callbacks and renderer model hooks available in the exact target version. Build immutable feature lookup snapshots during resource reload. Avoid scanning every block state during each chunk build.

**Audit note:** the fallback check `if (!(mapper instanceof IStateMapper))` is redundant because the local variable is already typed as `IStateMapper`; verify intended null/fallback behavior when reimplementing.

### `TextureUtilMixin`
- Redirects vanilla mipmap color blending to the mod's `MipmapUtil.average`.
- This is a global texture-generation behavior change, not limited to LushFoliage assets.

**Modern replacement:** first test standard texture mipmap generation and modern alpha-aware foliage mipmaps. If a correction is still needed, scope it to LushFoliage-generated textures or use a supported texture processing pipeline. Avoid global vanilla mipmap modification unless a reproducible artifact and regression test justify it.

## 3. World particle spawn hook

### `WorldClientMixin`
- Injects after a vanilla random display tick in the legacy barrier-particle path.
- When the global mod toggle is enabled, probabilistically spawns rising soul particles from soul sand and falling leaves from registered leaf blocks.
- Checks air at the spawn location before creating the particle.
- Uses `Math.random()` for chance, separate from the world's random source.
- Leaf particle mode selects classic or modernized motion from config.

**Modern replacement:** use the modern client particle/block random-display-tick hook or Fabric particle API at the correct block event. Keep the spawn condition and visual particle provider separate. Use the world/client random source where appropriate for reproducibility, and avoid injecting into an unrelated barrier-particle method.

## 4. Pooled mutable block position patch

### `PooledMutableBlockPosMixin`
- Uses `@Overwrite` to replace vanilla synchronized pooled-position retain/release with a thread-local deque.
- Pool is capped at 100 objects per thread.
- This is a broad global Minecraft optimization unrelated to foliage feature behavior, and it changes core object lifetime/thread behavior.

**Modern replacement:** remove from LushFoliage. Do not carry a global `@Overwrite` into the rewrite. If the target version has a demonstrated contention issue, benchmark it separately and prefer an upstream fix or a narrowly scoped optimization with stress tests.

## Classification summary

| Legacy patch | Classification |
|---|---|
| RenderChunk block render wrapper | Replace with supported renderer mesh hook; narrow Mixin only if needed |
| Render-layer redirect | Likely obsolete; remove unless modern layer issue is proven |
| ModelLoader / Forge event | Replace with resource/model reload integration |
| Global mipmap redirect | Remove or scope to mod-generated textures |
| WorldClient particle spawn injection | Replace with correct modern particle/block tick hook |
| Pooled block position overwrite | Remove; unrelated broad optimization |
| OptiFine / Forestry / Nothirium / Celeritas / VintageFix mixins | Optional compatibility or obsolete; audit each separately |

## Migration acceptance criteria

- No legacy Forge event bus, model loader, render layer redirect or old chunk renderer dependency remains in core.
- Core feature registration and static geometry work with vanilla renderer and without Sodium.
- Any remaining Mixin has a documented target, reason, expected invocation frequency and fallback.
- No global `@Overwrite` is carried forward without an isolated benchmark, correctness stress test and explicit justification.
- Resource reload, chunk rebuild/unload and world transitions do not retain stale model/texture/world references.
