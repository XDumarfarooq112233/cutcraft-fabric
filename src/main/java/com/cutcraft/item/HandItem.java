package com.cutcraft.item;

import com.cutcraft.logic.Util;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public class HandItem extends Item {
    private static final Map<UUID, Long> SAFE_UNTIL = new HashMap<>();

    public static boolean isSafe(Entity e) {
        return e.level().getGameTime() <= SAFE_UNTIL.getOrDefault(e.getUUID(), -1L);
    }

    public static void clear() {
        SAFE_UNTIL.clear();
    }

    public HandItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        EntityHitResult entity = Util.entityRay(player, 24, e -> true);
        BlockHitResult block = Util.blockRay(player, 24);
        Vec3 anchor = entity != null ? entity.getLocation()
                : block.getType() != HitResult.Type.MISS ? block.getLocation() : null;
        if (anchor == null) {
            Util.notice(player, "Hand: nothing within 24 blocks");
            return InteractionResult.FAIL;
        }
        Vec3 delta = anchor.subtract(player.getEyePosition());
        double length = delta.length();
        Vec3 velocity = delta.normalize().scale(Math.min(2.4, 0.4 + length * 0.1)).add(0, 0.25, 0);
        player.stopRiding();
        player.setDeltaMovement(velocity);
        player.hurtMarked = true; // sends the motion to the client
        player.resetFallDistance();
        SAFE_UNTIL.put(player.getUUID(), level.getGameTime() + 80);
        for (double d = 1; d < length; d += 0.6) {
            Vec3 p = player.getEyePosition().add(delta.normalize().scale(d));
            server.sendParticles(ParticleTypes.CRIT, p.x, p.y - 0.2, p.z, 1, 0, 0, 0, 0);
        }
        ItemStack stack = player.getItemInHand(hand);
        Util.cooldown(player, stack, 30);
        Util.damage(stack, player, hand, 1);
        Util.sound(player, SoundEvents.FISHING_BOBBER_THROW, 0.7F);
        return InteractionResult.SUCCESS_SERVER;
    }
}
