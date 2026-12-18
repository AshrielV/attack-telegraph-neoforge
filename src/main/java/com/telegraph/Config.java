package com.telegraph;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.EnumValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public class Config {
   private static final Builder BUILDER = new Builder();
   public static final IntValue WINDUP_TICKS = BUILDER.comment("How many ticks a mob winds up before its melee attack lands (20 ticks = 1 second).")
      .defineInRange("windupTicks", 10, 1, 60);
   public static final IntValue EXTRA_COOLDOWN_TICKS = BUILDER.comment(
         new String[]{
            "Extra ticks added to the mob's attack cooldown after each attack against a player.",
            "Vanilla is about 20 ticks, so 10 here means roughly 30 ticks between attacks.",
            "The wind-up/flash happens inside this time, not on top of it. Set to 0 for vanilla timing."
         }
      )
      .defineInRange("extraCooldownTicks", 10, 0, 200);
   public static final DoubleValue EXTRA_REACH = BUILDER.comment(
         new String[]{
            "Extra melee reach (in blocks) when the hit lands at the end of a wind-up, so walking",
            "straight away from a mob doesn't make it miss every time. 0 = vanilla reach."
         }
      )
      .defineInRange("extraReach", 0.6, 0.0, 3.0);
   public static final ConfigValue<List<? extends String>> LEAP_MOBS = BUILDER.comment(
         new String[]{
            "Mobs that attack by leaping. These do NOT get the extraReach bonus.",
            "Entity ids, e.g. [\"minecraft:spider\", \"minecraft:cave_spider\", \"somemod:some_mob\"]."
         }
      )
      .defineListAllowEmpty("leapMobs", List.of("minecraft:spider", "minecraft:cave_spider"), () -> "minecraft:spider", o -> o instanceof String);
   public static final DoubleValue SOUND_VOLUME = BUILDER.comment("Volume of the warning sound (1.0 = full).").defineInRange("soundVolume", 0.12, 0.0, 1.0);
   public static final BooleanValue PLAY_SOUND = BUILDER.comment("Play a short warning sound when a mob starts winding up.").define("playSound", true);
   public static final BooleanValue SHOW_FLASH = BUILDER.comment("Flash the mob white on the client while it winds up.").define("showFlash", true);
   public static final IntValue LEAP_COOLDOWN_TICKS = BUILDER.comment(
         "Minimum ticks between a mob's leaps (spiders). Each leap is telegraphed with the same flash."
      )
      .defineInRange("leapCooldownTicks", 40, 0, 400);
   public static final EnumValue<Config.ListMode> LIST_MODE = BUILDER.comment(
         new String[]{"BLACKLIST: every mob is affected EXCEPT the ones in mobList.", "WHITELIST: ONLY the mobs in mobList are affected."}
      )
      .defineEnum("listMode", Config.ListMode.BLACKLIST);
   public static final ConfigValue<List<? extends String>> MOB_LIST = BUILDER.comment(
         "Entity ids used by listMode, e.g. [\"minecraft:zombie\", \"minecraft:spider\", \"somemod:some_mob\"]."
      )
      .defineListAllowEmpty("mobList", List.of(), () -> "minecraft:zombie", o -> o instanceof String);
   public static final BooleanValue TELEGRAPH_RANGED_ATTACKS = BUILDER.comment(
         new String[]{
            "Telegraph projectile attacks too: bow goals (skeletons), crossbow goals/behaviors",
            "(pillagers, piglins), and generic ranged goals (witches), including modded mobs",
            "that use the same vanilla goals/behaviors."
         }
      )
      .define("telegraphRangedAttacks", true);
   public static final IntValue RANGED_WINDUP_TICKS = BUILDER.comment(
         new String[]{
            "How many ticks before a projectile is fired the flash/sound starts.",
            "0 = use windupTicks. The flash is fitted inside the vanilla draw/charge/cooldown",
            "window where possible, so shot timing is unchanged unless this exceeds that window,",
            "in which case the shot is held for the remainder."
         }
      )
      .defineInRange("rangedWindupTicks", 0, 0, 60);
   public static final ModConfigSpec SPEC = BUILDER.build();

   public static int rangedWindupTicks() {
      int configured = RANGED_WINDUP_TICKS.get();
      return configured > 0 ? configured : WINDUP_TICKS.get();
   }

   public static boolean isAffected(Mob mob) {
      List<? extends String> list = (List<? extends String>)MOB_LIST.get();
      if (list.isEmpty()) {
         return LIST_MODE.get() == Config.ListMode.BLACKLIST;
      }

      boolean listed = list.contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
      return LIST_MODE.get() == Config.ListMode.WHITELIST ? listed : !listed;
   }

   public static double reachBonus(Mob mob) {
      String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
      return ((List)LEAP_MOBS.get()).contains(id) ? 0.0 : (Double)EXTRA_REACH.get();
   }

   public enum ListMode {
      BLACKLIST,
      WHITELIST;
   }
}
