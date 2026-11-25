package vao211.spellenginestatview.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vao211.spellenginestatview.client.gui.StatPanelController;

@Mixin(value = MouseHandler.class, priority = 500)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private double xpos;

	@Shadow
	private double ypos;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void spellEngineStatView$interceptScrollOverStatPanel(
			long window, double horizontal, double vertical, CallbackInfo ci
	) {
		if (this.minecraft.screen == null || window != this.minecraft.getWindow().getWindow()) {
			return;
		}
		double rawDelta = vertical != 0.0 ? vertical : horizontal;
		if (rawDelta == 0.0) {
			return;
		}
		boolean discrete = this.minecraft.options.discreteMouseScroll().get();
		double scrollAmount = (discrete ? Math.signum(rawDelta) : rawDelta)
				* this.minecraft.options.mouseWheelSensitivity().get();

		double guiMouseX = this.xpos * (double) this.minecraft.getWindow().getGuiScaledWidth()
				/ (double) this.minecraft.getWindow().getScreenWidth();
		double guiMouseY = this.ypos * (double) this.minecraft.getWindow().getGuiScaledHeight()
				/ (double) this.minecraft.getWindow().getScreenHeight();

		if (StatPanelController.onRawMouseScroll(this.minecraft.screen, guiMouseX, guiMouseY, scrollAmount)) {
			ci.cancel();
		}
	}
}
