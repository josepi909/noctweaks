# Track Mutation

Part of **NocTweaks** by noctaur. Experimental.

Right-click a track > **Mutate Track** to make a new variation of the track: its header in the arranger, the
mixer, or the track header on the left of the device panel. The track is copied just below the original and
the copy is mutated, so the original is never changed.

- **Light** keeps it close to the original, **Medium** and **Strong** go further, and **Wild** leaves traces
  of the original but makes its own sound.
- Every device on the track is mutated: Bitwig's devices and your plug-ins alike (VST2, VST3, CLAP), and the
  devices inside chains and layers. Output levels, bypass, tuning and MIDI CC settings are left alone.
- **Options** holds two settings, each shown as On or Off; choose one to switch it.
- **Add New Effects** (on by default): Medium sometimes adds an effect at the end of the chain, Strong adds
  one, Wild one or two. They come from Bitwig's own effects and, with **Use My Plug-ins for New Effects**, the
  audio-effect plug-ins Bitwig has scanned. A new effect's mix starts part way where it has one.
- Select several tracks to mutate each of them.
- The mutation is one undo step (after the copy).

## Needs

- Patchbay's **Framework: Actions and Menus** (it puts Mutate Track in Bitwig's track menus).

## Limits (this first draft)

- Stepped settings (filter types, waveforms and so on) aren't changed yet, only knobs and on/off switches.
- Effects are only added, never swapped; presets aren't swapped yet.
- It doesn't listen to the result yet: "similarity" is set by the amount only.
- A plug-in's settings are the ones Bitwig shows for it; a plug-in that reports few to Bitwig changes little.

## Bitwig versions

Built against Bitwig 6.1.4, so Patchbay can run it on 6.0 to 6.1.7 on Windows, macOS and Linux.
