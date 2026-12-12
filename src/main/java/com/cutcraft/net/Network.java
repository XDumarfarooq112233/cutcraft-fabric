package com.cutcraft.net;

import com.cutcraft.CutCraft;
import com.cutcraft.ModContent;
import com.cutcraft.logic.Carry;
import com.cutcraft.logic.RazorWaves;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class Network {
    /** Client to server: "left mouse was pressed". Carries no data, so nothing can be spoofed. */
    public record PrimaryPayload() implements CustomPacketPayload {
        public static final PrimaryPayload INSTANCE = new PrimaryPayload();
        public static final Type<PrimaryPayload> TYPE = new Type<>(CutCraft.id("primary"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PrimaryPayload> CODEC =
                StreamCodec.unit(INSTANCE);

        @Override
        public Type<PrimaryPayload> type() { return TYPE; }
    }

    /** Server to client: a time field changed (rate 1.0 removes it). */
    public record FieldPayload(UUID owner, ResourceKey<Level> dimension,
                               double x, double y, double z, float rate) implements CustomPacketPayload {
        public static final Type<FieldPayload> TYPE = new Type<>(CutCraft.id("time_field"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FieldPayload> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, FieldPayload::owner,
                ResourceKey.streamCodec(Registries.DIMENSION), FieldPayload::dimension,
                ByteBufCodecs.DOUBLE, FieldPayload::x,
                ByteBufCodecs.DOUBLE, FieldPayload::y,
                ByteBufCodecs.DOUBLE, FieldPayload::z,
                ByteBufCodecs.FLOAT, FieldPayload::rate,
                FieldPayload::new);

        @Override
        public Type<FieldPayload> type() { return TYPE; }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(PrimaryPayload.TYPE, PrimaryPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FieldPayload.TYPE, FieldPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PrimaryPayload.TYPE, (payload, context) -> {
            Player player = context.player();
            if (player.isSpectator() || !player.isAlive()) return;
            if (Carry.isCarrying(player)) Carry.release(player, true);
            else if (player.getMainHandItem().is(ModContent.RAZOR)) {
                RazorWaves.launch(player, InteractionHand.MAIN_HAND);
            }
        });
    }
}
