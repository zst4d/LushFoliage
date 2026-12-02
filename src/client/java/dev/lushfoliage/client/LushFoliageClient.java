package dev.lushfoliage.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for the modern LushFoliage rewrite.
 *
 * Feature registration will be added only after the 26.3 renderer path has
 * been verified against the resolved Fabric API and Sodium versions.
 */
public final class LushFoliageClient implements ClientModInitializer {
    public static final String MOD_ID = "lushfoliage";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("LushFoliage 26.3 client baseline initialized");
    }
}
