package com.telegraph;

import java.util.function.IntConsumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Shared telegraph state machine for the two vanilla crossbow implementations, which
 * use the identical UNCHARGED -&gt; CHARGING -&gt; CHARGED -&gt; READY_TO_ATTACK cycle:
 * {@code RangedCrossbowAttackGoal} (pillagers and modded crossbow-goal mobs) and the
 * brain {@code CrossbowAttack} behavior (piglins and modded brain mobs).
 *
 * <p>The flash is fitted inside the vanilla CHARGED delay (20-39 ticks), so with the
 * default wind-up the bolt is fired on the vanilla schedule. Only a wind-up longer
 * than that delay, or line of sight regained only at READY_TO_ATTACK, holds the shot;
 * held time is subtracted from the next CHARGED delay to preserve overall cadence.
 */
public class CrossbowTelegraph {
   private boolean warned;
   private long warnTick = Long.MIN_VALUE;
   private long holdUntilTick = -1L;
   private int heldTicks;
   private int adjustPendingTicks;

   /**
    * Advances the telegraph for one tick.
    *
    * @return true if the caller should cancel its tick (shot is being held)
    */
   public boolean tick(Mob mob, LivingEntity target, ServerLevel level, String crossbowState, int attackDelay, IntConsumer setAttackDelay) {
      if (!Telegraph.isRangedTelegraphTarget(mob, target)) {
         this.holdUntilTick = -1L;
         return false;
      }

      int windup = Config.rangedWindupTicks();
      long now = level.getGameTime();
      boolean lineOfSight = mob.getSensing().hasLineOfSight(target);

      switch (crossbowState) {
         case "UNCHARGED", "CHARGING" -> {
            this.warned = false;
            this.holdUntilTick = -1L;
            if (this.heldTicks > 0) {
               this.adjustPendingTicks = this.heldTicks;
               this.heldTicks = 0;
            }
            return false;
         }
         case "CHARGED" -> {
            if (this.adjustPendingTicks > 0) {
               attackDelay = Math.max(1, attackDelay - this.adjustPendingTicks);
               setAttackDelay.accept(attackDelay);
               this.adjustPendingTicks = 0;
            }
            if (!this.warned && lineOfSight && attackDelay <= windup) {
               Telegraph.warn(mob, level, Math.max(1, attackDelay));
               this.warned = true;
               this.warnTick = now;
               if (windup > attackDelay) {
                  this.holdUntilTick = now + windup;
               }
            }
            return false;
         }
         case "READY_TO_ATTACK" -> {
            if (!lineOfSight) {
               return false;
            }
            if (this.holdUntilTick > now) {
               this.heldTicks++;
               return true;
            }
            if (!this.warned || now - this.warnTick > windup + 5L) {
               // No flash yet (or it expired while waiting for line of sight):
               // flash now and hold the shot for a full wind-up.
               Telegraph.warn(mob, level, windup);
               this.warned = true;
               this.warnTick = now;
               this.holdUntilTick = now + windup;
               this.heldTicks++;
               return true;
            }
            return false;
         }
         default -> {
            return false;
         }
      }
   }

   public void stop() {
      this.warned = false;
      this.holdUntilTick = -1L;
      this.heldTicks = 0;
      // adjustPendingTicks intentionally survives stop() so cadence is preserved
      // even if the goal/behavior restarts between shots.
   }
}
