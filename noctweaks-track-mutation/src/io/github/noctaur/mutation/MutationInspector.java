package io.github.noctaur.mutation;

import bml.inspector.BlockContext;
import bml.inspector.Blocks;
import bml.inspector.Context;
import bml.inspector.InspectorProvider;
import bml.inspector.Rows;

import java.util.ArrayList;
import java.util.List;

/**
 * Track Mutation's block in the Track Inspector: the same options as the Mutate Track menu's checkboxes, as
 * Off/On rows that can be changed one after another (a menu closes on every click), and what the last mutation
 * did.
 */
public final class MutationInspector implements InspectorProvider {
   private static final String[] OFF_ON = { "Off", "On" };

   public MutationInspector() {
   }

   @Override
   public void declare(Blocks blocks) {
      blocks.block("mutation", "Track Mutation")
            .in(Context.TRACK)
            .bottom()
            .content(MutationInspector::rows);
   }

   private static Object rows(BlockContext c) {
      List<Object> rows = new ArrayList<>();
      for (MutationMenu.Option o : MutationMenu.ALL) {
         rows.add(Rows.choice(c, shortLabel(o), OFF_ON, () -> o.on() ? 1 : 0,
            i -> Mutation.setFlag(o.key(), i == 1)).row());
      }
      rows.add(Rows.text(c, "Last", () -> Mutate.lastSummary.isEmpty() ? "Right-click a track > Mutate Track" : Mutate.lastSummary));
      return Rows.column(rows.toArray());
   }

   private static String shortLabel(MutationMenu.Option o) {
      return switch (o.key()) {
         case "keep-tone" -> "Keep the Tone";
         case "note-effects" -> "Note Effects";
         case "glitch" -> "Glitch & Stutter";
         case "use-bitwig" -> "Bitwig Devices";
         case "use-plugins" -> "My Plug-ins";
         case "use-presets" -> "Presets";
         default -> o.label();
      };
   }
}
