package com.cutcraft.net;

import com.cutcraft.CutCraft;
import com.cutcraft.ModContent;
import com.cutcraft.logic.Carry;
import com.cutcraft.logic.RazorWaves;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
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

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(PrimaryPayload.TYPE, PrimaryPayload.CODEC);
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
