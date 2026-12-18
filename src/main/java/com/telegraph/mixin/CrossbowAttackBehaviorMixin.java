package com.telegraph.mixin;

import com.telegraph.CrossbowTelegraph;
import com.telegraph.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.CrossbowAttack;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Telegraphs crossbow shots from the shared vanilla brain behavior (piglins and
 * modded brain mobs using {@code CrossbowAttack}). See {@link CrossbowTelegraph}.
 */
@Mixin(CrossbowAttack.class)
public abstract class CrossbowAttackBehaviorMixin {
   @Shadow
   private int attackDelay;

   @Unique
   private final CrossbowTelegraph telegraph$crossbow = new CrossbowTelegraph();

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void telegraph$crossbowWindup(ServerLevel level, Mob mob, long gameTime, CallbackInfo ci) {
      LivingEntity target = mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
      if (this.telegraph$crossbow.tick(mob, target, level, Telegraph.crossbowState(this), this.attackDelay, delay -> this.attackDelay = delay)) {
         ci.cancel();
      }
   }

   @Inject(method = "stop", at = @At("HEAD"))
   private void telegraph$stop(ServerLevel level, Mob mob, long gameTime, CallbackInfo ci) {
      this.telegraph$crossbow.stop();
   }
}
