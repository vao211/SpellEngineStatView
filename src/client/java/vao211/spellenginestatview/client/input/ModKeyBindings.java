package vao211.spellenginestatview.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class ModKeyBindings {
	public static final String CATEGORY = "key.categories.spellenginestatview";
	public static KeyMapping TOGGLE_STAT_PANEL;

	private ModKeyBindings() {
	}

	public static void register() {
		TOGGLE_STAT_PANEL = KeyBindingHelper.registerKeyBinding(new InventoryOnlyKeyMapping(
				"key.spellenginestatview.toggle_panel",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_LEFT_CONTROL,
				CATEGORY
		));
	}

	public static boolean isModifierKeyBound() {
		if (TOGGLE_STAT_PANEL == null || TOGGLE_STAT_PANEL.isUnbound()) {
			return false;
		}
		InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(TOGGLE_STAT_PANEL);
		if (key.getType() != InputConstants.Type.KEYSYM) {
			return false;
		}
		int code = key.getValue();
		return code == GLFW.GLFW_KEY_LEFT_CONTROL
				|| code == GLFW.GLFW_KEY_RIGHT_CONTROL
				|| code == GLFW.GLFW_KEY_LEFT_SHIFT
				|| code == GLFW.GLFW_KEY_RIGHT_SHIFT
				|| code == GLFW.GLFW_KEY_LEFT_ALT
				|| code == GLFW.GLFW_KEY_RIGHT_ALT;
	}

	public static boolean isPhysicallyDown() {
		if (TOGGLE_STAT_PANEL == null || TOGGLE_STAT_PANEL.isUnbound()) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.getWindow() == null) {
			return false;
		}
		long handle = mc.getWindow().getWindow();
		InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(TOGGLE_STAT_PANEL);
		if (bound.getType() == InputConstants.Type.KEYSYM) {
			return InputConstants.isKeyDown(handle, bound.getValue());
		} else if (bound.getType() == InputConstants.Type.MOUSE) {
			return GLFW.glfwGetMouseButton(handle, bound.getValue()) == GLFW.GLFW_PRESS;
		}
		return false;
	}
}
