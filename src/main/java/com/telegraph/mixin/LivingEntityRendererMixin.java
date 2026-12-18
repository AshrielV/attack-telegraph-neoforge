package com.telegraph.mixin;

import com.telegraph.client.TelegraphClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
   @Inject(method = "getOverlayCoords", at = @At("HEAD"), cancellable = true)
   private static void telegraph$whiteFlash(LivingEntity entity, float whiteOverlayProgress, CallbackInfoReturnable<Integer> cir) {
      float progress = TelegraphClient.flashProgress(entity.getId());
      if (progress > 0.0F) {
         boolean hurt = entity.hurtTime > 0 || entity.deathTime > 0;
         cir.setReturnValue(OverlayTexture.pack(OverlayTexture.u(progress), OverlayTexture.v(hurt)));
      }
   }
}
