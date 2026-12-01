package io.github.noctaur.mutation;

import bitwig.obf.big; // a track selection menu's selection (its UNj().FzB() are the tracks)

import bml.actions.ActionContext;
import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import bml.actions.Submenu;

import com.bitwig.flt.document.core.iface.WSA; // a track

import java.util.List;

/**
 * Puts Mutate Track in every track right-click menu (the arranger's track headers, the mixer, the device panel's
 * track header...) through Patchbay's Actions and Menus framework. The framework makes the submenu and its last
 * row, Repeat Last Mutation; the amounts and the option checkboxes are added by MutationHooks when the submenu
 * is made, since the framework has no checkbox rows.
 */
public final class MutationActions implements ActionProvider {
   static final String LABEL = "Mutate Track";
   private static final String P = "noctweaks_track_mutation_";

   /** The tracks of the track menu being built (noted when the framework asks whether to show its row). */
   private static volatile List<WSA> current = List.of();

   public MutationActions() {
   }

   static List<WSA> current() {
      return current;
   }

   @Override
   public void declare(Actions actions) {
      Submenu mutate = actions.submenu("mutate", LABEL).in(Menu.selection("track"));
      mutate.action(P + "repeat", "Repeat Last Mutation")
            .menuOnly()
            .visibleWhen(c -> {
               List<WSA> t = tracks(c);
               current = t;
               return !t.isEmpty();
            })
            .onRun(c -> Mutate.start(tracks(c), Mutate.last()));
   }

   private static List<WSA> tracks(ActionContext c) {
      Object s = c == null ? null : c.selection();
      return s instanceof big b ? Mutate.selected(b) : List.of();
   }
}
