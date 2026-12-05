package net.spectre.client.module.impl.movement;

public final class AntiVoidRangeChecks {
   public static void main(String[] args) {
      AirJumpBudgetChecks.run();
      MovementTimerPolicyChecks.run();
      net.spectre.client.module.impl.misc.AntiAfkCycleChecks.run();
      net.spectre.client.module.impl.misc.RespawnCycleChecks.run();
      check(AntiVoidRange.contains(-64, -64), "world minimum included");
      check(AntiVoidRange.contains(-79, -64), "lower boundary included");
      check(!AntiVoidRange.contains(-63.99, -64), "above world minimum excluded");
      check(!AntiVoidRange.contains(-79.01, -64), "below window excluded");
      check(AntiVoidRange.contains(0, 0), "dimensions with a different minimum");
      check(!AntiVoidRange.contains(Double.NaN, 0), "NaN excluded");
      check(!AntiVoidRange.contains(Double.NEGATIVE_INFINITY, 0), "infinity excluded");
      for (int minY : new int[]{-64, 0, -2032, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
         check(AntiVoidRange.shouldJump(minY, minY, -.125), "falling at top boundary");
         check(AntiVoidRange.shouldJump((double) minY - 15, minY, -.125), "falling at bottom boundary");
         check(!AntiVoidRange.shouldJump((double) minY + .001, minY, -.125), "above top boundary");
         check(!AntiVoidRange.shouldJump((double) minY - 15.001, minY, -.125), "below bottom boundary");
         for (double dy : new double[]{0, -0.0, .001, .42, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            check(!AntiVoidRange.shouldJump(minY, minY, dy), "not falling or invalid velocity");
         }
      }
      check(!AntiVoidRange.shouldJump(Double.NaN, -64, -.1), "invalid position cannot jump");
      System.out.println("PASS: Anti Void height/fall-direction boundaries, finite values and extreme dimension minima");
   }

   private static void check(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }
}
