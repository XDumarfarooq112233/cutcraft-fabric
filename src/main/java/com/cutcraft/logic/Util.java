package com.cutcraft.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

public final class Util {
    private static final Map<String, Long> COOLDOWNS = new HashMap<>();

    /** Server ticks. Unlike the world's game time, this keeps counting while time is stopped. */
    public static long now(Player player) {
        return ((ServerLevel) player.level()).getServer().getTickCount();
    }

    public static void sound(Entity at, SoundEvent sound, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    public static void sound(Entity at, Holder<SoundEvent> sound, float pitch) {
        sound(at, sound.value(), pitch);
    }

    public static void hud(Player player, String text) {
        if (player instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.literal(text));
    }

    private static final Map<UUID, Long> NOTICES = new HashMap<>();

    /** A one-off message that the periodic HUD must not overwrite for 1.5 seconds. */
    public static void notice(Player player, String text) {
        NOTICES.put(player.getUUID(), now(player) + 30);
        hud(player, text);
    }

    public static boolean noticeActive(Player player) {
        return now(player) < NOTICES.getOrDefault(player.getUUID(), 0L);
    }

    public static void damage(ItemStack stack, Player player, InteractionHand hand, int amount) {
        stack.hurtAndBreak(amount, player,
                hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
    }

    private static String key(UUID id, ItemStack stack) {
        return id + stack.getItem().getDescriptionId();
    }

    public static void cooldown(Player player, ItemStack stack, int ticks) {
        COOLDOWNS.put(key(player.getUUID(), stack), now(player) + ticks);
        player.getCooldowns().addCooldown(stack, ticks);
    }

    public static String cooldownText(Player player, ItemStack stack) {
        long left = COOLDOWNS.getOrDefault(key(player.getUUID(), stack), 0L) - now(player);
        return left > 0 && left < 1200 ? String.format("Cooldown %.1fs", left / 20.0) : "Ready";
    }

    public static void clear() {
        COOLDOWNS.clear();
        NOTICES.clear();
    }

    public static BlockHitResult blockRay(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        return player.level().clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    /** Nearest matching entity in front of the player that is not hidden behind a block. */
    public static EntityHitResult entityRay(Player player, double range, Predicate<Entity> filter) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult wall = blockRay(player, range);
        Vec3 end = wall.getType() == HitResult.Type.MISS
                ? eye.add(player.getLookAngle().scale(range)) : wall.getLocation();
        AABB box = new AABB(eye, end).inflate(1.0);
        return ProjectileUtil.getEntityHitResult(player, eye, end, box,
                e -> e != player && !e.isSpectator() && e.isPickable() && filter.test(e), range * range);
    }

    /** Bosses and other very tough mobs can't be grabbed or rescaled. */
    public static boolean tooMighty(Mob mob) {
        return mob.getMaxHealth() > 100.0F;
    }
}
