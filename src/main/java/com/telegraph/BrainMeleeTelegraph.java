package com.telegraph;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * Wraps the vanilla brain {@code MeleeAttack.create(cooldown)} OneShot so the hit is
 * delayed by a telegraphed wind-up when the target is a player.
 *
 * <p>This single seam covers every mob that attacks through the shared brain behavior:
 * hoglin and zoglin (cooldown 40, babies 15), warden (18), piglin and piglin brute (20),
 * and any modded brain mob using {@code MeleeAttack.create(...)}. The warden's sonic boom
 * is a different behavior and is not affected.
 *
 * <p>Timing: the flash starts when vanilla would have landed the hit. The delegate is
 * only invoked once the wind-up completes, so it re-checks all vanilla conditions
 * (range, visibility, cooldown memory, projectile-weapon check) at hit time; a player
 * who dodges out of range makes the attack whiff. On a hit (or whiff) the
 * ATTACK_COOLING_DOWN expiry is shortened by the wind-up, so the attack-to-attack
 * interval stays the vanilla cooldown instead of cooldown + wind-up.
 */
public class BrainMeleeTelegraph extends OneShot<Mob> {
   private final OneShot<Mob> delegate;
   private final int cooldownTicks;
   private final Map<Mob, Pending> pending = Collections.synchronizedMap(new WeakHashMap<>());

   private record Pending(LivingEntity target, long fireTick, int windupTicks) {
   }

   public BrainMeleeTelegraph(OneShot<Mob> delegate, int cooldownTicks) {
      this.delegate = delegate;
      this.cooldownTicks = cooldownTicks;
   }

   @Override
   public boolean trigger(ServerLevel level, Mob mob, long gameTime) {
      Pending windup = this.pending.get(mob);
      if (windup != null) {
         LivingEntity currentTarget = attackTarget(mob);
         boolean sameValidTarget = currentTarget == windup.target() && Telegraph.isTelegraphTarget(mob, currentTarget);
         if (gameTime < windup.fireTick()) {
            if (sameValidTarget) {
               return false;
            }
            // Target died, changed, or stopped being a valid player target mid-wind-up:
            // drop the telegraph and let vanilla decide what happens now.
            this.pending.remove(mob);
            return this.delegate.trigger(level, mob, gameTime);
         }

         this.pending.remove(mob);
         boolean result = this.delegate.trigger(level, mob, gameTime);
         if (sameValidTarget) {
            // Preserve the vanilla attack interval: the wind-up counts as part of it.
            int remaining = Math.max(1, this.cooldownTicks - windup.windupTicks());
            if (result) {
               mob.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, remaining);
            } else if (!mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_COOLING_DOWN)) {
               // Whiffed (dodged out of range / out of sight): apply the cooldown so the
               // mob doesn't immediately re-flash every tick while chasing.
               mob.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, remaining);
            }
         }
         return result;
      }

      LivingEntity target = attackTarget(mob);
      if (Telegraph.isTelegraphTarget(mob, target) && this.wouldFire(mob, target)) {
         int windupTicks = Config.WINDUP_TICKS.get();
         this.pending.put(mob, new Pending(target, gameTime + windupTicks, windupTicks));
         Telegraph.warn(mob, level, windupTicks);
         return false;
      }

      return this.delegate.trigger(level, mob, gameTime);
   }

   @Override
   public String debugString() {
      return "Telegraphed[" + this.delegate.debugString() + "]";
   }

   private static LivingEntity attackTarget(Mob mob) {
      return mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
   }

   /** Replicates the entry conditions of vanilla {@code MeleeAttack.create}. */
   private boolean wouldFire(Mob mob, LivingEntity target) {
      Brain<?> brain = mob.getBrain();
      if (!brain.checkMemory(MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED)
         || brain.hasMemoryValue(MemoryModuleType.ATTACK_COOLING_DOWN)) {
         return false;
      }
      NearestVisibleLivingEntities visible = brain.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES).orElse(null);
      return visible != null
         && visible.contains(target)
         && !isHoldingUsableProjectileWeapon(mob)
         && mob.isWithinMeleeAttackRange(target);
   }

   private static boolean isHoldingUsableProjectileWeapon(Mob mob) {
      return mob.isHolding(stack -> {
         Item item = stack.getItem();
         return item instanceof ProjectileWeaponItem && mob.canFireProjectileWeapon((ProjectileWeaponItem) item);
      });
   }
}
