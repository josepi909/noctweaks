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
 * Track Mutation's menu: Mutate Track in every track right-click menu (the arranger's track headers, the
 * mixer, the device panel's track header...), through Patchbay's Actions and Menus framework.
 *
 * <p>Mutate Track &gt; Options &gt; the two on/off settings; then Light, Medium, Strong and Wild (the framework
 * lists a submenu's submenus first, then its items alphabetically, which keeps the amounts in order).
 */
public final class MutationActions implements ActionProvider {
   private static final String P = "noctweaks_track_mutation_";
   private static final Menu TRACK = Menu.selection("track");

   public MutationActions() {
   }

   @Override
   public void declare(Actions actions) {
      Submenu mutate = actions.submenu("mutate", "Mutate Track").in(TRACK);
      Submenu options = mutate.submenu("options", "Options");
      toggle(options, Mutate.ADD_EFFECTS, "Add New Effects");
      toggle(options, Mutate.USE_PLUGINS, "Use My Plug-ins for New Effects");
      for (Mutate.Amount a : Mutate.Amount.values()) {
         mutate.action(P + a.name().toLowerCase(), a.label + (a.hint.isEmpty() ? "" : " (" + a.hint + ")"))
               .menuOnly()
               .visibleWhen(c -> !tracks(c).isEmpty())
               .onRun(c -> Mutate.start(tracks(c), a));
      }
   }

   /** An on/off setting as two rows, one shown at a time: "Name: On" turns it off, "Name: Off" turns it on. */
   private static void toggle(Submenu menu, String key, String label) {
      menu.action(P + key.replace('-', '_') + "_on", label + ": On")
          .menuOnly()
          .visibleWhen(c -> Mutation.flag(key, true))
          .onRun(c -> Mutation.setFlag(key, false));
      menu.action(P + key.replace('-', '_') + "_off", label + ": Off")
          .menuOnly()
          .visibleWhen(c -> !Mutation.flag(key, true))
          .onRun(c -> Mutation.setFlag(key, true));
   }

   private static List<WSA> tracks(ActionContext c) {
      Object s = c == null ? null : c.selection();
      return s instanceof big b ? Mutate.selected(b) : List.of();
   }
}
