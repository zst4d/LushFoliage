package dev.lushfoliage.client.feature.grass;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

/**
 * Temporary renderer probe: duplicates the top face of a grass block as a
 * small cyan inset. This proves the wrapper can emit additional geometry
 * without replacing vanilla's model or introducing a texture dependency.
 *
 * Replace this probe with the real grass-overlay mesh once the runtime path
 * has been verified in vanilla and Sodium.
 */
final class GrassBlockProbeModel extends WrapperBlockStateModel {
    private static final long PROBE_RANDOM_SEED = 0x4C757368L;
    private static final int PROBE_COLOR = 0xFF45D9FF;
    private static final float PROBE_SCALE = 0.32F;
    private static final float SURFACE_OFFSET = 0.002F;

    GrassBlockProbeModel(BlockStateModel wrapped) {
        super(wrapped);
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

        emitter.pushTransform(quad -> {
            if (quad.lightFace() != Direction.UP) {
                return false;
            }

            for (int vertex = 0; vertex < 4; vertex++) {
                float x = quad.x(vertex);
                float y = quad.y(vertex) + SURFACE_OFFSET;
                float z = quad.z(vertex);

                quad.pos(
                    vertex,
                    0.5F + (x - 0.5F) * PROBE_SCALE,
                    y,
                    0.5F + (z - 0.5F) * PROBE_SCALE
                );
            }

            // The probe is diagnostic geometry, not a biome-tinted grass layer.
            quad.cullFace(null);
            quad.nominalFace(Direction.UP);
            quad.tintIndex(-1);
            quad.multiplyColor(PROBE_COLOR);
            return true;
        });

        try {
            // A separate deterministic subtask must not depend on the random
            // values consumed while emitting the wrapped vanilla model.
            random.setSeed(PROBE_RANDOM_SEED);
            wrapped.emitQuads(emitter, level, pos, state, random, cullTest);
        } finally {
            emitter.popTransform();
        }
    }

    @Override
    public @Nullable Object createGeometryKey(
        BlockAndTintGetter level,
        BlockPos pos,
        BlockState state,
        RandomSource random
    ) {
        Object wrappedKey = wrapped.createGeometryKey(level, pos, state, random);
        return wrappedKey == null ? null : new ProbeGeometryKey(wrappedKey);
    }

    private record ProbeGeometryKey(Object wrappedKey) {
    }
}
