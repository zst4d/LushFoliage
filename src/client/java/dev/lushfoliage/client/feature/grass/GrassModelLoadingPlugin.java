package dev.lushfoliage.client.feature.grass;

import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;

/**
 * Hooks the baked vanilla grass-block model so the new grass rendering path
 * can be verified before real overlay geometry is introduced.
 */
public final class GrassModelLoadingPlugin {
    private GrassModelLoadingPlugin() {
    }

    public static void register() {
        ModelLoadingPlugin.register(pluginContext ->
            pluginContext.modifyBlockModelAfterBake().register(
                ModelModifier.WRAP_PHASE,
                (model, context) -> context.state().is(Blocks.GRASS_BLOCK)
                    ? new GrassBlockProbeModel(model)
                    : model
            )
        );
    }
}
