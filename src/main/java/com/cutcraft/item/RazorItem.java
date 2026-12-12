package com.cutcraft.item;

import com.cutcraft.logic.RazorWaves;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class RazorItem extends Item {
    public RazorItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        return RazorWaves.launch(player, hand) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
    }
}
