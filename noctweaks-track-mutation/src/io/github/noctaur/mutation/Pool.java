package io.github.noctaur.mutation;

import bitwig.obf.HhZ;   // a device's kind: audio to audio (an effect), note to audio (an instrument)...

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The effects a mutation can add: Bitwig's own audio effects (by their device UUIDs) and the audio-effect
 * plug-ins Bitwig has scanned (from its plug-in caches: CLAP, VST3, VST2, best format first), each with a
 * rough category from its name so a mutation can avoid stacking two of a kind.
 */
final class Pool {
   private Pool() {
   }

   /** One effect: Bitwig's (uuid) or a plug-in (item: its metadata, file: what holds it). */
   static final class Fx {
      final String name;
      final String category;
      final UUID uuid;
      final Object item;   // the plug-in's metadata (LQR: g2L VST3, tfK CLAP, f3y VST2)
      final Object file;   // the plug-in file's metadata (iyP)
      final String format;

      Fx(String name, String category, UUID uuid, Object item, Object file, String format) {
         this.name = name;
         this.category = category;
         this.uuid = uuid;
         this.item = item;
         this.file = file;
         this.format = format;
      }

      boolean plugin() {
         return uuid == null;
      }

      @Override
      public String toString() {
         return name + (plugin() ? " (" + format + ")" : "") + " [" + category + "]";
      }
   }

   private static Fx fx(String name, String uuid, String category) {
      return new Fx(name, category, UUID.fromString(uuid), null, null, "Bitwig");
   }

   /** Bitwig's own audio effects worth adding (no routing, analysis or sidechain-only devices). */
   static final List<Fx> BITWIG = List.of(
      fx("Delay+", "f2baa2a8-36c5-4a79-b1d9-a4e461c45ee9", "delay"),
      fx("Delay-1", "2a7a7328-3f7a-4afb-95eb-5230c298bb90", "delay"),
      fx("Delay-2", "71539d5d-1c7a-4dac-8f74-29e23b89b599", "delay"),
      fx("Delay-4", "f95a0e18-5a8b-4f53-93ad-8be73fd668bd", "delay"),
      fx("Echo", "43c102c9-ce32-4dd8-b207-f0831733b17b", "delay"),
      fx("Ricochet", "0645879b-efea-4bbe-8e41-9a176247b808", "delay"),
      fx("Reverb", "5a1cb339-1c4a-4cc7-9cae-bd7a2058153d", "reverb"),
      fx("Convolution", "528f7939-87c0-4997-8e71-6331d2eee388", "reverb"),
      fx("Chorus", "d275f9a6-0e4a-409c-9dc4-d74af90bc7ae", "modulation"),
      fx("Chorus+", "1b8f2226-c432-4a0a-9830-69bc76d1a276", "modulation"),
      fx("Flanger", "8393c436-b11b-4fee-85dd-b2ef0a2ed380", "modulation"),
      fx("Flanger+", "a99f8c3c-7813-4e6b-a18a-302c74286efc", "modulation"),
      fx("Phaser", "fc87ae07-1624-449f-8dae-2db5d93e1aa9", "modulation"),
      fx("Phaser+", "fd7a9e6c-6992-40c2-be3b-ac8ed48553e9", "modulation"),
      fx("Phase-4", "252723bf-68a6-4ee6-81f8-95ba4d0fb467", "modulation"),
      fx("Tremolo", "f3b90fff-402b-4187-9aab-620f441577b9", "modulation"),
      fx("Rotary", "8fc25e70-b92b-4096-8270-42e492df501a", "modulation"),
      fx("Ring-Mod", "374feaeb-c785-4243-9d08-3f9099b4c0cb", "modulation"),
      fx("Freq Shifter", "7ec87fdf-0bf8-42e7-b54b-5d8b68e330b1", "modulation"),
      fx("Freq Shifter+", "eb28831d-2478-4918-bd51-bcc1ff4c7eed", "modulation"),
      fx("Distortion", "b5b2b08e-730e-4192-be71-f572ceb5069b", "distortion"),
      fx("Saturator", "93d11348-86ae-4ead-9fe7-84ac03b9369c", "distortion"),
      fx("Bit-8", "43875255-6f1f-4d54-a5ad-c45bff793477", "distortion"),
      fx("Amp", "41be8f3a-6d24-4442-9508-8548dbe62d47", "distortion"),
      fx("Treemonster", "e45e00d2-85a0-4c05-8321-819694befa09", "distortion"),
      fx("Over", "41b34699-8e5d-4534-a429-a67d488ba6ac", "distortion"),
      fx("Bend", "6aec6e78-9c1e-4c0b-8a88-0c2c37890a1d", "distortion"),
      fx("Filter", "4ccfc70e-59bd-4e97-a8a7-d8cdce88bf42", "filter"),
      fx("Filter+", "6d621c1c-ab64-43b4-aea3-dad37e6f649c", "filter"),
      fx("Ladder", "abfbbd63-8801-4bdb-a1ad-4b197f4d41e0", "filter"),
      fx("Sweep", "ab52804f-1169-4657-b8c8-8db5532cf717", "filter"),
      fx("Comb", "20e18780-8438-48d3-b234-40dcbaa947b8", "filter"),
      fx("Resonator Bank", "b64070ae-5a59-4640-bb6a-194619bc12d8", "filter"),
      fx("Sculpt", "8d9d63db-9991-4e46-8b4c-77755d1fcaab", "filter"),
      fx("Tilt", "061dcec6-543f-46f6-b679-f092eeefdbe4", "filter"),
      fx("EQ-2", "01af068e-1e49-4777-a6e6-7f1dc679227a", "eq"),
      fx("EQ-5", "227e2e3c-75d5-46f3-960d-8fb5529fe29f", "eq"),
      fx("EQ+", "e4815188-ba6f-4d14-bcfc-2dcb8f778ccb", "eq"),
      fx("Compressor", "2b1b4787-8d74-4138-877b-9197209eef0f", "dynamics"),
      fx("Compressor+", "42b32cd2-6275-4ff1-970f-4fac71d15ad9", "dynamics"),
      fx("Dynamics", "22e785a2-a187-41e9-a0f2-66343694014c", "dynamics"),
      fx("Transient Control", "71e6dbd8-a117-4ff0-85e8-5650f5a76d98", "dynamics"),
      fx("Focus", "42208fc5-02fd-42b4-9681-a8fadb46575f", "dynamics"),
      fx("Blur", "72a3018d-788b-472c-b1d7-16419d00f4c6", "space"),
      fx("Dual Pan", "c94820f8-3779-438b-a85b-868e57b746cc", "space"),
      fx("Pitch Shifter", "384fe469-6023-4f69-9560-e0c2eec2da49", "space"),
      fx("Micro-pitch", "4ac40334-99cc-43a3-b693-f3dc63211f0c", "space")
   );

   // ------------------------------------------------------------------ plug-ins

   private static volatile List<Fx> plugins;

   /** The audio-effect plug-ins Bitwig has scanned (read once, then kept). */
   static List<Fx> plugins() {
      List<Fx> p = plugins;
      if (p == null) {
         p = scan();
         plugins = p;
      }
      return p;
   }

   static void rescan() {
      plugins = null;
   }

   private static List<Fx> scan() {
      Map<String, Fx> byName = new LinkedHashMap<>();
      int seen = 0;
      // best format first: a plug-in in several formats is kept once
      seen += add(byName, "CLAP", () -> com.bitwig.flt.library.metadata.reader.BZG.Hnt().MRY());
      seen += add(byName, "VST3", () -> com.bitwig.flt.library.metadata.reader.BZG.MRY().MRY());
      seen += add(byName, "VST2", () -> com.bitwig.flt.library.metadata.reader.BZG.cfM().MRY());
      List<Fx> out = new ArrayList<>(byName.values());
      Mutation.log("Track mutation: " + out.size() + " audio-effect plug-ins to choose from (" + seen + " plug-ins scanned)", null);
      return out;
   }

   private interface Files {
      List<?> get() throws Throwable;
   }

   private static int add(Map<String, Fx> byName, String format, Files files) {
      int n = 0;
      try {
         List<?> list = files.get();
         if (list == null) {
            return 0;
         }
         for (Object f : new ArrayList<Object>(list)) {
            if (!(f instanceof com.bitwig.flt.library.metadata.master.b holder)
               || !(f instanceof com.bitwig.flt.library.metadata.master.iyP)) {
               continue;
            }
            int count = 0;
            try {
               count = holder.NC();
            } catch (Throwable ignored) {
            }
            for (int i = 0; i < count; i++) {
               try {
                  com.bitwig.flt.library.metadata.master.LQR item = holder.MRY(i);
                  if (item == null) {
                     continue;
                  }
                  n++;
                  if (item.Nnn() != HhZ.cfM) {   // only audio to audio: effects
                     continue;
                  }
                  String name = item.fFM();
                  if (name == null || name.isBlank()) {
                     continue;
                  }
                  String key = name.trim().toLowerCase(Locale.ROOT);
                  if (byName.containsKey(key) || skip(key)) {
                     continue;
                  }
                  byName.put(key, new Fx(name.trim(), category(key + " " + extra(item)), null, item, f, format));
               } catch (Throwable t) {
                  // one odd entry: skip it
               }
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: could not read the " + format + " plug-ins", t);
      }
      return n;
   }

   /** More text about a plug-in (creator, category) for guessing its category. */
   private static String extra(com.bitwig.flt.library.metadata.master.LQR item) {
      StringBuilder s = new StringBuilder();
      try {
         s.append(item.PD3()).append(' ');
      } catch (Throwable ignored) {
      }
      try {
         s.append(item.Esj()).append(' ');
      } catch (Throwable ignored) {
      }
      try {
         s.append(item.jFL());
      } catch (Throwable ignored) {
      }
      return s.toString().toLowerCase(Locale.ROOT);
   }

   /** Plug-ins that don't change the sound in an interesting way (meters, tuners, bridges...). */
   private static boolean skip(String name) {
      return name.matches(".*(analy[sz]|meter|tuner|scope|spectrum|loudness|lufs|correlation|utility|bridge|\\bara\\b|melodyne"
         + "|wrapper|shell|test|noise gen|signal gen|sidechain|midi|kontakt|komplete kontrol|vocoder|reaktor|scaler|router|link).*");
   }

   /** A rough category from words in a plug-in's name and details. */
   static String category(String text) {
      String t = text.toLowerCase(Locale.ROOT);
      if (t.matches(".*(reverb|verb|room|hall|plate|space|shimmer|convol).*")) {
         return "reverb";
      }
      if (t.matches(".*(delay|echo|tape|dub|ping|pong).*")) {
         return "delay";
      }
      if (t.matches(".*(chorus|flang|phas|trem|vibrato|rotary|leslie|ensemble|modul|ring|shift|wobble|lfo).*")) {
         return "modulation";
      }
      if (t.matches(".*(dist|drive|satur|fuzz|crush|bit|amp|clip|tube|heat|grit|destroy|decimat|lofi|lo-fi).*")) {
         return "distortion";
      }
      if (t.matches(".*(filter|ladder|formant|wah|resonat|comb).*")) {
         return "filter";
      }
      if (t.matches(".*(\\beq\\b|equal|tone|tilt|eq[0-9]).*")) {
         return "eq";
      }
      if (t.matches(".*(comp|limit|dynamic|transient|gate|expand|glue|squash).*")) {
         return "dynamics";
      }
      if (t.matches(".*(pitch|harmon|octave|granul|stutter|glitch|freeze|stereo|width|imager|pan).*")) {
         return "space";
      }
      return "other";
   }

   // ------------------------------------------------------------------ picking

   /**
    * Picks an effect not of a category already used (when possible): Bitwig's devices always, plug-ins too when
    * asked. Plug-ins and Bitwig's devices are weighted about evenly, whatever their numbers.
    */
   static Fx pick(Random rnd, boolean withPlugins, java.util.Set<String> used) {
      List<Fx> mine = withPlugins ? plugins() : List.of();
      for (int attempt = 0; attempt < 12; attempt++) {
         List<Fx> from = !mine.isEmpty() && rnd.nextBoolean() ? mine : BITWIG;
         Fx f = from.get(rnd.nextInt(from.size()));
         if (!used.contains(f.category) || attempt > 8) {
            return f;
         }
      }
      return BITWIG.get(rnd.nextInt(BITWIG.size()));
   }
}
