# Track Mutation

Part of **NocTweaks** by noctaur. Experimental.

Right-click a track > **Mutate Track** to make a new variation of the track: its header in the arranger, the
mixer, or the track header on the left of the device panel. The track is copied just below the original and
the copy is mutated, so the original is never changed.

- **Light** keeps it close to the original, **Medium** and **Strong** go further, and **Wild** leaves traces
  of the original but makes its own sound.
- **Repeat Last Mutation** makes another with the last amount (and a new seed).
- Select several tracks to mutate each of them. A mutation is one undo step after the copy.

### Options

The checkboxes under the amounts choose what a mutation may do. They're kept between sessions.

- **Change Settings** (on): nudges the settings of every device on the copy, Bitwig's devices and your
  plug-ins alike (VST2, VST3, CLAP), inside chains and layers too. Output levels, bypass and MIDI CC are
  left alone.
- **Keep the Tone** (on): pitch, tuning, transpose and octave settings stay, and new devices that shift
  pitch (Pitch Shifter, Freq Shifter, Ring-Mod, harmonizing note effects) are left out.
- **Add Effects** (on): Medium sometimes adds an effect at the end of the chain, Strong one, Wild one or two.
- **Replace Effects**: swaps some of the track's effects (Bitwig's, and plug-ins Bitwig has scanned) for
  others of the same kind: a delay for another delay.
- **Add Note Effects** (instrument tracks): adds a note effect before the instrument. Light picks timing and
  feel (Humanize, Note Length...), Medium adds strums and repeats, Strong and Wild arpeggios and chords. The
  list comes from the installed Bitwig, so new note effects are picked up.
- **Add Glitch and Stutter**: adds a glitch, stutter, gate, granular or lo-fi effect: a glitch plug-in you
  have (Infiltrator, Glitch, Effectrix, ShaperBox, Gross Beat, Stutter Edit, Fracture, Portal, RC-20 and many
  more are recognised), one of your mutation presets, or a kit made from Bitwig's devices (a gate from
  Tremolo, buffer repeats from Delay-1, crushing from Bit-8...). On instrument tracks it's sometimes Note
  Repeats.
- **Use Bitwig's Devices**, **Use My Plug-ins**, **Use My Mutation Presets**: where new devices come from.

### Mutation presets

Save any preset of a Bitwig device (an FX Grid patch, a Chain of effects...) as a `.bwpreset` into
`%LOCALAPPDATA%\NocTweaks\Track Mutation\Presets`, or anywhere in your Bitwig library with "mutation" in its
name or folder, and mutations can add it. Words in its name give it a kind: "Glitch", "Stutter", "Gate",
"Granular" or "Lo-fi" make it a glitch effect; "Delay", "Reverb", "Filter"... the others.

## Limits (this draft)

- Stepped settings (filter types, waveforms and so on) aren't changed yet, only knobs and on/off switches.
- No modulators (LFOs and so on) or layers yet; presets aren't swapped yet.
- It doesn't listen to the result yet: "similarity" is set by the amount and Keep the Tone.
- A plug-in's settings are the ones Bitwig shows for it; a plug-in that reports few to Bitwig changes little.
- Plug-in presets (.bwpreset of a plug-in) aren't used as mutation presets yet, only presets of Bitwig's devices.

## Bitwig versions

Built against Bitwig 6.1.4, so Patchbay can run it on 6.0 to 6.1.7 on Windows, macOS and Linux.
