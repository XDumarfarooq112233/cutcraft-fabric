package com.cutcraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Temporary glass. Its removal is a scheduled block tick, which is saved with the chunk. */
public class MaskGlassBlock extends TransparentBlock {
    public static final BooleanProperty HOLDS_WATER = BooleanProperty.create("holds_water");
    public static final int LIFETIME_TICKS = 160;

    public MaskGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HOLDS_WATER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HOLDS_WATER);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        revert(state, level, pos);
    }

    /** Fallback for blocks that lost their scheduled tick (copied with /clone, for example). */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) revert(state, level, pos);
    }

    private static void revert(BlockState state, ServerLevel level, BlockPos pos) {
        BlockState original = state.getValue(HOLDS_WATER)
                ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        level.setBlock(pos, original, Block.UPDATE_ALL);
    }
}
