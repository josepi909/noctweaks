package io.github.noctaur.mutation;

import bml.api.Bml;

/** The mod's handle in Patchbay: its settings and log. */
final class Mutation {
   static final Bml.Mod MOD = Bml.mod("noctweaks-track-mutation");

   private Mutation() {
   }

   static void log(String message, Throwable t) {
      try {
         if (t == null) {
            MOD.log(message);
         } else {
            MOD.log(message, t);
         }
      } catch (Throwable ignored) {
      }
   }

   static boolean flag(String key, boolean def) {
      try {
         return Boolean.parseBoolean(MOD.settings().get(key, Boolean.toString(def)));
      } catch (Throwable t) {
         return def;
      }
   }

   static void setFlag(String key, boolean on) {
      try {
         MOD.settings().put(key, Boolean.toString(on));
         MOD.settings().flush();
      } catch (Throwable t) {
         log("Track mutation: could not save " + key, t);
      }
   }

   static String text(String key, String def) {
      try {
         return MOD.settings().get(key, def);
      } catch (Throwable t) {
         return def;
      }
   }

   static void setText(String key, String value) {
      try {
         MOD.settings().put(key, value);
         MOD.settings().flush();
      } catch (Throwable t) {
         log("Track mutation: could not save " + key, t);
      }
   }
}
