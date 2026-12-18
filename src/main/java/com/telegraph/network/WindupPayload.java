package com.telegraph.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record WindupPayload(int entityId, int duration) implements CustomPacketPayload {
   public static final Type<WindupPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("telegraph", "windup"));
   public static final StreamCodec<ByteBuf, WindupPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, WindupPayload::entityId, ByteBufCodecs.VAR_INT, WindupPayload::duration, WindupPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
