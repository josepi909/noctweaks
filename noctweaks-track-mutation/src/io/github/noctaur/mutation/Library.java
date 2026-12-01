package io.github.noctaur.mutation;

import bitwig.obf.iJW;   // Bitwig's application (folders)

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bitwig's presets on this computer: the installed sound packages, the library folders and NocTweaks' own mutation
 * folder. Each preset's header says which device it is for (name, ID, kind, maker, category), so the mod knows
 * what every preset is without loading it. Read once in the background, a few seconds after the first menu.
 *
 * <p>The headers also give the IDs of Bitwig's devices, note effects among them, which is how the mod finds
 * note effects in the installed Bitwig.
 */
final class Library {
   private Library() {
   }

   record Preset(File file, String name, String device, UUID deviceId, String type, String creator, String category,
      boolean own) {
      boolean bitwig() {
         return "bitwig".equalsIgnoreCase(creator);
      }
   }

   /** One of Bitwig's devices seen in a preset header. */
   record Device(String name, UUID id, String type) {
   }

   private static volatile List<Preset> presets;
   private static volatile Map<String, Device> devices = Map.of();
   private static volatile boolean started;

   /** Starts reading the presets in the background (once). */
   static void start() {
      if (started) {
         return;
      }
      started = true;
      Map<String, Object[]> cached = loadCache();   // last session's list: ready at once, refreshed below
      List<File> roots = roots();   // Bitwig's folders, asked on the UI thread
      Thread t = new Thread(() -> {
         try {
            scan(roots, cached);
         } catch (Throwable e) {
            Mutation.log("Track mutation: reading presets", e);
            presets = List.of();
         }
      }, "Track Mutation presets");
      t.setDaemon(true);
      t.setPriority(Thread.MIN_PRIORITY);
      t.start();
   }

   /** The presets read so far: empty until the background read is done. */
   static List<Preset> presets() {
      List<Preset> p = presets;
      return p == null ? List.of() : p;
   }

   static boolean ready() {
      return presets != null;
   }

   /** One of Bitwig's devices by name (as presets name it), or null if no preset of it was found. */
   static Device device(String name) {
      return devices.get(name.toLowerCase(Locale.ROOT));
   }

   static List<Device> devices(String type) {
      List<Device> out = new ArrayList<>();
      for (Device d : devices.values()) {
         if (d.type().equals(type)) {
            out.add(d);
         }
      }
      return out;
   }

   /** The presets of one of Bitwig's devices. */
   static List<Preset> presetsOf(String device) {
      List<Preset> out = new ArrayList<>();
      for (Preset p : presets()) {
         if (p.bitwig() && p.device().equalsIgnoreCase(device)) {
            out.add(p);
         }
      }
      return out;
   }

   static File ownFolder() {
      String base = System.getenv("LOCALAPPDATA");
      File root = base == null ? new File(System.getProperty("user.home"), ".noctweaks") : new File(base, "NocTweaks");
      return new File(root, "Track Mutation" + File.separator + "Presets");
   }

   // ------------------------------------------------------------------ where to look

   private interface Folder {
      File get() throws Throwable;
   }

   private static List<File> roots() {
      Set<File> out = new LinkedHashSet<>();
      File own = ownFolder();
      try {
         own.mkdirs();
      } catch (Throwable ignored) {
      }
      out.add(own);
      out.addAll(fromSettings());
      for (Folder g : new Folder[] { iJW::Nnn, iJW::dvk, iJW::fFs }) {
         add(out, g);
      }
      String home = System.getProperty("user.home");
      out.add(new File(home, "Documents" + File.separator + "Bitwig Studio"));
      try {
         File install = new File(System.getProperty("java.home")).getParentFile();
         if (install != null) {
            out.add(new File(install, "Library"));
         }
      } catch (Throwable ignored) {
      }
      List<File> roots = new ArrayList<>();
      for (File f : out) {
         if (f != null && f.isDirectory()) {
            roots.add(f.getAbsoluteFile());
         }
      }
      return roots;
   }

   private static final Pattern PATH = Pattern.compile("[A-Za-z]:\\\\[^\\x00-\\x1f\"*?<>|]+");

   /**
    * The folders Bitwig's settings name with "Bitwig" in their path: the library ("My Library"), where sound
    * packages are installed (which can be anywhere), and the like. Bitwig keeps its settings in one file per
    * version; the newest is read.
    */
   private static List<File> fromSettings() {
      List<File> out = new ArrayList<>();
      try {
         String base = System.getenv("LOCALAPPDATA");
         File dir = base == null ? null : new File(base, "Bitwig Studio" + File.separator + "prefs");
         File[] files = dir == null ? null : dir.listFiles((d, n) -> n.endsWith(".prefs"));
         if (files == null || files.length == 0) {
            return out;
         }
         File newest = files[0];
         for (File f : files) {
            if (f.lastModified() > newest.lastModified()) {
               newest = f;
            }
         }
         byte[] b = java.nio.file.Files.readAllBytes(newest.toPath());
         StringBuilder run = new StringBuilder();
         Set<String> seen = new LinkedHashSet<>();
         for (int i = 0; i <= b.length; i++) {
            int c = i < b.length ? b[i] & 0xFF : 0;
            if (c >= 0x20 && c != 0x7F) {
               run.append((char) c);
               continue;
            }
            if (run.length() > 3) {
               Matcher m = PATH.matcher(run);
               while (m.find()) {
                  seen.add(m.group().trim());
               }
            }
            run.setLength(0);
         }
         for (String p : seen) {
            String low = p.toLowerCase(Locale.ROOT);
            if (!low.contains("bitwig") || low.contains("project") || low.contains("controllerscripts")
               || low.endsWith(".bwproject") || low.endsWith(".properties")) {
               continue;
            }
            File f = new File(p);
            if (f.isDirectory()) {
               out.add(f);
            }
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: reading Bitwig's settings for its folders", t);
      }
      return out;
   }

   private static void add(Set<File> out, Folder f) {
      try {
         File d = f.get();
         if (d != null) {
            out.add(d);
         }
      } catch (Throwable ignored) {
      }
   }

   /** Folders not worth walking: samples, recordings, caches, projects and the like. */
   private static final Pattern SKIP = Pattern.compile("(?i)^(\\..*|samples?|recordings?|audio|bounce.*|cache.*|tmp|temp|"
      + "projects?|undo-history|telemetry.*|plugin-states|crash.*|index|node_modules|\\$recycle\\.bin|windows|program files.*)$");

   // ------------------------------------------------------------------ cache

   private static File cacheFile() {
      return new File(ownFolder().getParentFile(), "presets-index.tsv");
   }

   /**
    * The presets found last time (path, size and date, then the header's fields), so a new session has them at once
    * while the folders are walked again, and unchanged presets aren't read again.
    */
   private static Map<String, Object[]> loadCache() {
      Map<String, Object[]> out = new HashMap<>();
      File f = cacheFile();
      if (!f.isFile()) {
         return out;
      }
      List<Preset> ps = new ArrayList<>();
      Map<String, Device> devs = new HashMap<>();
      try {
         for (String line : java.nio.file.Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
            String[] x = line.split("\t", -1);
            if (x.length < 10) {
               continue;
            }
            UUID id = null;
            try {
               id = x[5].isEmpty() ? null : UUID.fromString(x[5]);
            } catch (Throwable ignored) {
            }
            Preset p = new Preset(new File(x[0]), x[3], x[4], id, x[6], x[7], x[8], Boolean.parseBoolean(x[9]));
            out.put(x[0].toLowerCase(Locale.ROOT), new Object[] { Long.parseLong(x[1]), Long.parseLong(x[2]), p });
            ps.add(p);
            if (id != null && p.bitwig() && !p.device().isBlank()) {
               devs.putIfAbsent(p.device().toLowerCase(Locale.ROOT), new Device(p.device(), id, p.type()));
            }
         }
         devices = Collections.unmodifiableMap(devs);
         presets = List.copyOf(ps);
         Mutation.log("Track mutation: " + ps.size() + " presets from last time; looking for new ones in the background", null);
      } catch (Throwable t) {
         Mutation.log("Track mutation: reading " + f, t);
      }
      return out;
   }

   private static void saveCache(List<Preset> ps) {
      StringBuilder b = new StringBuilder();
      for (Preset p : ps) {
         File f = p.file();
         b.append(clean(f.getAbsolutePath())).append('\t').append(f.length()).append('\t').append(f.lastModified()).append('\t')
          .append(clean(p.name())).append('\t').append(clean(p.device())).append('\t')
          .append(p.deviceId() == null ? "" : p.deviceId().toString()).append('\t').append(clean(p.type())).append('\t')
          .append(clean(p.creator())).append('\t').append(clean(p.category())).append('\t').append(p.own()).append('\n');
      }
      try {
         File f = cacheFile();
         f.getParentFile().mkdirs();
         java.nio.file.Files.writeString(f.toPath(), b.toString(), StandardCharsets.UTF_8);
      } catch (Throwable t) {
         Mutation.log("Track mutation: saving the preset list", t);
      }
   }

   private static String clean(String s) {
      return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
   }

   private static void scan(List<File> roots, Map<String, Object[]> cached) {
      long t0 = System.nanoTime();
      Map<String, Preset> byPath = new LinkedHashMap<>();
      Map<String, Device> devs = new HashMap<>();
      File own = ownFolder().getAbsoluteFile();
      int visited = 0, read = 0;
      Set<String> walked = new java.util.HashSet<>();
      for (File root : roots) {
         boolean mine = root.equals(own);
         Deque<Object[]> work = new ArrayDeque<>();
         work.push(new Object[] { root, 0 });
         while (!work.isEmpty() && visited < 200_000) {
            Object[] w = work.pop();
            File dir = (File) w[0];
            int depth = (Integer) w[1];
            String key = dir.getAbsolutePath().toLowerCase(Locale.ROOT);
            if (!walked.add(key)) {
               continue;   // a folder two roots share
            }
            File[] kids = dir.listFiles();
            if (kids == null) {
               continue;
            }
            for (File k : kids) {
               visited++;
               String name = k.getName();
               if (k.isDirectory()) {
                  if (depth < 10 && !SKIP.matcher(name).matches()) {
                     work.push(new Object[] { k, depth + 1 });
                  }
               } else if (name.toLowerCase(Locale.ROOT).endsWith(".bwpreset")) {
                  String low = k.getAbsolutePath().toLowerCase(Locale.ROOT);
                  if (byPath.containsKey(low)) {
                     continue;
                  }
                  Object[] c = cached.get(low);
                  if (c != null && (Long) c[0] == k.length() && (Long) c[1] == k.lastModified()) {
                     Preset p = (Preset) c[2];   // unchanged since last time: not read again
                     byPath.put(low, p);
                     if (p.deviceId() != null && p.bitwig() && !p.device().isBlank()) {
                        devs.putIfAbsent(p.device().toLowerCase(Locale.ROOT), new Device(p.device(), p.deviceId(), p.type()));
                     }
                     continue;
                  }
                  Map<String, String> meta = header(k);
                  read++;
                  if (meta == null) {
                     continue;
                  }
                  String device = meta.getOrDefault("device_name", "");
                  String type = meta.getOrDefault("device_type", "");
                  String creator = meta.getOrDefault("device_creator", "");
                  UUID id = null;
                  try {
                     String s = meta.get("device_id");
                     id = s == null || s.isBlank() ? null : UUID.fromString(s.trim());
                  } catch (Throwable ignored) {
                  }
                  String title = name.replaceAll("(?i)\\.bwpreset$", "");
                  boolean flagged = mine || low.contains("mutation");
                  byPath.put(low, new Preset(k, title, device, id, type, creator,
                     meta.getOrDefault("device_category", ""), flagged));
                  if (id != null && "bitwig".equalsIgnoreCase(creator) && !device.isBlank()) {
                     devs.putIfAbsent(device.toLowerCase(Locale.ROOT), new Device(device, id, type));
                  }
               }
            }
         }
      }
      devices = Collections.unmodifiableMap(devs);
      presets = List.copyOf(byPath.values());
      Pool.presetsChanged();
      saveCache(presets);
      int bitwigAudio = 0, own2 = 0;
      for (Preset p : presets) {
         if (p.bitwig() && "audio_to_audio".equals(p.type())) {
            bitwigAudio++;
         }
         if (p.own()) {
            own2++;
         }
      }
      List<String> notes = new ArrayList<>();
      for (Device d : devs.values()) {
         if (d.type().equals("note_to_note")) {
            notes.add(d.name());
         }
      }
      Collections.sort(notes);
      List<String> where = new ArrayList<>();
      for (File r : roots) {
         where.add(r.getPath());
      }
      Mutation.log("Track mutation: " + presets.size() + " presets read (" + bitwigAudio + " of Bitwig's audio effects, "
         + own2 + " mutation presets), " + devs.size() + " of Bitwig's devices known, note effects: "
         + String.join(", ", notes) + "; " + visited + " files looked at in " + (System.nanoTime() - t0) / 1_000_000
         + " ms (" + read + " read, the rest unchanged since last time) in " + String.join(" | ", where), null);
   }

   // ------------------------------------------------------------------ preset headers

   private static final Set<String> KEYS = Set.of("device_id", "device_name", "device_type", "device_creator",
      "device_category", "preset_category", "tags", "creator", "comment", "branch", "application_version_name",
      "referenced_device_ids", "referenced_modulator_ids", "referenced_module_ids", "referenced_packaged_file_ids",
      "revision_id", "revision_no", "type", "meta");
   private static final Pattern UUID_RE = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

   /**
    * The header of a .bwpreset: its "meta" block of keys and values, which Bitwig writes as plain text before the
    * preset itself. Null if the file isn't a Bitwig preset.
    */
   static Map<String, String> header(File f) {
      byte[] b = new byte[3072];
      int n;
      try (InputStream in = new FileInputStream(f)) {
         n = in.readNBytes(b, 0, b.length);
      } catch (Throwable t) {
         return null;
      }
      if (n < 8 || b[0] != 'B' || b[1] != 't' || b[2] != 'W' || b[3] != 'g') {
         return null;
      }
      List<String> tokens = new ArrayList<>();
      int start = -1;
      for (int i = 0; i <= n; i++) {
         boolean printable = i < n && (b[i] & 0xFF) >= 0x20 && b[i] != 0x7F;
         if (printable && start < 0) {
            start = i;
         } else if (!printable && start >= 0) {
            int from = start, len = i - start;
            if (len >= 2 && (b[from] & 0xFF) == len - 1) {
               from++;   // a length that happens to be a printable character
               len--;
            }
            tokens.add(new String(b, from, len, StandardCharsets.UTF_8).trim());
            start = -1;
         }
      }
      Map<String, String> meta = new HashMap<>();
      for (int i = 0; i < tokens.size(); i++) {
         String k = tokens.get(i);
         if (!KEYS.contains(k) || meta.containsKey(k)) {
            continue;
         }
         String v = i + 1 < tokens.size() ? tokens.get(i + 1) : "";
         if (KEYS.contains(v)) {
            v = "";
         }
         if (k.equals("device_id")) {
            Matcher m = UUID_RE.matcher(v);
            v = m.find() ? m.group() : "";
         }
         meta.put(k, v);
         if (k.equals("type")) {
            break;   // the end of the header
         }
      }
      return meta;
   }
}
