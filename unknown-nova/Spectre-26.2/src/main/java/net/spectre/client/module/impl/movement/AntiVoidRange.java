package net.spectre.client.module.impl.movement;

/** Height window used by Anti Void. Pure so the boundary behavior can be tested without Minecraft. */
final class AntiVoidRange {
   private AntiVoidRange() { }

   // Do not repeatedly reapply jump/sprint impulses during an existing ascent.
   static boolean shouldJump(double y, int minY, double velocityY) {
      return contains(y, minY) && Double.isFinite(velocityY) && velocityY < 0.0;
   }

   static boolean contains(double y, int minY) {
      return Double.isFinite(y) && y <= minY && y >= (double) minY - 15.0;
   }
}
