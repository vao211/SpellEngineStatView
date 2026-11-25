package vao211.spellenginestatview.client.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vao211.spellenginestatview.client.gui.StatPanelController;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
	private void spellEngineStatView$preventDropOnStatPanel(
			double mouseX, double mouseY, int leftPos, int topPos, int button, CallbackInfoReturnable<Boolean> cir
	) {
		if (StatPanelController.isMouseOverInteractiveUi((Screen) (Object) this, mouseX, mouseY)) {
			cir.setReturnValue(false);
		}
	}
}
