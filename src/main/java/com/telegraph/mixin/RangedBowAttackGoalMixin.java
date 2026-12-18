package com.telegraph.mixin;

import com.telegraph.Config;
import com.telegraph.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Telegraphs bow shots (skeletons and any modded mob using the shared vanilla
 * {@code RangedBowAttackGoal}). The flash is fitted inside the 20-tick bow draw, so
 * with the default wind-up the arrow is released on the vanilla schedule; only a
 * wind-up longer than the draw holds the shot, and the following attack interval is
 * shortened by the held time so the overall cadence is preserved.
 */
@Mixin(RangedBowAttackGoal.class)
public abstract class RangedBowAttackGoalMixin {
   @Shadow
   @Final
   private Mob mob;
   @Shadow
   private int attackTime;

   @Unique
   private boolean telegraph$warned;
   @Unique
   private long telegraph$holdUntilTick = -1L;
   @Unique
   private int telegraph$heldTicks;

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void telegraph$bowWindup(CallbackInfo ci) {
      if (!(this.mob.level() instanceof ServerLevel level)) {
         return;
      }
      if (!this.mob.isUsingItem()) {
         this.telegraph$warned = false;
         this.telegraph$holdUntilTick = -1L;
         return;
      }

      LivingEntity target = this.mob.getTarget();
      if (!Telegraph.isRangedTelegraphTarget(this.mob, target)) {
         // Target lost/died/became creative etc.: never hold a shot for a telegraph.
         this.telegraph$holdUntilTick = -1L;
         return;
      }

      int windup = Config.rangedWindupTicks();
      int ticksUsing = this.mob.getTicksUsingItem();
      boolean lineOfSight = this.mob.getSensing().hasLineOfSight(target);
      long now = level.getGameTime();

      if (!this.telegraph$warned && lineOfSight && ticksUsing >= Math.max(0, 20 - windup)) {
         this.telegraph$warned = true;
         if (ticksUsing >= 20) {
            // Line of sight only regained at/after full draw: hold the shot for a
            // full wind-up so the telegraph is still readable.
            Telegraph.warn(this.mob, level, windup);
            this.telegraph$holdUntilTick = now + windup;
         } else {
            int flashTicks = (20 - ticksUsing) + Math.max(0, windup - 20);
            Telegraph.warn(this.mob, level, flashTicks);
            if (windup > 20) {
               this.telegraph$holdUntilTick = now + flashTicks;
            }
         }
      }

      if (ticksUsing >= 20 && lineOfSight && this.telegraph$holdUntilTick > now) {
         this.telegraph$heldTicks++;
         ci.cancel();
      }
   }

   @Inject(method = "tick", at = @At("RETURN"))
   private void telegraph$preserveCadence(CallbackInfo ci) {
      if (this.telegraph$heldTicks > 0 && this.attackTime > 0) {
         this.attackTime = Math.max(0, this.attackTime - this.telegraph$heldTicks);
         this.telegraph$heldTicks = 0;
      }
   }

   @Inject(method = "stop", at = @At("HEAD"))
   private void telegraph$stop(CallbackInfo ci) {
      this.telegraph$warned = false;
      this.telegraph$holdUntilTick = -1L;
      this.telegraph$heldTicks = 0;
   }
}
