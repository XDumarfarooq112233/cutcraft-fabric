package com.cutcraft.logic;

import com.cutcraft.net.Network.FieldPayload;
import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;

/** Time dilation zones. Server and client keep separate maps (they share a JVM in singleplayer). */
public final class TimeFields {
    public static final double RADIUS = 32.0;
    private static final int DURATION = 600; // 30 seconds

    private static final Map<UUID, FieldPayload> SERVER = new HashMap<>();
    private static final Map<UUID, Long> EXPIRY = new HashMap<>();
    private static final Map<UUID, FieldPayload> CLIENT = new HashMap<>();

    public static float rateOf(Player owner) {
        FieldPayload f = SERVER.get(owner.getUUID());
        return f == null ? 1.0F : f.rate();
    }

    public static int secondsLeft(Player owner) {
        long left = EXPIRY.getOrDefault(owner.getUUID(), 0L) - owner.level().getGameTime();
        return (int) Math.max(0, (left + 19) / 20);
    }

    public static boolean inside(Player owner) {
        FieldPayload f = SERVER.get(owner.getUUID());
        return f != null && f.dimension() == owner.level().dimension()
                && owner.distanceToSqr(f.x(), f.y(), f.z()) <= RADIUS * RADIUS;
    }

    public static void set(ServerPlayer owner, float rate) {
        FieldPayload field = new FieldPayload(owner.getUUID(), owner.level().dimension(),
                owner.getX(), owner.getY(), owner.getZ(), rate);
        if (rate == 1.0F) {
            SERVER.remove(owner.getUUID());
            EXPIRY.remove(owner.getUUID());
        } else {
            SERVER.put(owner.getUUID(), field);
            EXPIRY.put(owner.getUUID(), owner.level().getGameTime() + DURATION);
        }
        broadcast(((ServerLevel) owner.level()).getServer(), field);
    }

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = EXPIRY.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            FieldPayload f = SERVER.get(entry.getKey());
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            boolean moved = owner != null && owner.level().dimension() != f.dimension();
            if (now < entry.getValue() && !moved) continue;
            SERVER.remove(entry.getKey());
            it.remove();
            broadcast(server, new FieldPayload(f.owner(), f.dimension(), f.x(), f.y(), f.z(), 1.0F));
        }
    }

    private static void broadcast(MinecraftServer server, FieldPayload payload) {
        server.getPlayerList().getPlayers().forEach(p -> ServerPlayNetworking.send(p, payload));
    }

    public static void sync(ServerPlayer player) {
        SERVER.values().forEach(f -> ServerPlayNetworking.send(player, f));
    }

    public static void receive(FieldPayload f) {
        if (f.rate() == 1.0F) CLIENT.remove(f.owner());
        else CLIENT.put(f.owner(), f);
    }

    /** The rate that applies to this entity, on whichever side is asking. */
    public static float rateFor(Entity e) {
        Map<UUID, FieldPayload> map = e.level().isClientSide() ? CLIENT : SERVER;
        if (map.isEmpty() || e instanceof Player || e.hasPassenger(p -> p instanceof Player)) return 1.0F;
        for (FieldPayload f : map.values()) {
            if (f.dimension() == e.level().dimension()
                    && e.distanceToSqr(f.x(), f.y(), f.z()) <= RADIUS * RADIUS) return f.rate();
        }
        return 1.0F;
    }

    public static void clearServer() {
        SERVER.clear();
        EXPIRY.clear();
    }

    public static void clearClient() {
        CLIENT.clear();
    }
}
