package net.spectre.client.module.impl.movement;

/** Height window used by Anti Void. Pure so the boundary behavior can be tested without Minecraft. */
final class AntiVoidRange {
   private AntiVoidRange() { }

   static boolean contains(double y, int minY) {
      return Double.isFinite(y) && y <= minY && y >= (double) minY - 15.0;
   }
}
