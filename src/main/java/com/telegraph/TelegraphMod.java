package com.telegraph;

import com.telegraph.client.TelegraphClient;
import com.telegraph.network.WindupPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod("telegraph")
public class TelegraphMod {
   public static final String MOD_ID = "telegraph";

   public TelegraphMod(IEventBus modEventBus, ModContainer container) {
      container.registerConfig(Type.COMMON, Config.SPEC);
      modEventBus.addListener(TelegraphMod::registerPayloads);
   }

   private static void registerPayloads(RegisterPayloadHandlersEvent event) {
      event.registrar("1")
         .optional()
         .playToClient(WindupPayload.TYPE, WindupPayload.STREAM_CODEC, (payload, context) -> TelegraphClient.start(payload.entityId(), payload.duration()));
   }
}
