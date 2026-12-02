package dev.lushfoliage.client.feature.grass;

/**
 * Registers the first real grass overlay through Fabric's baked-model API.
 */
public final class GrassModelLoadingPlugin {
    private GrassModelLoadingPlugin() {
    }

    public static void register() {
        GrassOverlayModel.register();
    }
}
