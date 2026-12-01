package io.github.noctaur.mutation;

import bitwig.obf.dKW;   // a menu
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.Return;

/**
 * The one hook of Track Mutation: fills the Mutate Track submenu with real checkbox rows. The submenu itself is
 * placed in Bitwig's track menus by the Actions and Menus framework (see MutationActions), which can't make
 * checkbox rows; when the framework makes the submenu, this adds the amounts and options to it, and the
 * framework then adds its own row (Repeat Last Mutation) below them.
 */
public final class MutationHooks {
   private MutationHooks() {
   }

   private static final ThreadLocal<String> LABEL = new ThreadLocal<>();

   /** dKW.Hnt(label): a submenu row and the menu it opens. The label is noted here, used at the return. */
   @Hook(target = dKW.class, method = "Hnt(Ljava/lang/String;)LdKW;", at = At.ENTRY, id = "mutate-submenu-label")
   public static void submenuLabel(@Arg(0) String label) {
      LABEL.set(label);
   }

   @Hook(target = dKW.class, method = "Hnt(Ljava/lang/String;)LdKW;", at = At.WRAP_RETURN, id = "mutate-submenu")
   public static dKW submenu(@Return dKW sub) {
      String label = LABEL.get();
      LABEL.remove();
      try {
         if (sub != null && MutationActions.LABEL.equals(label)) {
            MutationMenu.fill(sub);
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: menu", t);
      }
      return sub;
   }
}
