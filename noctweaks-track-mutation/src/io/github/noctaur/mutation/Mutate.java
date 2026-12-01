package io.github.noctaur.mutation;

import bitwig.obf.AQw;   // a value a menu checkbox row shows and sets
import bitwig.obf.Fq;    // Bitwig's UI thread
import bitwig.obf.Opy;   // a numeric parameter of one of Bitwig's devices
import bitwig.obf.Qe;    // an on/off parameter
import bitwig.obf.aL;    // a parameter's range
import bitwig.obf.bDH;   // a parameter (any kind)
import bitwig.obf.big;   // a project's track view (header.UNj() is the track selection)
import bitwig.obf.dKW;   // a menu
import bitwig.obf.foz;   // a value listener
import bitwig.obf.iJW;   // Bitwig's application (folders)
import bitwig.obf.xJo;   // a channel: a track's mixer and devices
import bitwig.obf.zlI;   // makes a device from a browser item (as the browser does)

import com.bitwig.base.async.oRV;                          // "done" callback
import com.bitwig.flt.document.core.iface.WSA;              // a track
import com.bitwig.flt.document.core.iface.iYN;              // something with a name
import com.bitwig.flt.document.core.master.IbI;             // a browser item: a file and what it holds
import com.bitwig.flt.document.core.master.g2L;             // a project
import com.bitwig.flt.document.core.master.ruS;             // a project's (or group's) track list
import com.bitwig.flt.document.core.master.zwV;             // a track
import com.bitwig.flt.document.core.master.device.AxS;      // one of Bitwig's devices
import com.bitwig.flt.document.core.master.device.EBm;      // a plug-in parameter
import com.bitwig.flt.document.core.master.device.IPO;      // a list of devices or chains
import com.bitwig.flt.document.core.master.device.ISf;      // a device chain
import com.bitwig.flt.document.core.master.device.Oug;      // a Bitwig device (its parameters and parts)
import com.bitwig.flt.document.core.master.device.cEc;      // a plug-in device (its parameters)
import com.bitwig.flt.document.core.master.device.xJ;       // a nested chain (in a layer, a chain device...)
import com.bitwig.flt.document.core.master.device.xlG;      // a device

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Track Mutation: right-click a track header > Mutate Track > Light / Medium / Strong / Wild.
 *
 * <p>The track is copied (Bitwig's own track copy, plug-in states and all) just below the original, and the
 * copy is mutated; the original is never touched. A mutation:
 * <ul>
 * <li>nudges the settings of every device on the copy, Bitwig's devices and plug-ins alike (through Bitwig's
 *     own parameters, the ones it shows for each device), nested chains and layers too. How many settings move,
 *     and how far, depends on the amount; output levels, bypass, tuning, MIDI CC and unnamed plug-in slots are
 *     left alone;</li>
 * <li>can add new effects at the end of the copy's chain (Medium sometimes, Strong one, Wild one or two), from
 *     Bitwig's own effects and, if allowed, the audio-effect plug-ins Bitwig has scanned; a new effect's mix is
 *     set part way where it has one.</li>
 * </ul>
 * Every mutation has a seed, written to the log, and is one undo step after the copy.
 */
final class Mutate {
   private Mutate() {
   }

   /** How much a mutation changes. */
   enum Amount {
      LIGHT("Light", "close to the original", 0.35, 0.05, 0.00, 0.00, 0),
      MEDIUM("Medium", "", 0.55, 0.12, 0.04, 0.05, 1),
      STRONG("Strong", "", 0.75, 0.24, 0.12, 0.10, 1),
      WILD("Wild", "traces of the original", 0.95, 0.42, 0.25, 0.25, 2);

      final String label;
      final String hint;
      final double share;   // how many of the settings move
      final double spread;  // how far (a share of each setting's range)
      final double flip;    // chance an on/off setting switches
      final double jump;    // chance a setting jumps anywhere in its range
      final int effects;    // new effects at most

      Amount(String label, String hint, double share, double spread, double flip, double jump, int effects) {
         this.label = label;
         this.hint = hint;
         this.share = share;
         this.spread = spread;
         this.flip = flip;
         this.jump = jump;
         this.effects = effects;
      }
   }

   static final String ADD_EFFECTS = "add-effects";
   static final String USE_PLUGINS = "use-plugins";

   // ------------------------------------------------------------------ menu

   static void menu(dKW menu, big header) {
      List<WSA> tracks = selected(header);
      if (tracks.isEmpty()) {
         return;
      }
      menu.ELS();
      dKW sub = menu.Hnt(tracks.size() == 1 ? "Mutate Track" : "Mutate " + tracks.size() + " Tracks");
      for (Amount a : Amount.values()) {
         sub.cfM(a.label + (a.hint.isEmpty() ? "" : " (" + a.hint + ")"), () -> start(tracks, a));
      }
      sub.ELS();
      sub.cfM("Add New Effects", new Check(ADD_EFFECTS, true));
      sub.cfM("Use My Plug-ins for New Effects", new Check(USE_PLUGINS, true));
   }

   private static List<WSA> selected(big header) {
      List<WSA> out = new ArrayList<>();
      try {
         for (Object o : header.UNj().FzB()) {
            if (o instanceof WSA w) {
               out.add(w);
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: no track selection", t);
      }
      return out;
   }

   // ------------------------------------------------------------------ copy

   private static void start(List<WSA> tracks, Amount amount) {
      for (WSA track : tracks) {
         try {
            copy(track, amount, new Random().nextLong());
         } catch (Throwable t) {
            Mutation.log("Track mutation: could not start", t);
         }
      }
   }

   /** Copies the track just below itself, then mutates the copy. */
   private static void copy(WSA track, Amount amount, long seed) {
      g2L project = project(track);
      if (project == null) {
         Mutation.log("Track mutation: can't find the track's project", null);
         return;
      }
      Object[] place = find(project.spd(), track, 0);
      if (place == null) {
         Mutation.log("Track mutation: can't find where the track is", null);
         return;
      }
      ruS list = (ruS) place[0];
      int at = (Integer) place[1];
      Set<Object> before = snapshot(list);
      String name = name(track);
      Runnable then = () -> {
         Object copy = null;
         try {
            for (int i = 0; i < list.ugU(); i++) {
               Object t = list.FzB(i);
               if (!before.contains(t)) {
                  copy = t;
                  break;
               }
            }
         } catch (Throwable t) {
            Mutation.log("Track mutation: can't find the copy", t);
         }
         if (copy == null) {
            Mutation.log("Track mutation: the copy of " + name + " didn't arrive", null);
            return;
         }
         final Object made = copy;
         // let plug-ins in the copy load and report their parameters first
         later(1500, () -> mutate(made, project, list, name, amount, seed));
      };
      final boolean[] done = { false };
      Runnable once = () -> {
         synchronized (done) {
            if (done[0]) {
               return;
            }
            done[0] = true;
         }
         then.run();
      };
      list.cfM(new ArrayList<Object>(List.of(track)), at + 1, true, new oRV() {
         @Override
         public void cfM(Object result) {
            Fq.MRY(once);
         }

         @Override
         public void cfM(Exception e) {
            Mutation.log("Track mutation: copying " + name + " failed", e);
         }
      }, null);
      later(10000, once);   // in case the copy never reports back
      Mutation.log("Track mutation: copying " + name + " for a " + amount.label + " mutation (seed " + seed + ")", null);
   }

   private static void later(long ms, Runnable r) {
      new java.util.Timer(true).schedule(new java.util.TimerTask() {
         @Override
         public void run() {
            Fq.cfM(r);
         }
      }, ms);
   }

   // ------------------------------------------------------------------ mutate

   private static void mutate(Object copy, g2L project, ruS list, String name, Amount amount, long seed) {
      Random rnd = new Random(seed);
      int[] moved = { 0 }, seen = { 0 }, devices = { 0 };
      List<String> added = new ArrayList<>();
      NocUndo edit = new NocUndo();
      boolean began = false;
      try {
         began = edit.cfM(project, "Mutate Track");
      } catch (Throwable t) {
         Mutation.log("Track mutation: could not start an undo step", t);
      }
      try {
         rename(copy, list, name);
         xJo channel = channel(copy);
         ISf chain = channel == null ? null : channel.KAS();
         if (chain == null) {
            Mutation.log("Track mutation: the copy has no device chain (" + copy.getClass().getName() + ")", null);
            return;
         }
         // the devices already there
         Set<Object> walked = Collections.newSetFromMap(new IdentityHashMap<>());
         Set<String> categories = new HashSet<>();
         walk(chain, 0, walked, d -> {
            devices[0]++;
            categories.add(Pool.category(deviceName(d)));
            mutateDevice(d, amount, rnd, moved, seen);
         });
         // new effects at the end of the chain
         if (Mutation.flag(ADD_EFFECTS, true) && amount.effects > 0) {
            int n = amount == Amount.MEDIUM ? (rnd.nextDouble() < 0.5 ? 1 : 0)
               : amount == Amount.WILD ? 1 + rnd.nextInt(amount.effects) : amount.effects;
            boolean plugins = Mutation.flag(USE_PLUGINS, true);
            for (int i = 0; i < n; i++) {
               Pool.Fx fx = Pool.pick(rnd, plugins, categories);
               xlG d = make(fx, project);
               if (d == null) {
                  continue;
               }
               try {
                  chain.cfM(d, chain.HL().size());
                  categories.add(fx.category);
                  added.add(fx.toString());
                  newEffect(d, amount, rnd);
               } catch (Throwable t) {
                  Mutation.log("Track mutation: could not add " + fx, t);
               }
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: mutating " + name + " failed", t);
      } finally {
         if (began) {
            try {
               edit.MRY();
            } catch (Throwable t) {
               Mutation.log("Track mutation: could not finish the undo step", t);
            }
         }
      }
      Mutation.log("Track mutation: " + amount.label + " mutation of " + name + " (seed " + seed + "): " + moved[0] + " of "
         + seen[0] + " settings changed on " + devices[0] + " device(s)"
         + (added.isEmpty() ? "" : "; added " + String.join(", ", added)), null);
   }

   private interface DeviceVisitor {
      void visit(xlG device);
   }

   /** Every device in a chain, and in the chains and layers inside its devices. */
   private static void walk(Object o, int depth, Set<Object> walked, DeviceVisitor visit) {
      if (o == null || depth > 12 || !walked.add(o)) {
         return;
      }
      try {
         if (o instanceof xlG d) {
            visit.visit(d);
            if (d instanceof Oug n) {
               try {
                  for (Object part : new ArrayList<Object>(n.puu().E3())) {
                     walk(part, depth + 1, walked, visit);
                  }
               } catch (Throwable ignored) {
               }
            }
         } else if (o instanceof xJ nested) {
            walk(nested.KAS(), depth + 1, walked, visit);
         } else if (o instanceof IPO items) {   // a chain's devices, a layer device's chains
            for (Object x : new ArrayList<Object>(items.HL())) {
               walk(x, depth + 1, walked, visit);
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: walking " + o.getClass().getName(), t);
      }
   }

   /** A device's parameters: Bitwig's devices from their definition, plug-ins from what they report. */
   private static List<Object> parameters(xlG d) {
      try {
         if (d instanceof cEc plugin) {
            return new ArrayList<Object>(plugin.Mph().vpw());
         }
         if (d instanceof Oug bitwig) {
            return new ArrayList<Object>(bitwig.puu().SQN());
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: no parameters for " + deviceName(d), t);
      }
      return List.of();
   }

   private static void mutateDevice(xlG d, Amount amount, Random rnd, int[] moved, int[] seen) {
      for (Object p : parameters(d)) {
         if (!(p instanceof bDH param)) {
            continue;
         }
         String name = paramName(param);
         if (skip(name, amount)) {
            continue;
         }
         seen[0]++;
         if (rnd.nextDouble() >= amount.share) {
            continue;
         }
         try {
            if (move(param, amount, rnd)) {
               moved[0]++;
            }
         } catch (Throwable t) {
            // a parameter that can't be set: leave it
         }
      }
   }

   /** Moves one setting; true if it changed. */
   private static boolean move(bDH p, Amount amount, Random rnd) {
      if (p instanceof EBm plugin) {   // plug-in parameter, 0..1
         aL r = plugin.brP();
         double lo = r == null ? 0 : r.wGc(), hi = r == null ? 1 : r.qoU();
         double v = plugin.hUR();
         double n = next(v, lo, hi, amount, rnd);
         if (n != v) {
            plugin.Ucl(n);
            return true;
         }
         return false;
      }
      if (p instanceof Opy num) {      // Bitwig device parameter
         aL r = num.jHi();
         if (r == null) {
            return false;
         }
         double lo = r.wGc(), hi = r.qoU();
         if (!(hi > lo)) {
            return false;
         }
         double v = num.iCS();
         double n = next(v, lo, hi, amount, rnd);
         if (n != v) {
            num.d_(n);
            return true;
         }
         return false;
      }
      if (p instanceof Qe onOff) {     // on/off switch
         if (rnd.nextDouble() < amount.flip / Math.max(amount.share, 0.01)) {
            onOff.MRY(!onOff.Grk());
            return true;
         }
      }
      return false;   // stepped choices (filter types, waveforms...): not yet
   }

   private static double next(double v, double lo, double hi, Amount amount, Random rnd) {
      double span = hi - lo;
      double n;
      if (rnd.nextDouble() < amount.jump) {
         n = lo + rnd.nextDouble() * span;
      } else {
         n = v + rnd.nextGaussian() * amount.spread * span;
      }
      return Math.max(lo, Math.min(hi, n));
   }

   /** Settings a mutation leaves alone: levels and routing, tuning, MIDI CC slots, unnamed plug-in slots. */
   private static final Pattern NEVER = Pattern.compile(
      "(?i)(^$|^-+$|^#|^param(eter)?\\s*\\d+$|^p\\d+$|^\\d+$|bypass|^on$|^off$|enable|active|power|output|master|"
         + "main\\s*(vol|level|gain)|^vol(ume)?$|^level$|^gain$|out(put)?\\s*gain|program|preset|midi|^cc\\b|"
         + "\\bcc\\s*\\d|tun(e|ing)|transpose|octave|semi|coarse|fine|pitch\\s*bend|bend\\s*range|polyphon|voices|"
         + "unison\\s*voices|channel|solo|mute|oversampl|quality|latency|sidechain|input\\s*(select|source)|"
         + "learn|lock|link|sync|tempo|bpm|host|panic|reset|random|^ui\\b|zoom|page|tab|view|show)");

   private static boolean skip(String name, Amount amount) {
      return NEVER.matcher(name == null ? "" : name.trim()).find();
   }

   /** A new effect: its own settings mutated a little, its mix part way where it has one. */
   private static void newEffect(xlG d, Amount amount, Random rnd) {
      for (Object p : parameters(d)) {
         if (!(p instanceof bDH param)) {
            continue;
         }
         String name = paramName(param).toLowerCase(Locale.ROOT);
         try {
            if (name.equals("mix") || name.contains("dry/wet") || name.equals("wet") || name.contains("dry wet")) {
               set(param, 0.2 + rnd.nextDouble() * (amount == Amount.WILD ? 0.6 : 0.35));
            } else if (!skip(name, amount) && rnd.nextDouble() < amount.share) {
               move(param, amount, rnd);
            }
         } catch (Throwable ignored) {
         }
      }
   }

   /** Sets a setting to a share of its range. */
   private static void set(bDH p, double share) {
      if (p instanceof EBm plugin) {
         aL r = plugin.brP();
         double lo = r == null ? 0 : r.wGc(), hi = r == null ? 1 : r.qoU();
         plugin.Ucl(lo + share * (hi - lo));
      } else if (p instanceof Opy num && num.jHi() != null) {
         aL r = num.jHi();
         num.d_(r.wGc() + share * (r.qoU() - r.wGc()));
      }
   }

   // ------------------------------------------------------------------ new devices

   private static xlG make(Pool.Fx fx, g2L project) {
      try {
         if (!fx.plugin()) {
            return AxS.lYc(fx.uuid);   // Bitwig's device, with its default preset as the browser loads it
         }
         com.bitwig.flt.library.metadata.master.iyP file = (com.bitwig.flt.library.metadata.master.iyP) fx.file;
         IbI where = new IbI(file.ii_(), file, null);
         File folder = null;
         try {
            folder = project.iHb().cfM();   // the project's folder (plug-in states go beside it)
         } catch (Throwable ignored) {
         }
         if (folder == null) {
            folder = iJW.fFs();
         }
         return zlI.cfM(fx.item, where, folder, false, false);
      } catch (Throwable t) {
         Mutation.log("Track mutation: could not make " + fx, t);
         return null;
      }
   }

   // ------------------------------------------------------------------ tracks

   private static g2L project(Object track) {
      try {
         Object d = ((WSA) track).apV();
         return d instanceof g2L g ? g : null;
      } catch (Throwable t) {
         return null;
      }
   }

   /** The list holding the track and its place in it: the project's top level or a group, at any depth. */
   private static Object[] find(ruS list, Object track, int depth) {
      if (list == null || depth > 16) {
         return null;
      }
      try {
         int i = list.FzB((WSA) track);
         if (i >= 0) {
            return new Object[] { list, i };
         }
         for (int k = 0; k < list.ugU(); k++) {
            Object t = list.FzB(k);
            if (t instanceof ruS group) {
               Object[] r = find(group, track, depth + 1);
               if (r != null) {
                  return r;
               }
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: looking for the track", t);
      }
      return null;
   }

   private static Set<Object> snapshot(ruS list) {
      Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<>());
      try {
         for (int i = 0; i < list.ugU(); i++) {
            s.add(list.FzB(i));
         }
      } catch (Throwable ignored) {
      }
      return s;
   }

   private static xJo channel(Object track) {
      try {
         if (track instanceof xJo x) {
            return x;
         }
         if (track instanceof zwV z) {
            return z.JJY();
         }
      } catch (Throwable ignored) {
      }
      return null;
   }

   /** "Name Mutation 1", "Name Mutation 2"... the first number not already in the list. */
   private static void rename(Object copy, ruS list, String name) {
      try {
         Set<String> names = new HashSet<>();
         for (int i = 0; i < list.ugU(); i++) {
            names.add(name(list.FzB(i)));
         }
         String base = name.replaceAll("\\s+Mutation\\s+\\d+$", "");
         int n = 1;
         while (names.contains(base + " Mutation " + n)) {
            n++;
         }
         xJo c = channel(copy);
         if (c != null) {
            c.d_(base + " Mutation " + n);
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: could not name the copy", t);
      }
   }

   static String name(Object track) {
      try {
         String n = ((iYN) track).cb_();
         return n == null || n.isBlank() ? "Track" : n;
      } catch (Throwable t) {
         return "Track";
      }
   }

   private static String deviceName(xlG d) {
      try {
         String n = d.Ai();
         return n == null ? "" : n;
      } catch (Throwable t) {
         return "";
      }
   }

   private static String paramName(bDH p) {
      try {
         String n = p.BDm();
         return n == null ? "" : n;
      } catch (Throwable t) {
         return "";
      }
   }

   // ------------------------------------------------------------------ menu checkboxes

   /** A menu checkbox row for a saved on/off setting (observable, so the row follows it). */
   private static final class Check implements AQw {
      private final String key;
      private final boolean def;
      private final List<foz> listeners = new CopyOnWriteArrayList<>();

      Check(String key, boolean def) {
         this.key = key;
         this.def = def;
      }

      @Override
      public boolean getBoolValue() {
         return Mutation.flag(key, def);
      }

      @Override
      public void setBoolValue(boolean b) {
         Mutation.setFlag(key, b);
         for (foz l : listeners) {
            try {
               l.eventOccurred(this);
            } catch (Throwable t) {
               Mutation.log("Track mutation: menu", t);
            }
         }
      }

      @Override
      public Object getValue() {
         return getBoolValue();
      }

      @Override
      public boolean isSettable() {
         return true;
      }

      @Override
      public void setValue(Object v) {
         if (v instanceof Boolean b) {
            setBoolValue(b);
         }
      }

      @Override
      public boolean isObservable() {
         return true;
      }

      @Override
      public void addListener(foz l) {
         if (l != null) {
            listeners.add(l);
         }
      }

      @Override
      public void removeListener(foz l) {
         listeners.remove(l);
      }
   }
}
