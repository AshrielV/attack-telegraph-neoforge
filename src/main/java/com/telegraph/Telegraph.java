package com.telegraph;

import com.telegraph.network.WindupPayload;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Telegraph {
   private static final Map<Mob, Long> LAST_LEAP = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<Class<?>, Field> CROSSBOW_STATE_FIELDS = new ConcurrentHashMap<>();

   private Telegraph() {
   }

   public static void warn(Mob mob, ServerLevel level, int ticks) {
      if (Config.SHOW_FLASH.get()) {
         PacketDistributor.sendToPlayersTrackingEntity(mob, new WindupPayload(mob.getId(), Math.max(1, ticks)));
      }

      if (Config.PLAY_SOUND.get()) {
         level.playSound(
            null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.HOSTILE, Config.SOUND_VOLUME.get().floatValue(), 1.6F
         );
      }
   }

   /**
    * Whether an impending attack by {@code mob} on {@code target} should be telegraphed:
    * server-side, the target is a living, non-creative, non-spectator player, and the mob
    * passes the configured blacklist/whitelist.
    */
   public static boolean isTelegraphTarget(Mob mob, LivingEntity target) {
      return mob.level() instanceof ServerLevel
         && target instanceof Player player
         && player.isAlive()
         && !player.isCreative()
         && !player.isSpectator()
         && Config.isAffected(mob);
   }

   public static boolean isRangedTelegraphTarget(Mob mob, LivingEntity target) {
      return Config.TELEGRAPH_RANGED_ATTACKS.get() && isTelegraphTarget(mob, target);
   }

   /**
    * Reads the private {@code crossbowState} enum of a vanilla crossbow goal/behavior
    * (RangedCrossbowAttackGoal / CrossbowAttack) as a string. The enum type itself is
    * package-private, so it cannot be named from a mixin in another package; reflection
    * on the field keeps the hook on the shared vanilla classes (and therefore on modded
    * subclasses that don't replace the state machine).
    */
   public static String crossbowState(Object goalOrBehavior) {
      try {
         Field field = CROSSBOW_STATE_FIELDS.computeIfAbsent(goalOrBehavior.getClass(), Telegraph::findCrossbowStateField);
         Object value = field.get(goalOrBehavior);
         return value == null ? "" : value.toString();
      } catch (IllegalAccessException e) {
         return "";
      }
   }

   private static Field findCrossbowStateField(Class<?> type) {
      for (Class<?> c = type; c != null; c = c.getSuperclass()) {
         try {
            Field field = c.getDeclaredField("crossbowState");
            field.setAccessible(true);
            return field;
         } catch (NoSuchFieldException ignored) {
            // keep walking up: modded subclasses inherit the vanilla field
         }
      }
      throw new IllegalStateException("No crossbowState field on " + type);
   }

   public static void markLeap(Mob mob) {
      LAST_LEAP.put(mob, mob.level().getGameTime());
   }

   public static boolean recentlyLeapt(Mob mob) {
      Long t = LAST_LEAP.get(mob);
      return t != null && mob.level().getGameTime() - t <= 30L;
   }

   public static void clearLeap(Mob mob) {
      LAST_LEAP.remove(mob);
   }
}
