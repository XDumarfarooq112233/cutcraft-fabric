package com.cutcraft.logic;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Time stop, built on the same freeze as vanilla's /tick freeze: mobs, items, projectiles,
 * fluids, redstone, weather and the day cycle stop, while players keep moving.
 */
public final class TimeFields {
    private static final int DURATION = 600; // 30 seconds

    private static UUID owner;
    private static int endTick;

    public static boolean isStopped() {
        return owner != null;
    }

    public static int secondsLeft(Player player) {
        long left = endTick - Util.now(player);
        return (int) Math.max(0, (left + 19) / 20);
    }

    public static void stop(ServerPlayer player) {
        MinecraftServer server = ((ServerLevel) player.level()).getServer();
        owner = player.getUUID();
        endTick = server.getTickCount() + DURATION;
        server.tickRateManager().setFrozen(true);
    }

    public static void resume(MinecraftServer server) {
        if (owner == null) return;
        owner = null;
        server.tickRateManager().setFrozen(false);
    }

    /** Resumes time if the player who stopped it leaves. */
    public static void leave(ServerPlayer player) {
        if (player.getUUID().equals(owner)) resume(((ServerLevel) player.level()).getServer());
    }

    public static void tick(MinecraftServer server) {
        if (owner != null && server.getTickCount() >= endTick) resume(server);
    }
}
