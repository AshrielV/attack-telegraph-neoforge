package com.telegraph.mixin;

import com.telegraph.CrossbowTelegraph;
import com.telegraph.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Telegraphs crossbow shots from the shared vanilla goal (pillagers and modded mobs
 * using {@code RangedCrossbowAttackGoal}). See {@link CrossbowTelegraph} for timing.
 */
@Mixin(RangedCrossbowAttackGoal.class)
public abstract class RangedCrossbowAttackGoalMixin {
   @Shadow
   @Final
   private Mob mob;
   @Shadow
   private int attackDelay;

   @Unique
   private final CrossbowTelegraph telegraph$crossbow = new CrossbowTelegraph();

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void telegraph$crossbowWindup(CallbackInfo ci) {
      if (this.mob.level() instanceof ServerLevel level
         && this.telegraph$crossbow.tick(
            this.mob, this.mob.getTarget(), level, Telegraph.crossbowState(this), this.attackDelay, delay -> this.attackDelay = delay
         )) {
         ci.cancel();
      }
   }

   @Inject(method = "stop", at = @At("HEAD"))
   private void telegraph$stop(CallbackInfo ci) {
      this.telegraph$crossbow.stop();
   }
}
