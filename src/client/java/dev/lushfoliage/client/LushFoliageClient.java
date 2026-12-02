package dev.lushfoliage.client;

import dev.lushfoliage.client.feature.grass.GrassModelLoadingPlugin;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for the modern LushFoliage rewrite.
 */
public final class LushFoliageClient implements ClientModInitializer {
    public static final String MOD_ID = "lushfoliage";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        GrassModelLoadingPlugin.register();
        LOGGER.info("LushFoliage 26.3 client initialized; grass model probe registered");
    }
}
