# Minecraft 26.3 Renderer API Integration Notes

Target: Fabric 26.3, Fabric API 0.167.0+26.3 (baseline dependency)
Status: API surface inspected in the Fabric API `26.3` source branch. Signatures must still be validated by compiling the project.

## Relevant API modules

- `fabric-model-loading-api-v1`
- `fabric-renderer-api-v1`

These modules are included through the Fabric API aggregate dependency in the current scaffold.

## Model-loading integration

`ModelLoadingPlugin.register(plugin)` provides a model-loading context on each resource/model reload.

Useful callbacks:
- `modifyModelOnLoad()`
- `modifyBlockModelOnLoad()`
- `modifyBlockModelBeforeBake()`
- `modifyBlockModelAfterBake()`

The callbacks can wrap or replace models. They run for many model loads/bakes and may be invoked concurrently, so matching must be cheap, thread-safe and immutable. Do not run texture generation, image processing or expensive registry scans inside a callback.

The model-loading API also provides `BlockStateResolver` for replacing blockstate JSON resolution and `CustomUnbakedBlockStateModel` for custom serialized model types. For a first foliage feature, prefer a narrow wrapper around an existing block model over replacing every block's state resolver.

## Geometry emission

The 26.3 renderer API extends `BlockStateModel` with `FabricBlockStateModel.emitQuads`:

```java
emitQuads(
    QuadEmitter emitter,
    BlockAndTintGetter level,
    BlockPos pos,
    BlockState state,
    RandomSource random,
    Predicate<Direction> cullTest
)
```

The method can access level/position/state and emit extra geometry through the provided `QuadEmitter`. The same model API can be invoked outside chunk building, so handle empty/limited level context and do not assume every call is a world chunk rebuild.

For static geometry:
- Reuse/pre-bake mesh data where possible.
- Keep placement decisions deterministic for the same state and position.
- Use the supplied cull predicate / quad cull face instead of expensive late culling.
- Implement `createGeometryKey` when output depends on context and a stable cache key is available.
- Do not retain the emitter or its mutable quad; these are commonly reused/thread-local.

The emitter supports vertex positions, ARGB colors, UVs, normals, lightmaps, cull/nominal faces, chunk layer, AO/shade mode and transforms. Its `emit()` appends the quad to a static mesh when used in mesh building; transforms must be paired with `popTransform()`.

## Vanilla and Sodium path

Fabric's renderer API is designed for renderer implementations. Sodium 0.9.3 has a Minecraft 26.3 Fabric release and supports the Fabric renderer API path; do not add Indium as a dependency for this target.

Compatibility target:
- The same feature/model implementation should work with vanilla and Sodium.
- Do not implement a Sodium-specific model path until the vanilla API path is working.
- Do not inject into Sodium internals unless a reproduced incompatibility requires a narrowly scoped, version-guarded adapter.

## First vertical slice

1. Build and launch the empty Fabric client baseline.
2. Register a model-loading plugin.
3. Wrap one known grass block model only.
4. Emit one simple, non-random test quad with correct material/layer/tint/lighting.
5. Verify chunk rebuild, block update, resource reload, and model culling.
6. Run the same test with Sodium installed and compare screenshots/mesh behavior.
7. Replace the test quad with grass overlay geometry only after the API contract is proven.

## Source references

- Fabric API model loading plugin: `fabric-model-loading-api-v1/.../ModelLoadingPlugin.java`
- Model modifiers: `fabric-model-loading-api-v1/.../ModelModifier.java`
- Model wrapper: `fabric-model-loading-api-v1/.../wrapper/WrapperBlockStateModel.java`
- Geometry API: `fabric-renderer-api-v1/.../model/FabricBlockStateModel.java`, `mesh/QuadEmitter.java`
- Fabric API 26.3 branch: https://github.com/FabricMC/fabric-api/tree/26.3
- Sodium 26.3 release: https://modrinth.com/mod/sodium/version/mc26.3-0.9.3-fabric
