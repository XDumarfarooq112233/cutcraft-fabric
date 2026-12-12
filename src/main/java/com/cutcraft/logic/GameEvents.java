package com.cutcraft.logic;

import com.cutcraft.ModContent;
import com.cutcraft.item.HandItem;
import com.cutcraft.item.PenItem;
import com.cutcraft.item.ZoomItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

public final class GameEvents {
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getPlayerList().getPlayers().forEach(GameEvents::playerTick);
            RazorWaves.tick();
            TimeFields.tick(server);
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(source.is(DamageTypeTags.IS_FALL) && HandItem.isSafe(entity)));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(ModContent.ZOOM)
                    || !(entity instanceof Mob mob)) return InteractionResult.PASS;
            if (!level.isClientSide()) ZoomItem.apply(player, hand, mob);
            return InteractionResult.SUCCESS;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                clickTool(player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
                clickTool(player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);
        // Safety net: restore gravity on anything saved mid-carry (server crash).
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.removeTag(Carry.TAG)) entity.setNoGravity(false);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> TimeFields.sync(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Carry.release(handler.player, false);
            TimeFields.set(handler.player, 1.0F);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Carry.releaseEverything(server.getPlayerList().getPlayers());
            RazorWaves.clear();
            TimeFields.clearServer();
            HandItem.clear();
            Util.clear();
        });
    }

    private static boolean clickTool(ItemStack s) {
        return s.is(ModContent.RAZOR) || s.is(ModContent.SELECTION);
    }

    private static void playerTick(ServerPlayer p) {
        Carry.tick(p);
        if (p.tickCount % 4 != 0 || Carry.isCarrying(p) || Util.noticeActive(p)) return;
        ItemStack s = p.getMainHandItem();
        if (s.is(ModContent.PEN)) {
            Util.hud(p, "Pen: " + (p.getAbilities().instabuild ? "unlimited" : PenItem.inkCount(p)) + " ink");
        } else if (s.is(ModContent.TIME_STRETCH)) {
            float rate = TimeFields.rateOf(p);
            Util.hud(p, rate == 1.0F ? "Time: 1.0x | " + Util.cooldownText(p, s)
                    : "Time: " + rate + "x | 32m zone (" + (TimeFields.inside(p) ? "inside" : "outside")
                    + ") | " + TimeFields.secondsLeft(p) + "s");
        } else if (s.is(ModContent.ZOOM)) {
            EntityHitResult hit = Util.entityRay(p, 12, e -> e instanceof Mob);
            Util.hud(p, hit == null ? "Zoom: " + Util.cooldownText(p, s)
                    : "Scale: " + ZoomItem.scaleOf((Mob) hit.getEntity()) + "x");
        } else if (s.is(ModContent.SELECTION) || s.is(ModContent.RECTANGLE)
                || s.is(ModContent.HAND) || s.is(ModContent.RAZOR)) {
            Util.hud(p, s.getHoverName().getString() + ": " + Util.cooldownText(p, s));
        }
    }
}
