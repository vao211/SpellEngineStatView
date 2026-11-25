package vao211.spellenginestatview.dev;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import vao211.spellenginestatview.SpellEngineStatView;

public final class DevNetworking {
	public static final byte ACTION_SET = 0;
	public static final byte ACTION_DELTA = 1;
	public static final byte ACTION_RESET_ONE = 2;
	public static final byte ACTION_RESET_ALL = 3;

	public static final ResourceLocation ALL_ATTRIBUTES_ID = SpellEngineStatView.id("all");

	private DevNetworking() {
	}

	public record ToggleDevModePayload(boolean enable) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<ToggleDevModePayload> TYPE =
				new CustomPacketPayload.Type<>(SpellEngineStatView.id("dev_toggle"));

		public static final StreamCodec<RegistryFriendlyByteBuf, ToggleDevModePayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, ToggleDevModePayload::enable,
				ToggleDevModePayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record DevModeStatePayload(boolean enabled) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<DevModeStatePayload> TYPE =
				new CustomPacketPayload.Type<>(SpellEngineStatView.id("dev_state"));

		public static final StreamCodec<RegistryFriendlyByteBuf, DevModeStatePayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, DevModeStatePayload::enabled,
				DevModeStatePayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record EditStatPayload(ResourceLocation attributeId, byte action, double value) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<EditStatPayload> TYPE =
				new CustomPacketPayload.Type<>(SpellEngineStatView.id("dev_edit_stat"));

		public static final StreamCodec<RegistryFriendlyByteBuf, EditStatPayload> CODEC = StreamCodec.composite(
				ResourceLocation.STREAM_CODEC, EditStatPayload::attributeId,
				ByteBufCodecs.BYTE, EditStatPayload::action,
				ByteBufCodecs.DOUBLE, EditStatPayload::value,
				EditStatPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void registerCommon() {
		PayloadTypeRegistry.playC2S().register(ToggleDevModePayload.TYPE, ToggleDevModePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(EditStatPayload.TYPE, EditStatPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DevModeStatePayload.TYPE, DevModeStatePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ToggleDevModePayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				boolean active = DevStatManager.setDevMode(context.player(), payload.enable());
				ServerPlayNetworking.send(context.player(), new DevModeStatePayload(active));
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(EditStatPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				if (!DevStatManager.canUseDevMode(context.player())) {
					ServerPlayNetworking.send(context.player(), new DevModeStatePayload(false));
					return;
				}
				switch (payload.action()) {
					case ACTION_SET -> DevStatManager.applyAttributeSet(context.player(), payload.attributeId(), payload.value());
					case ACTION_DELTA -> DevStatManager.applyAttributeDelta(context.player(), payload.attributeId(), payload.value());
					case ACTION_RESET_ONE -> DevStatManager.resetAttribute(context.player(), payload.attributeId());
					case ACTION_RESET_ALL -> DevStatManager.resetAllAttributes(context.player());
					default -> {
					}
				}
			});
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				DevStatManager.onPlayerDisconnect(handler.getPlayer())
		);
	}
}
