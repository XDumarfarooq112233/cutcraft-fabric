package com.cutcraft.logic;

import com.cutcraft.ModContent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Server-side state for the Selection Tool. */
public final class Carry {
    public static final String TAG = "cutcraft_carried";
    private static final double RANGE = 8.0;

    private record Held(Entity entity, double distance, long since, boolean hadNoGravity) {}

    private static final Map<UUID, Held> HELD = new HashMap<>();

    public static boolean isCarrying(Player player) {
        return HELD.containsKey(player.getUUID());
    }

    public static boolean grab(Player player, InteractionHand hand) {
        if (isCarrying(player)) return true;
        ServerLevel level = (ServerLevel) player.level();
        EntityHitResult hit = Util.entityRay(player, RANGE, e -> e instanceof Mob);
        Entity target;
        if (hit != null) {
            Mob mob = (Mob) hit.getEntity();
            if (Util.tooMighty(mob) || mob.isPassenger() || mob.isVehicle()
                    || HELD.values().stream().anyMatch(h -> h.entity() == mob)) {
                Util.notice(player, "Can't select that");
                return false;
            }
            target = mob;
        } else {
            BlockHitResult block = Util.blockRay(player, RANGE);
            if (block.getType() == HitResult.Type.MISS) return false;
            BlockPos pos = block.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!movable(player, level, pos, state)) {
                Util.notice(player, "Locked layer: that block can't be moved");
                return false;
            }
            FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
            falling.time = 1;
            target = falling;
        }
        boolean hadNoGravity = target.isNoGravity();
        target.setNoGravity(true);
        target.addTag(TAG);
        double distance = Math.max(2.0, player.getEyePosition().distanceTo(target.getBoundingBox().getCenter()));
        HELD.put(player.getUUID(), new Held(target, distance, Util.now(player), hadNoGravity));
        Util.damage(player.getItemInHand(hand), player, hand, 1);
        Util.sound(player, SoundEvents.ITEM_PICKUP, 0.8F);
        return true;
    }

    /** Full cubes only, so doors, beds, plants and other multi-part blocks are excluded. */
    private static boolean movable(Player player, ServerLevel level, BlockPos pos, BlockState state) {
        return player.mayBuild()
                && level.mayInteract(player, pos)
                && !state.hasBlockEntity()
                && state.getDestroySpeed(level, pos) >= 0
                && state.isCollisionShapeFullBlock(level, pos)
                && !state.is(Blocks.REINFORCED_DEEPSLATE)
                && !state.is(ModContent.MASK_GLASS);
    }

    public static void tick(Player player) {
        Held held = HELD.get(player.getUUID());
        if (held == null) return;
        Entity e = held.entity();
        boolean holding = player.isAlive() && player.isUsingItem()
                && player.getUseItem().is(ModContent.SELECTION);
        if (!holding || e.isRemoved() || e.level() != player.level()) {
            release(player, false);
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 wanted = eye.add(player.getLookAngle().scale(held.distance()));
        BlockHitResult wall = player.level().clip(new net.minecraft.world.level.ClipContext(eye, wanted,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            wanted = wall.getLocation().subtract(player.getLookAngle().scale(0.8));
        }
        Vec3 goal = wanted.subtract(0, e.getBbHeight() / 2.0, 0);
        Vec3 step = goal.subtract(e.position()).scale(0.5);
        if (e instanceof FallingBlockEntity falling) {
            Vec3 next = e.position().add(step);
            e.setPos(next.x, next.y, next.z);
            e.setOnGround(false);
            falling.time = 1; // stops the vanilla 30 second despawn
        } else {
            e.move(MoverType.SELF, step); // collides with walls
        }
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.hurtMarked = true;
        // Falling blocks normally send their position only once a second; send it every tick.
        e.needsSync = true;
        Util.hud(player, "Selection: holding " + e.getName().getString() + " | Left-click to throw");
    }

    /** thrown=false is a gentle drop. Vanilla falling-block logic snaps blocks back to the grid. */
    public static void release(Player player, boolean thrown) {
        Held held = HELD.remove(player.getUUID());
        if (held == null) return;
        Entity e = held.entity();
        e.removeTag(TAG);
        e.setNoGravity(held.hadNoGravity());
        e.resetFallDistance();
        Vec3 velocity = new Vec3(0, -0.05, 0);
        if (thrown) {
            long charge = Math.min(30, Util.now(player) - held.since());
            velocity = player.getLookAngle().scale(0.8 + charge * 0.04);
            Util.sound(player, SoundEvents.SNOWBALL_THROW, 0.6F);
            player.stopUsingItem();
        }
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
        ItemStack tool = new ItemStack(ModContent.SELECTION);
        Util.cooldown(player, tool, thrown ? 30 : 10);
    }

    public static void releaseEverything(Iterable<? extends Player> players) {
        players.forEach(p -> release(p, false));
        HELD.clear();
    }
}
