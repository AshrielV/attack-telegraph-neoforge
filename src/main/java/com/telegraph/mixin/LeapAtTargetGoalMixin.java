package com.telegraph.mixin;

import com.telegraph.Config;
import com.telegraph.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LeapAtTargetGoal.class)
public abstract class LeapAtTargetGoalMixin {
   @Shadow
   @Final
   private Mob mob;
   @Shadow
   private LivingEntity target;
   @Unique
   private long telegraph$leapAt = -1L;
   @Unique
   private long telegraph$nextLeapTick = 0L;
   @Unique
   private boolean telegraph$fired = false;

   @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
   private void telegraph$pendingLeap(CallbackInfoReturnable<Boolean> cir) {
      if (this.telegraph$leapAt >= 0L) {
         LivingEntity t = this.mob.getTarget();
         if (!(t instanceof Player) || !t.isAlive() || !this.mob.onGround() || this.mob.isVehicle() || this.mob.distanceToSqr(t) > 25.0) {
            this.telegraph$leapAt = -1L;
            cir.setReturnValue(false);
         } else if (this.mob.level().getGameTime() < this.telegraph$leapAt) {
            cir.setReturnValue(false);
         } else {
            this.telegraph$leapAt = -1L;
            this.telegraph$fired = true;
            this.target = t;
            cir.setReturnValue(true);
         }
      }
   }

   @Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
   private void telegraph$beginWindup(CallbackInfoReturnable<Boolean> cir) {
      if (this.telegraph$fired) {
         this.telegraph$fired = false;
      } else if (cir.getReturnValueZ()
         && this.telegraph$leapAt < 0L
         && this.mob.level() instanceof ServerLevel level
         && this.mob.getTarget() instanceof Player
         && Config.isAffected(this.mob)) {
         long now = level.getGameTime();
         cir.setReturnValue(false);
         if (now >= this.telegraph$nextLeapTick) {
            int windup = (Integer)Config.WINDUP_TICKS.get();
            this.telegraph$leapAt = now + windup;
            Telegraph.warn(this.mob, level, windup);
         }
      }
   }

   @Inject(method = "start", at = @At("HEAD"))
   private void telegraph$onLeap(CallbackInfo ci) {
      this.telegraph$fired = false;
      if (this.mob.getTarget() instanceof Player) {
         Telegraph.markLeap(this.mob);
         this.telegraph$nextLeapTick = this.mob.level().getGameTime() + ((Integer)Config.LEAP_COOLDOWN_TICKS.get()).intValue();
      }
   }
}
