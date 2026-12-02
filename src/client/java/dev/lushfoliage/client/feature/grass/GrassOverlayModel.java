package dev.lushfoliage.client.feature.grass;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;

/**
 * Adds a small, biome-tinted short-grass tuft to the top of exposed grass blocks.
 *
 * <p>The texture is baked through Minecraft's material pipeline, and the quads
 * are emitted during model/chunk building. No per-frame rendering or renderer
 * implementation hooks are used.
 */
final class GrassOverlayModel extends WrapperBlockStateModel {
    private static final float HALF_WIDTH = 0.31F;
    private static final float BASE_Y = 1.001F;
    private static final float MIN_HEIGHT = 0.42F;
    private static final float HEIGHT_RANGE = 0.28F;

    private final Material.Baked grassMaterial;

    GrassOverlayModel(BlockStateModel wrapped, Material.Baked grassMaterial) {
        super(wrapped);
        this.grassMaterial = grassMaterial;
    }

    @Override
    public void emitQuads(
        QuadEmitter emitter,
        BlockAndTintGetter level,
        BlockPos pos,
        BlockState state,
        RandomSource random,
        Predicate<@Nullable Direction> cullTest
    ) {
        super.emitQuads(emitter, level, pos, state, random, cullTest);

        if (cullTest.test(Direction.UP) || !level.getBlockState(pos.above()).isAir()) {
            return;
        }

        int hash = positionHash(pos);
        float height = MIN_HEIGHT + ((hash >>> 8) & 0xFF) / 255.0F * HEIGHT_RANGE;
        float offsetX = (((hash >>> 16) & 0xFF) / 255.0F - 0.5F) * 0.12F;
        float offsetZ = (((hash >>> 24) & 0xFF) / 255.0F - 0.5F) * 0.12F;

        float left = 0.5F - HALF_WIDTH + offsetX;
        float right = 0.5F + HALF_WIDTH + offsetX;
        float near = 0.5F - HALF_WIDTH + offsetZ;
        float far = 0.5F + HALF_WIDTH + offsetZ;

        emitCrossPlane(emitter, left, near, right, far, height);
        emitCrossPlane(emitter, left, far, right, near, height);
    }

    private void emitCrossPlane(
        QuadEmitter emitter,
        float startX,
        float startZ,
        float endX,
        float endZ,
        float height
    ) {
        emitter.pos(0, startX, BASE_Y, startZ)
            .pos(1, startX, height, startZ)
            .pos(2, endX, height, endZ)
            .pos(3, endX, BASE_Y, endZ)
            .uvUnitSquare()
            .cullFace(null)
            .nominalFace(null)
            .chunkLayer(ChunkSectionLayer.CUTOUT)
            .tintIndex(0)
            .ambientOcclusion(TriState.FALSE)
            .materialBake(grassMaterial, MutableQuadView.BAKE_NORMALIZED)
            .emit();
    }

    @Override
    public @Nullable Object createGeometryKey(
        BlockAndTintGetter level,
        BlockPos pos,
        BlockState state,
        RandomSource random
    ) {
        Object wrappedKey = wrapped.createGeometryKey(level, pos, state, random);

        if (wrappedKey == null) {
            return null;
        }

        return new GrassGeometryKey(wrappedKey, positionHash(pos));
    }

    private static int positionHash(BlockPos pos) {
        long value = pos.asLong();
        value ^= value >>> 33;
        value *= 0xff51afd7ed558ccdL;
        value ^= value >>> 33;
        value *= 0xc4ceb9fe1a85ec53L;
        value ^= value >>> 33;
        return (int) (value ^ (value >>> 32));
    }

    private record GrassGeometryKey(Object wrappedKey, int positionHash) {
    }

    static void register() {
        ModelLoadingPlugin.register(pluginContext ->
            pluginContext.modifyBlockModelAfterBake().register(
                ModelModifier.WRAP_PHASE,
                (model, context) -> {
                    if (!context.state().is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
                        return model;
                    }

                    Material.Baked material = context.baker().materials().get(
                        new Material(Identifier.withDefaultNamespace("block/short_grass")),
                        () -> "lushfoliage:grass_overlay"
                    );

                    return new GrassOverlayModel(model, material);
                }
            )
        );
    }
}
