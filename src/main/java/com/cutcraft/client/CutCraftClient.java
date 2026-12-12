package com.cutcraft.client;

import com.cutcraft.ModContent;
import com.cutcraft.logic.TimeFields;
import com.cutcraft.net.Network;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class CutCraftClient implements ClientModInitializer {
    private boolean wasDown;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Network.FieldPayload.TYPE,
                (payload, context) -> TimeFields.receive(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TimeFields.clearClient());
        // Vanilla swallows attack clicks while an item is in use, so poll the key state instead.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean down = mc.options.keyAttack.isDown();
            if (down && !wasDown && mc.player != null
                    && (mc.player.getMainHandItem().is(ModContent.RAZOR)
                    || mc.player.getUseItem().is(ModContent.SELECTION))) {
                ClientPlayNetworking.send(Network.PrimaryPayload.INSTANCE);
            }
            wasDown = down;
        });
    }
}
