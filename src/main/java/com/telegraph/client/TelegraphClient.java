package com.telegraph.client;

import java.util.HashMap;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

@EventBusSubscriber(modid = "telegraph", value = Dist.CLIENT)
public class TelegraphClient {
   private static int clientTick = 0;
   private static final Map<Integer, int[]> FLASHES = new HashMap<>();

   public static void start(int entityId, int duration) {
      FLASHES.put(entityId, new int[]{clientTick, Math.max(1, duration)});
   }

   public static float flashProgress(int entityId) {
      int[] f = FLASHES.get(entityId);
      if (f == null) {
         return 0.0F;
      }

      float t = (float)(clientTick - f[0]) / f[1];
      return Math.min(1.0F, 0.5F + 0.5F * t);
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      clientTick++;
      FLASHES.values().removeIf(f -> clientTick - f[0] >= f[1]);
   }
}
