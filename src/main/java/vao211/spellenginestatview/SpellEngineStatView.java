package vao211.spellenginestatview;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vao211.spellenginestatview.compat.AttributeSyncHelper;

public class SpellEngineStatView implements ModInitializer {
	public static final String MOD_ID = "spellenginestatview";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		AttributeSyncHelper.enableSync();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> AttributeSyncHelper.enableSync());
		LOGGER.info("SpellEngineStatView initialized.");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
