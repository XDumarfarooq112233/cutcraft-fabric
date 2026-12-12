package com.cutcraft.item;

import com.cutcraft.logic.TimeFields;
import com.cutcraft.logic.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class TimeStretchItem extends Item {
    public TimeStretchItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        boolean stopping = !TimeFields.isStopped();
        if (stopping) TimeFields.stop(sp);
        else TimeFields.resume(((ServerLevel) sp.level()).getServer());
        ItemStack stack = player.getItemInHand(hand);
        Util.cooldown(player, stack, 10);
        if (stopping) Util.damage(stack, player, hand, 1);
        Util.sound(player, stopping ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 1.0F);
        return InteractionResult.SUCCESS_SERVER;
    }
}
