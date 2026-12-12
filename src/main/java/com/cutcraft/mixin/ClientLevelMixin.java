package com.cutcraft.mixin;

import com.cutcraft.logic.TimeFields;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    // Slow motion: run one tick in every 1/rate.
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void cutcraft$slow(Entity entity, CallbackInfo ci) {
        float rate = TimeFields.rateFor(entity);
        if (rate < 1.0F && entity.level().getGameTime() % Math.round(1 / rate) != 0) {
            entity.setOldPosAndRot(); // stops the renderer replaying the last movement
            ci.cancel();
        }
    }

    // Fast forward: one extra tick.
    @Inject(method = "tickNonPassenger", at = @At("TAIL"))
    private void cutcraft$fast(Entity entity, CallbackInfo ci) {
        if (TimeFields.rateFor(entity) > 1.0F && !entity.isRemoved()) {
            entity.tickCount++;
            entity.tick();
        }
    }
}
