package vao211.spellenginestatview.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vao211.spellenginestatview.client.input.InventoryOnlyKeyMapping;

import java.util.Map;

@Mixin(KeyMapping.class)
public abstract class KeyMappingGuiScopeMixin {
	@WrapOperation(
			method = {"<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V", "resetMapping"},
			at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
	)
	private static Object spellEngineStatView$skipGlobalKeyMapForInventoryKey(
			Map<Object, Object> map, Object key, Object value, Operation<Object> original
	) {
		if (key instanceof InputConstants.Key && value instanceof InventoryOnlyKeyMapping) {
			return null;
		}
		return original.call(map, key, value);
	}
}
