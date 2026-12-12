package com.cutcraft.item;

import com.cutcraft.logic.Util;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public class PenItem extends Item {
    /** Stroke distance in blocks. Change this to draw nearer or farther. */
    private static final double DISTANCE = 5.0;

    private record Stroke(BlockPos last, long tick) {}

    private static final Map<UUID, Stroke> STROKES = new HashMap<>();

    public PenItem(Properties p) { super(p); }

    public static Block ink() {
        return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("black_concrete"));
    }

    public static int inkCount(Player player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ink().asItem())) total += s.getCount();
        }
        return total;
    }

    private static boolean takeInk(Player player) {
        if (player.getAbilities().instabuild) return true;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ink().asItem())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        STROKES.remove(player.getUUID());
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.NONE; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player player)) return;
        BlockPos now = BlockPos.containing(
                player.getEyePosition().add(player.getLookAngle().scale(DISTANCE)));
        long time = level.getGameTime();
        Stroke prev = STROKES.get(player.getUUID());
        BlockPos from = prev != null && time - prev.tick() <= 1 ? prev.last() : now;
        line(server, player, from, now);
        STROKES.put(player.getUUID(), new Stroke(now, time));
    }

    /** 3D Bresenham, so fast camera movement leaves no gaps. */
    private void line(ServerLevel level, Player player, BlockPos a, BlockPos b) {
        int x = a.getX(), y = a.getY(), z = a.getZ();
        int dx = Math.abs(b.getX() - x), dy = Math.abs(b.getY() - y), dz = Math.abs(b.getZ() - z);
        int sx = Integer.signum(b.getX() - x), sy = Integer.signum(b.getY() - y), sz = Integer.signum(b.getZ() - z);
        int max = Math.max(dx, Math.max(dy, dz));
        if (max > 16) return; // teleport or lag spike
        int ex = max / 2, ey = max / 2, ez = max / 2;
        for (int i = 0; i <= max; i++) {
            place(level, player, new BlockPos(x, y, z));
            if ((ex -= dx) < 0) { ex += max; x += sx; }
            if ((ey -= dy) < 0) { ey += max; y += sy; }
            if ((ez -= dz) < 0) { ez += max; z += sz; }
        }
    }

    private void place(ServerLevel level, Player player, BlockPos pos) {
        BlockState old = level.getBlockState(pos);
        BlockState concrete = ink().defaultBlockState();
        if (!player.mayBuild() || !level.mayInteract(player, pos) || !old.canBeReplaced()
                || !old.getFluidState().isEmpty()
                || !level.isUnobstructed(concrete, pos, CollisionContext.empty())) return;
        if (!takeInk(player)) return;
        level.setBlock(pos, concrete, Block.UPDATE_ALL);
        Util.sound(player, SoundEvents.STONE_PLACE, 1.4F);
    }
}
