package com.telegraph.mixin;

import com.telegraph.Config;
import com.telegraph.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {
   @Shadow
   @Final
   protected PathfinderMob mob;
   @Shadow
   private int ticksUntilNextAttack;
   @Unique
   private int telegraph$windup = -1;
   @Unique
   private long telegraph$nextAttackTick = 0L;

   @Shadow
   protected abstract boolean canPerformAttack(LivingEntity var1);

   @Shadow
   protected abstract void resetAttackCooldown();

   @Inject(method = "checkAndPerformAttack", at = @At("HEAD"), cancellable = true)
   private void telegraph$checkAndPerformAttack(LivingEntity target, CallbackInfo ci) {
      if (this.mob.level() instanceof ServerLevel level && target instanceof Player && Config.isAffected(this.mob)) {
         if (this.telegraph$windup < 0) {
            if (Telegraph.recentlyLeapt(this.mob) || !this.telegraph$canStartWindup(target)) {
               return;
            }

            this.telegraph$windup = (Integer)Config.WINDUP_TICKS.get();
            Telegraph.warn(this.mob, level, this.telegraph$windup);
            ci.cancel();
         } else if (this.telegraph$windup > 0) {
            this.telegraph$windup--;
            ci.cancel();
         } else {
            this.telegraph$windup = -1;
            if (!this.canPerformAttack(target)) {
               this.resetAttackCooldown();
            }
         }
      }
   }

   @Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
   private void telegraph$keepGoalAlive(CallbackInfoReturnable<Boolean> cir) {
      if (this.telegraph$windup >= 0) {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive() && !(target instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            cir.setReturnValue(true);
         }
      }
   }

   @Inject(method = "resetAttackCooldown", at = @At("RETURN"))
   private void telegraph$recordCooldown(CallbackInfo ci) {
      Telegraph.clearLeap(this.mob);
      if (this.mob.getTarget() instanceof Player) {
         this.telegraph$nextAttackTick = this.mob.level().getGameTime() + this.ticksUntilNextAttack + ((Integer)Config.EXTRA_COOLDOWN_TICKS.get()).intValue();
      }
   }

   @Inject(method = "canPerformAttack", at = @At("HEAD"), cancellable = true)
   private void telegraph$gateAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
      if (target instanceof Player && Config.isAffected(this.mob)) {
         if (Telegraph.recentlyLeapt(this.mob)) {
            cir.setReturnValue(this.telegraph$inReach(target) && this.mob.getSensing().hasLineOfSight(target));
         } else if (this.mob.level().getGameTime() < this.telegraph$nextAttackTick) {
            cir.setReturnValue(false);
         } else {
            cir.setReturnValue(this.ticksUntilNextAttack <= 0 && this.telegraph$inReach(target) && this.mob.getSensing().hasLineOfSight(target));
         }
      }
   }

   @Unique
   private boolean telegraph$canStartWindup(LivingEntity target) {
      int windup = (Integer)Config.WINDUP_TICKS.get();
      return this.ticksUntilNextAttack <= windup
         && this.mob.level().getGameTime() >= this.telegraph$nextAttackTick - windup
         && this.telegraph$inReach(target)
         && this.mob.getSensing().hasLineOfSight(target);
   }

   @Unique
   private boolean telegraph$inReach(LivingEntity target) {
      double reach = 0.828 + Config.reachBonus(this.mob);
      return this.mob.getBoundingBox().inflate(reach, 0.0, reach).intersects(target.getBoundingBox());
   }

   @Inject(method = "stop", at = @At("HEAD"))
   private void telegraph$stop(CallbackInfo ci) {
      this.telegraph$windup = -1;
   }
}
