package io.github.noctaur.mutation;

import bitwig.obf.big;   // a project's track view (header.UNj() is the track selection)
import bitwig.obf.bmy;   // makes the track header's right-click menu
import bitwig.obf.dKW;   // a menu
import bitwig.obf.dve;   // a widget
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;

/** The hooks of Track Mutation: just the track header's right-click menu. The work is in Mutate. */
public final class MutationHooks {
   private MutationHooks() {
   }

   private static final ThreadLocal<Object[]> ARGS = new ThreadLocal<>();

   /** bmy.cfM(menu, owner, header, kbG): the track header right-click menu. */
   @Hook(target = bmy.class, method = "cfM(LdKW;Ldve;Lbig;LkbG;)V", at = At.ENTRY, id = "mutate-menu-args")
   public static void trackMenuArgs(@Arg(0) dKW menu, @Arg(1) dve owner, @Arg(2) big header) {
      ARGS.set(new Object[] { menu, owner, header });
   }

   @Hook(target = bmy.class, method = "cfM(LdKW;Ldve;Lbig;LkbG;)V", at = At.BEFORE_RETURN, id = "mutate-menu")
   public static void trackMenu() {
      Object[] a = ARGS.get();
      ARGS.remove();
      try {
         if (a != null) {
            Mutate.menu((dKW) a[0], (big) a[2]);
         }
      } catch (Throwable t) {
         Mutation.log("Track mutation: menu", t);
      }
   }
}
