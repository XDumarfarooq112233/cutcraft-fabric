package com.cutcraft.item;

import com.cutcraft.ModContent;
import com.cutcraft.block.MaskGlassBlock;
import com.cutcraft.logic.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

public class RectangleItem extends Item {
    public RectangleItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        BlockPos center = player.blockPosition().above();
        int placed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
            boolean shell = Math.abs(pos.getX() - center.getX()) == 2
                    || Math.abs(pos.getY() - center.getY()) == 2
                    || Math.abs(pos.getZ() - center.getZ()) == 2;
            if (!shell || !player.mayBuild() || !server.mayInteract(player, pos)) continue;
            BlockState old = server.getBlockState(pos);
            // Only air and water are replaced: both can be restored exactly.
            boolean water = old.is(Blocks.WATER) && old.getFluidState().isSource();
            if (!old.isAir() && !old.is(Blocks.WATER)) continue;
            BlockState glass = ModContent.MASK_GLASS.defaultBlockState()
                    .setValue(MaskGlassBlock.HOLDS_WATER, water);
            if (!server.isUnobstructed(glass, pos, CollisionContext.empty())) continue;
            BlockPos fixed = pos.immutable();
            server.setBlock(fixed, glass, Block.UPDATE_ALL);
            server.scheduleTick(fixed, ModContent.MASK_GLASS, MaskGlassBlock.LIFETIME_TICKS);
            placed++;
        }
        if (placed == 0) return InteractionResult.FAIL;
        Util.cooldown(player, stack, 300);
        Util.damage(stack, player, hand, 1);
        Util.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
        return InteractionResult.SUCCESS_SERVER;
    }
}
