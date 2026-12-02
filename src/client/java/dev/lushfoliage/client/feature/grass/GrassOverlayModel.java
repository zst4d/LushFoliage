package dev.lushfoliage.client.feature.grass;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;

/**
 * Adds a baked grass-block top overlay using Minecraft's grass-block top sprite.
 * Geometry is emitted during chunk model building, not every frame.
 */
final class GrassOverlayModel extends WrapperBlockStateModel {
    private static final float TOP_OFFSET = 0.001F;

    private final Material.Baked topMaterial;

    GrassOverlayModel(BlockStateModel wrapped, Material.Baked topMaterial) {
        super(wrapped);
        this.topMaterial = topMaterial;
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

        if (cullTest.test(Direction.UP)) {
            return;
        }

        emitter.square(Direction.UP, 0.0F, 0.0F, 1.0F, 1.0F, TOP_OFFSET)
            .cullFace(Direction.UP)
            .chunkLayer(ChunkSectionLayer.SOLID)
            .tintIndex(0)
            .ambientOcclusion(TriState.TRUE)
            .materialBake(topMaterial, MutableQuadView.BAKE_LOCK_UV);
        emitter.emit();
    }

    @Override
    public @Nullable Object createGeometryKey(
        BlockAndTintGetter level,
        BlockPos pos,
        BlockState state,
        RandomSource random
    ) {
        return wrapped.createGeometryKey(level, pos, state, random);
    }

    static void register() {
        ModelLoadingPlugin.register(pluginContext ->
            pluginContext.modifyBlockModelAfterBake().register(
                ModelModifier.WRAP_PHASE,
                (model, context) -> {
                    if (!context.state().is(Blocks.GRASS_BLOCK)) {
                        return model;
                    }

                    Material.Baked material = context.baker().materials().get(
                        new Material(Identifier.withDefaultNamespace("block/grass_block_top")),
                        () -> "lushfoliage:grass_block_top_overlay"
                    );

                    return new GrassOverlayModel(model, material);
                }
            )
        );
    }
}
