package vao211.spellenginestatview.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class InventoryOnlyKeyMapping extends KeyMapping {
	public InventoryOnlyKeyMapping(String name, InputConstants.Type type, int keyCode, String category) {
		super(name, type, keyCode, category);
	}

	@Override
	public boolean same(KeyMapping other) {
		if (other instanceof InventoryOnlyKeyMapping) {
			return super.same(other);
		}
		return false;
	}
}
