package io.github.noctaur.mutation;

import bitwig.obf.HhZ;   // a device's kind: note to note (a note effect), note to audio (an instrument)...
import bitwig.obf.iJW;   // Bitwig's application (its device definitions)

import com.bitwig.flt.document.core.master.device.AxS;   // one of Bitwig's devices
import com.bitwig.flt.document.core.master.device.SaG;   // a Bitwig device's definition

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Bitwig's own note effects, found in the installed Bitwig rather than listed by hand: every device Bitwig knows
 * (its table of device IDs) is looked up in its device definitions, and the note-to-note ones are kept with their
 * names. So a later Bitwig's new note effects are picked up too. Built once, the first time it's needed.
 */
final class Catalog {
   private Catalog() {
   }

   record Dev(UUID uuid, String name, int tier) {
      @Override
      public String toString() {
         return name + " [note effect]";
      }
   }

   private static volatile List<Dev> noteEffects;

   /**
    * How far a note effect goes: 1 gentle (timing, velocity, length), 2 more (strums, repeats, harmonies), 3 a new
    * part (arpeggios, chords from single notes). Tonal ones (that change the notes played) are marked by name.
    */
   private static final Pattern TIER1 = Pattern.compile("(?i)humanize|randomize|note length|velocity curve|note delay|dribble");
   private static final Pattern TIER2 = Pattern.compile("(?i)strum|note repeats|note echo|ricochet|stepwise");
   private static final Pattern TIER3 = Pattern.compile("(?i)arpeggiator|multi-?note|harmonize|transpose map|note transpose");
   /** Note effects that change which notes play (left out when the mutation keeps the tone). */
   private static final Pattern TONAL = Pattern.compile("(?i)harmonize|transpose|micro-?pitch|multi-?note");

   static List<Dev> noteEffects() {
      List<Dev> n = noteEffects;
      if (n == null) {
         n = build();
         noteEffects = n;
      }
      return n;
   }

   static boolean tonal(Dev d) {
      return TONAL.matcher(d.name()).find();
   }

   /** A note effect for this amount (tier 1 at Light, up to 3 at Strong and Wild), or null. */
   static Dev pick(Random rnd, int maxTier, boolean keepTone) {
      List<Dev> ok = new ArrayList<>();
      for (Dev d : noteEffects()) {
         if (d.tier() <= maxTier && !(keepTone && tonal(d))) {
            ok.add(d);
         }
      }
      return ok.isEmpty() ? null : ok.get(rnd.nextInt(ok.size()));
   }

   private static List<Dev> build() {
      long t0 = System.nanoTime();
      List<Dev> out = new ArrayList<>();
      List<String> other = new ArrayList<>();
      int ids = 0, defined = 0;
      try {
         for (Field f : com.bitwig.flt.packaging.core.Wkj.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) || f.getType() != UUID.class) {
               continue;
            }
            UUID u;
            try {
               f.setAccessible(true);
               u = (UUID) f.get(null);
            } catch (Throwable t) {
               continue;
            }
            if (u == null) {
               continue;
            }
            ids++;
            try {
               SaG def = iJW.wGc().cfM(u);
               if (def == null) {
                  continue;
               }
               defined++;
               HhZ type = def.cM_();
               if (type != HhZ.MRY) {   // note to note
                  continue;
               }
               AxS device = AxS.TMF(u);
               String name = device == null ? null : device.Ai();
               if (name == null || name.isBlank()) {
                  continue;
               }
               int tier = TIER1.matcher(name).find() ? 1 : TIER2.matcher(name).find() ? 2 : TIER3.matcher(name).find() ? 3 : 0;
               if (tier == 0) {
                  other.add(name);   // routing, filters, MIDI, latches...: not added by a mutation
                  continue;
               }
               out.add(new Dev(u, name, tier));
            } catch (Throwable t) {
               // not a device definition Bitwig can load: skip it
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: could not list Bitwig's note effects", t);
      }
      List<String> names = new ArrayList<>();
      for (Dev d : out) {
         names.add(d.name() + " (" + d.tier() + ")");
      }
      Mutation.log("Track mutation: " + out.size() + " note effects to choose from: " + String.join(", ", names)
         + (other.isEmpty() ? "" : "; left out: " + String.join(", ", other)) + " (" + ids + " device IDs, " + defined
         + " definitions, " + (System.nanoTime() - t0) / 1_000_000 + " ms)", null);
      return out;
   }

   static String lower(String s) {
      return s == null ? "" : s.toLowerCase(Locale.ROOT);
   }
}
