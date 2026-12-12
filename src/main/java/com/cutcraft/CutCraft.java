package com.cutcraft;

import com.cutcraft.logic.GameEvents;
import com.cutcraft.net.Network;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public final class CutCraft implements ModInitializer {
    public static final String ID = "cutcraft";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        ModContent.register();
        Network.register();
        GameEvents.register();
    }
}
