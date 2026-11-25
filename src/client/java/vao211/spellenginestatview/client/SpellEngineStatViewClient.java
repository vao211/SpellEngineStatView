package vao211.spellenginestatview.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import vao211.spellenginestatview.client.gui.StatPanelController;
import vao211.spellenginestatview.client.input.ModKeyBindings;
import vao211.spellenginestatview.dev.DevNetworking;

public class SpellEngineStatViewClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeyBindings.register();

		ClientPlayNetworking.registerGlobalReceiver(DevNetworking.DevModeStatePayload.TYPE, (payload, context) ->
				context.client().execute(() -> StatPanelController.setDevModeFromServer(payload.enabled()))
		);

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
				client.execute(() -> StatPanelController.setDevModeFromServer(false))
		);

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!StatPanelController.isSupportedInventoryScreen(screen)) {
				return;
			}
			StatPanelController.onScreenInit(screen);
			ScreenEvents.remove(screen).register(StatPanelController::onScreenRemove);
			ScreenEvents.afterRender(screen).register(StatPanelController::onAfterRender);
			ScreenKeyboardEvents.allowKeyPress(screen).register(StatPanelController::onAllowKeyPress);
			ScreenKeyboardEvents.afterKeyRelease(screen).register(StatPanelController::onAfterKeyRelease);
			ScreenMouseEvents.allowMouseClick(screen).register(StatPanelController::onAllowMouseClick);
			ScreenMouseEvents.afterMouseRelease(screen).register(StatPanelController::onAfterMouseRelease);
			ScreenMouseEvents.allowMouseScroll(screen).register(StatPanelController::onAllowMouseScroll);
		});
	}
}
