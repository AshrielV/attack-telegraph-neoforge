package com.telegraph.mixin;

import com.telegraph.Config;
import com.telegraph.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Telegraphs generic ranged attacks from the shared vanilla goal (witches throwing
 * potions, and modded mobs using {@code RangedAttackGoal}). The flash is fitted inside
 * the vanilla attack-interval countdown, so with the default wind-up the projectile is
 * thrown on the vanilla schedule; only a wind-up longer than the remaining countdown
 * (or line of sight gained at the last tick) holds the throw, and the next interval is
 * shortened by the held time to preserve cadence. extraCooldownTicks/extraReach are
 * melee-only and intentionally not applied here.
 */
@Mixin(RangedAttackGoal.class)
public abstract class RangedAttackGoalMixin {
   @Shadow
   @Final
   private Mob mob;
   @Shadow
   private LivingEntity target;
   @Shadow
   private int attackTime;

   @Unique
   private long telegraph$warnedFireTick = Long.MIN_VALUE;
   @Unique
   private long telegraph$holdUntilTick = -1L;
   @Unique
   private int telegraph$heldTicks;

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void telegraph$rangedWindup(CallbackInfo ci) {
      if (!(this.mob.level() instanceof ServerLevel level)) {
         return;
      }
      LivingEntity currentTarget = this.target != null ? this.target : this.mob.getTarget();
      if (!Telegraph.isRangedTelegraphTarget(this.mob, currentTarget)) {
         this.telegraph$holdUntilTick = -1L;
         return;
      }

      int windup = Config.rangedWindupTicks();
      long now = level.getGameTime();
      boolean lineOfSight = this.mob.getSensing().hasLineOfSight(currentTarget);

      if (this.telegraph$holdUntilTick > now) {
         this.telegraph$heldTicks++;
         ci.cancel();
         return;
      }

      // Vanilla fires on the tick where --attackTime reaches 0, i.e. when attackTime
      // is 1 at the start of tick(); the expected fire tick identifies this attack cycle.
      if (this.attackTime >= 1 && lineOfSight) {
         long fireTick = now + (this.attackTime - 1L);
         if (fireTick - now <= windup && this.telegraph$warnedFireTick != fireTick) {
            if (fireTick - now < windup) {
               // Not enough countdown left to fit the flash into (short interval, or
               // line of sight only just regained): warn and hold the throw.
               Telegraph.warn(this.mob, level, windup);
               this.telegraph$holdUntilTick = now + windup;
               this.telegraph$warnedFireTick = this.telegraph$holdUntilTick + (this.attackTime - 1L);
               this.telegraph$heldTicks++;
               ci.cancel();
            } else {
               this.telegraph$warnedFireTick = fireTick;
               Telegraph.warn(this.mob, level, windup);
            }
         }
      }
   }

   @Inject(method = "tick", at = @At("RETURN"))
   private void telegraph$preserveCadence(CallbackInfo ci) {
      if (this.telegraph$heldTicks > 0 && this.attackTime > 1) {
         this.attackTime = Math.max(1, this.attackTime - this.telegraph$heldTicks);
         this.telegraph$heldTicks = 0;
      }
   }

   @Inject(method = "stop", at = @At("HEAD"))
   private void telegraph$stop(CallbackInfo ci) {
      this.telegraph$warnedFireTick = Long.MIN_VALUE;
      this.telegraph$holdUntilTick = -1L;
      this.telegraph$heldTicks = 0;
   }
}
