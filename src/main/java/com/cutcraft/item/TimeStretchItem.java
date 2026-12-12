package com.cutcraft.item;

import com.cutcraft.logic.TimeFields;
import com.cutcraft.logic.Util;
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
        float current = TimeFields.rateOf(player);
        float next = player.isSecondaryUseActive() ? 1.0F
                : current == 1.0F ? 2.0F : current == 2.0F ? 0.25F : current == 0.25F ? 0.5F : 1.0F;
        TimeFields.set(sp, next);
        ItemStack stack = player.getItemInHand(hand);
        Util.cooldown(player, stack, 10);
        if (next != 1.0F) Util.damage(stack, player, hand, 1);
        Util.sound(player, next == 1.0F ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE,
                Math.clamp(next, 0.5F, 2.0F));
        return InteractionResult.SUCCESS_SERVER;
    }
}
