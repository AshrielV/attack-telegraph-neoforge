package com.telegraph.mixin;

import com.telegraph.BrainMeleeTelegraph;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.behavior.OneShot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wraps every {@code MeleeAttack.create(cooldown)} brain behavior in a telegraphing
 * OneShot. This is the shared seam for hoglin/zoglin, warden, piglin/piglin brute and
 * modded brain mobs using the same vanilla behavior.
 */
@Mixin(MeleeAttack.class)
public abstract class MeleeAttackBehaviorMixin {
   @Inject(method = "create", at = @At("RETURN"), cancellable = true)
   private static void telegraph$wrapMeleeAttack(int cooldownTicks, CallbackInfoReturnable<OneShot<Mob>> cir) {
      cir.setReturnValue(new BrainMeleeTelegraph(cir.getReturnValue(), cooldownTicks));
   }
}
