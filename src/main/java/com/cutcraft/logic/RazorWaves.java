package com.cutcraft.logic;

import com.cutcraft.CutCraft;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RazorWaves {
    public static final TagKey<Block> SLICEABLE =
            TagKey.create(Registries.BLOCK, CutCraft.id("razor_sliceable"));
    private static final float DAMAGE = 7.0F;

    private static final class Wave {
        final ServerLevel level;
        final Player owner;
        final Vec3 origin, forward;
        final Set<UUID> hit = new HashSet<>();
        double travelled = 1.0;

        Wave(ServerLevel level, Player owner, Vec3 origin, Vec3 forward) {
            this.level = level;
            this.owner = owner;
            this.origin = origin;
            this.forward = forward;
        }
    }

    private static final List<Wave> WAVES = new ArrayList<>();

    public static boolean launch(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return false;
        float yaw = (float) Math.toRadians(player.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        WAVES.add(new Wave((ServerLevel) player.level(), player,
                player.getEyePosition().subtract(0, 0.5, 0), forward));
        Util.cooldown(player, stack, 16);
        Util.damage(stack, player, hand, 1);
        Util.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F);
        return true;
    }

    public static void tick() {
        WAVES.removeIf(wave -> {
            for (int i = 0; i < 3; i++) {
                if (!step(wave)) return true;
            }
            return false;
        });
    }

    private static boolean step(Wave w) {
        w.travelled += 0.5;
        if (w.travelled > 16 || w.owner.isRemoved()) return false;
        Vec3 center = w.origin.add(w.forward.scale(w.travelled));
        BlockPos centerPos = BlockPos.containing(center);
        if (!w.level.isLoaded(centerPos)) return false;
        Vec3 side = new Vec3(-w.forward.z, 0, w.forward.x);
        for (double s = -2.0; s <= 2.0; s += 0.5) {
            Vec3 point = center.add(side.scale(s)).subtract(w.forward.scale(s * s * 0.25));
            BlockPos base = BlockPos.containing(point);
            for (BlockPos pos : new BlockPos[] {base, base.below()}) {
                if (w.owner.mayBuild() && w.level.mayInteract(w.owner, pos)
                        && w.level.getBlockState(pos).is(SLICEABLE)) {
                    w.level.destroyBlock(pos, true, w.owner);
                }
            }
            if (((int) (w.travelled * 2)) % 2 == 0) {
                w.level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
            AABB box = new AABB(point, point).inflate(0.4, 0.9, 0.4);
            for (LivingEntity target : w.level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (target == w.owner || !target.isAlive() || !w.hit.add(target.getUUID())) continue;
                if (target instanceof Player other && !w.owner.canHarmPlayer(other)) continue;
                if (target instanceof TamableAnimal pet && pet.isOwnedBy(w.owner)) continue;
                if (target.hurtServer(w.level, w.level.damageSources().playerAttack(w.owner), DAMAGE)) {
                    target.setDeltaMovement(target.getDeltaMovement().add(w.forward.scale(0.7)).add(0, 0.3, 0));
                    target.hurtMarked = true;
                }
            }
        }
        return w.level.getBlockState(centerPos).getCollisionShape(w.level, centerPos).isEmpty()
                || w.level.getBlockState(centerPos).is(SLICEABLE);
    }

    public static void clear() {
        WAVES.clear();
    }
}
