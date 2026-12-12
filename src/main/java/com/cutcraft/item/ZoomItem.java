package com.cutcraft.item;

import com.cutcraft.CutCraft;
import com.cutcraft.logic.Util;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

public class ZoomItem extends Item {
    private static final double[] STEPS = {0.25, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 4.0};

    public ZoomItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        EntityHitResult hit = Util.entityRay(player, 12, e -> e instanceof Mob);
        if (hit == null) return InteractionResult.FAIL;
        apply(player, hand, (Mob) hit.getEntity());
        return InteractionResult.SUCCESS_SERVER;
    }

    public static double scaleOf(Mob mob) {
        AttributeInstance inst = mob.getAttribute(Attributes.SCALE);
        if (inst == null) return 1.0;
        AttributeModifier mod = inst.getModifier(CutCraft.id("zoom"));
        return mod == null ? 1.0 : 1.0 + mod.amount();
    }

    public static void apply(Player player, InteractionHand hand, Mob mob) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return;
        if (Util.tooMighty(mob)) {
            Util.notice(player, "Can't rescale that");
            return;
        }
        double current = scaleOf(mob);
        int index = 0;
        for (int i = 0; i < STEPS.length; i++) {
            if (Math.abs(STEPS[i] - current) < Math.abs(STEPS[index] - current)) index = i;
        }
        boolean shrink = player.isSecondaryUseActive();
        double next = STEPS[Math.clamp(index + (shrink ? -1 : 1), 0, STEPS.length - 1)];
        if (next == current) {
            Util.notice(player, "Scale: " + current + "x (limit)");
            return;
        }
        if (next > current) {
            double ratio = next / current;
            double half = mob.getBbWidth() * ratio / 2.0;
            AABB grown = new AABB(mob.getX() - half, mob.getY() + 0.01, mob.getZ() - half,
                    mob.getX() + half, mob.getY() + mob.getBbHeight() * ratio, mob.getZ() + half);
            if (!mob.level().noCollision(mob, grown)) {
                Util.notice(player, "Not enough room to scale up");
                return;
            }
        }
        set(mob, Attributes.SCALE, next - 1.0);
        set(mob, Attributes.ATTACK_DAMAGE, next - 1.0);
        set(mob, Attributes.MOVEMENT_SPEED, Math.sqrt(next) - 1.0);
        Util.hud(player, "Scale: " + next + "x");
        Util.sound(mob, shrink ? SoundEvents.PUFFER_FISH_BLOW_OUT : SoundEvents.PUFFER_FISH_BLOW_UP, 1.0F);
        Util.cooldown(player, stack, 20);
        Util.damage(stack, player, hand, 1);
    }

    private static void set(Mob mob, Holder<Attribute> attribute, double amount) {
        AttributeInstance inst = mob.getAttribute(attribute);
        if (inst == null) return; // passive mobs have no attack damage
        inst.removeModifier(CutCraft.id("zoom"));
        if (amount != 0.0) {
            inst.addPermanentModifier(new AttributeModifier(CutCraft.id("zoom"), amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
